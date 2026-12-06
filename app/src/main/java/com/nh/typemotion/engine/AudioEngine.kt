package com.nh.typemotion.engine

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import com.nh.typemotion.model.AudioLayerProps
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteOrder
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max

class AudioEngine(private val context: Context) {

    private val audioDir = File(context.filesDir, "media/audio").apply { mkdirs() }
    private var mediaPlayer: MediaPlayer? = null

    suspend fun importAudioFromUri(uri: Uri): Result<AudioLayerProps> = withContext(Dispatchers.IO) {
        runCatching {
            val name = queryName(uri) ?: "Audio_${System.currentTimeMillis()}"
            val dest = File(audioDir, "aud_${UUID.randomUUID()}_${name.replace(' ', '_')}")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: error("Unable to open audio stream.")

            val durationUs = probeDurationUs(dest.absolutePath).coerceAtLeast(1_000_000L)
            val peaks = extractWaveformPeaks(dest.absolutePath, bucketCount = 96)

            AudioLayerProps(
                filePath = dest.absolutePath,
                title = name.substringBeforeLast('.'),
                trimStartUs = 0L,
                trimEndUs = durationUs,
                volume = 1f,
                fadeInUs = 0L,
                fadeOutUs = 0L,
                waveformPeaks = peaks
            )
        }
    }

    fun probeDurationUs(filePath: String): Long {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(filePath)
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    return if (fmt.containsKey(MediaFormat.KEY_DURATION)) {
                        fmt.getLong(MediaFormat.KEY_DURATION)
                    } else 5_000_000L
                }
            }
            5_000_000L
        } catch (_: Throwable) {
            5_000_000L
        } finally {
            runCatching { extractor.release() }
        }
    }

    fun extractWaveformPeaks(filePath: String, bucketCount: Int = 96): List<Float> {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        val rawPeaks = mutableListOf<Float>()
        try {
            extractor.setDataSource(filePath)
            var trackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    format = fmt
                    break
                }
            }
            if (trackIndex < 0 || format == null) return List(bucketCount) { 0.2f }
            extractor.selectTrack(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return List(bucketCount) { 0.2f }
            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var packets = 0
            while (!outputDone && packets < 400) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(5_000)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        val sampleSize = if (inBuf != null) extractor.readSampleData(inBuf, 0) else -1
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                            packets++
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 5_000)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0) {
                        outBuf.position(info.offset)
                        outBuf.limit(info.offset + info.size)
                        val shorts = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        var maxAmp = 0
                        while (shorts.hasRemaining()) {
                            val s = abs(shorts.get().toInt())
                            if (s > maxAmp) maxAmp = s
                        }
                        rawPeaks.add((maxAmp / 32767f).coerceIn(0.05f, 1f))
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone) {
                    break
                }
            }
        } catch (_: Throwable) {
            return List(bucketCount) { 0.25f }
        } finally {
            runCatching { codec?.stop(); codec?.release() }
            runCatching { extractor.release() }
        }

        if (rawPeaks.isEmpty()) return List(bucketCount) { 0.25f }
        val result = MutableList(bucketCount) { 0.1f }
        val step = rawPeaks.size.toFloat() / bucketCount.toFloat()
        for (b in 0 until bucketCount) {
            val start = (b * step).toInt().coerceIn(0, rawPeaks.lastIndex)
            val end = ((b + 1) * step).toInt().coerceIn(start + 1, rawPeaks.size)
            var peak = 0.05f
            for (i in start until end) {
                peak = max(peak, rawPeaks[i])
            }
            result[b] = peak
        }
        return result
    }

    fun startPreview(filePath: String, seekUs: Long, volume: Float) {
        stopPreview()
        if (!File(filePath).exists()) return
        runCatching {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(filePath)
                prepare()
                setVolume(volume, volume)
                seekTo((seekUs / 1000L).toInt())
                start()
            }
        }
    }

    fun stopPreview() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    fun computeEffectiveGain(props: AudioLayerProps, localTimeUs: Long, totalDurationUs: Long): Float {
        var gain = props.volume.coerceIn(0f, 1.5f)
        if (props.fadeInUs > 0L && localTimeUs < props.fadeInUs) {
            gain *= (localTimeUs.toFloat() / props.fadeInUs.toFloat()).coerceIn(0f, 1f)
        }
        if (props.fadeOutUs > 0L && localTimeUs > (totalDurationUs - props.fadeOutUs)) {
            val rem = (totalDurationUs - localTimeUs).coerceAtLeast(0L)
            gain *= (rem.toFloat() / props.fadeOutUs.toFloat()).coerceIn(0f, 1f)
        }
        return gain
    }

    private fun queryName(uri: Uri): String? {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return c.getString(idx)
                }
            }
        return uri.lastPathSegment
    }
}
