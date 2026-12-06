package com.nh.typemotion.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.StatFs
import com.nh.typemotion.model.ExportConfig
import com.nh.typemotion.model.ExportFormat
import com.nh.typemotion.model.ExportRecord
import com.nh.typemotion.model.ExportStatus
import com.nh.typemotion.model.LayerType
import com.nh.typemotion.model.Project
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class DeviceExportCapabilities(
    val supportsH264: Boolean,
    val supportsH265: Boolean,
    val supports4K: Boolean,
    val supports60Fps: Boolean,
    val supportsTransparentVideo: Boolean,
    val transparentVideoNote: String,
    val availableStorageBytes: Long
)

data class ExportProgress(
    val currentFrame: Int,
    val totalFrames: Int,
    val stage: String
) {
    val fraction: Float
        get() = if (totalFrames <= 0) 0f else (currentFrame.toFloat() / totalFrames.toFloat()).coerceIn(0f, 1f)
}

class ExportEngine(
    private val context: Context,
    private val compositor: FrameCompositor,
    private val fontManager: FontManager
) {
    private val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }

    fun detectCapabilities(): DeviceExportCapabilities {
        val codecs = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
        var h264 = false
        var h265 = false
        var max4K = false
        var fps60 = false

        for (info in codecs) {
            if (!info.isEncoder) continue
            for (type in info.supportedTypes) {
                if (type.equals(MediaFormat.MIMETYPE_VIDEO_AVC, ignoreCase = true)) {
                    h264 = true
                    val caps = runCatching { info.getCapabilitiesForType(type).videoCapabilities }.getOrNull()
                    if (caps != null) {
                        if (caps.isSizeSupported(3840, 2160)) max4K = true
                        if (caps.supportedFrameRates.upper >= 60) fps60 = true
                    }
                } else if (type.equals(MediaFormat.MIMETYPE_VIDEO_HEVC, ignoreCase = true)) {
                    h265 = true
                }
            }
        }

        val stat = StatFs(exportsDir.absolutePath)
        val availBytes = stat.availableBytes

        return DeviceExportCapabilities(
            supportsH264 = h264,
            supportsH265 = h265,
            supports4K = max4K,
            supports60Fps = fps60,
            supportsTransparentVideo = false,
            transparentVideoNote = "Android MediaCodec H.264/H.265 hardware encoders do not preserve alpha channel. Use Transparent PNG Sequence (ZIP) for lossless alpha output.",
            availableStorageBytes = availBytes
        )
    }

    suspend fun exportProject(
        project: Project,
        config: ExportConfig,
        playheadTimeUs: Long = 0L,
        isCancelled: () -> Boolean,
        onProgress: (ExportProgress) -> Unit
    ): Result<ExportRecord> = withContext(Dispatchers.Default) {
        runCatching {
            val missingFonts = fontManager.findMissingFonts(project)
            if (missingFonts.isNotEmpty()) {
                error("Missing custom font(s): ${missingFonts.joinToString(", ")}. Re-import before exporting.")
            }

            val caps = detectCapabilities()
            if (caps.availableStorageBytes < 20L * 1024L * 1024L) {
                error("Insufficient storage space (< 20 MB available).")
            }

            if (config.format == ExportFormat.MP4_H265 && !caps.supportsH265) {
                error("H.265 / HEVC encoding is not supported on this device.")
            }

            if (config.format == ExportFormat.TRANSPARENT_VIDEO && !caps.supportsTransparentVideo) {
                error(caps.transparentVideoNote)
            }

            val (width, height) = project.canvasDimensions(config.resolution.shortSidePx)
            val safeName = project.name.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "TypeMotion" }
            val exportId = UUID.randomUUID().toString()
            val outFile = File(exportsDir, "${safeName}_${System.currentTimeMillis()}.${config.format.extension}")

            when (config.format) {
                ExportFormat.PNG_STILL -> {
                    onProgress(ExportProgress(0, 1, "Rendering PNG frame"))
                    val bmp = compositor.renderFrame(
                        project = project,
                        timeUs = playheadTimeUs,
                        width = width,
                        height = height,
                        forceTransparentBackground = config.transparentBackground
                    )
                    FileOutputStream(outFile).use { fos ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
                    }
                    bmp.recycle()
                    onProgress(ExportProgress(1, 1, "PNG Complete"))
                }

                ExportFormat.PNG_SEQUENCE -> {
                    val totalFrames = Timebase.totalFrames(project.durationUs, config.fps)
                    ZipOutputStream(BufferedOutputStream(FileOutputStream(outFile))).use { zip ->
                        for (frameIdx in 0 until totalFrames) {
                            if (isCancelled()) error("Export cancelled by user.")
                            val tUs = Timebase.frameToUs(frameIdx, config.fps)
                            val bmp = compositor.renderFrame(
                                project = project,
                                timeUs = tUs,
                                width = width,
                                height = height,
                                forceTransparentBackground = config.transparentBackground
                            )
                            zip.putNextEntry(ZipEntry("frame_%05d.png".format(frameIdx)))
                            bmp.compress(Bitmap.CompressFormat.PNG, 100, zip)
                            zip.closeEntry()
                            bmp.recycle()
                            onProgress(ExportProgress(frameIdx + 1, totalFrames, "Encoding PNG ${frameIdx + 1}/$totalFrames"))
                        }
                    }
                }

                ExportFormat.GIF -> {
                    val totalFrames = Timebase.totalFrames(project.durationUs, config.fps.coerceAtMost(24))
                    val gifFps = config.fps.coerceAtMost(24)
                    val delayMs = (1000 / gifFps).coerceAtLeast(20)
                    FileOutputStream(outFile).use { fos ->
                        val encoder = SimpleGifEncoder()
                        encoder.start(fos, width, height, loopForever = config.gifLoopForever)
                        for (frameIdx in 0 until totalFrames) {
                            if (isCancelled()) error("Export cancelled by user.")
                            val tUs = Timebase.frameToUs(frameIdx, gifFps)
                            val bmp = compositor.renderFrame(
                                project = project,
                                timeUs = tUs,
                                width = width,
                                height = height,
                                forceTransparentBackground = config.transparentBackground
                            )
                            encoder.addFrame(bmp, delayMs)
                            bmp.recycle()
                            onProgress(ExportProgress(frameIdx + 1, totalFrames, "Encoding GIF ${frameIdx + 1}/$totalFrames"))
                        }
                        encoder.finish()
                    }
                }

                ExportFormat.MP4_H264, ExportFormat.MP4_H265 -> {
                    encodeMp4(
                        project = project,
                        config = config,
                        width = width,
                        height = height,
                        outFile = outFile,
                        isCancelled = isCancelled,
                        onProgress = onProgress
                    )
                }

                ExportFormat.TRANSPARENT_VIDEO -> {
                    error(caps.transparentVideoNote)
                }
            }

            if (!outFile.exists() || outFile.length() == 0L) {
                error("Export verification failed: output file is empty.")
            }

            ExportRecord(
                id = exportId,
                projectId = project.id,
                projectName = project.name,
                format = config.format,
                filePath = outFile.absolutePath,
                width = width,
                height = height,
                fps = config.fps,
                durationUs = project.durationUs,
                fileSizeBytes = outFile.length(),
                hasAlpha = config.transparentBackground &&
                    (config.format == ExportFormat.PNG_STILL || config.format == ExportFormat.PNG_SEQUENCE),
                status = ExportStatus.COMPLETED,
                createdAtMs = System.currentTimeMillis()
            )
        }
    }

    private fun encodeMp4(
        project: Project,
        config: ExportConfig,
        width: Int,
        height: Int,
        outFile: File,
        isCancelled: () -> Boolean,
        onProgress: (ExportProgress) -> Unit
    ) {
        val mime = if (config.format == ExportFormat.MP4_H265) {
            MediaFormat.MIMETYPE_VIDEO_HEVC
        } else {
            MediaFormat.MIMETYPE_VIDEO_AVC
        }
        val format = MediaFormat.createVideoFormat(mime, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, config.bitrateMbps.coerceIn(1, 50) * 1_000_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, config.fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val codec = MediaCodec.createEncoderByType(mime)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val inputSurface = codec.createInputSurface()
        codec.start()

        val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var videoTrackIndex = -1
        var audioTrackIndex = -1
        var muxerStarted = false

        val audioFile = if (config.includeAudio) {
            project.layers.firstOrNull { it.type == LayerType.AUDIO && !it.isMuted && it.audioProps != null }
                ?.audioProps?.filePath?.let { File(it) }?.takeIf { it.exists() }
        } else null

        var audioExtractor: MediaExtractor? = null
        var audioSrcTrack = -1
        if (audioFile != null) {
            val ext = MediaExtractor()
            runCatching {
                ext.setDataSource(audioFile.absolutePath)
                for (i in 0 until ext.trackCount) {
                    val af = ext.getTrackFormat(i)
                    val aMime = af.getString(MediaFormat.KEY_MIME) ?: ""
                    if (aMime.startsWith("audio/mp4a") || aMime.contains("aac")) {
                        audioSrcTrack = i
                        ext.selectTrack(i)
                        audioExtractor = ext
                        break
                    }
                }
                if (audioSrcTrack < 0) ext.release()
            }.onFailure {
                runCatching { ext.release() }
            }
        }

        val totalFrames = Timebase.totalFrames(project.durationUs, config.fps)
        val bufferInfo = MediaCodec.BufferInfo()

        try {
            for (frameIdx in 0 until totalFrames) {
                if (isCancelled()) error("Export cancelled by user.")
                val tUs = Timebase.frameToUs(frameIdx, config.fps)
                val frameBmp = compositor.renderFrame(
                    project = project,
                    timeUs = tUs,
                    width = width,
                    height = height,
                    forceTransparentBackground = false
                )
                val surfaceCanvas: Canvas = inputSurface.lockCanvas(null)
                try {
                    surfaceCanvas.drawColor(Color.BLACK)
                    surfaceCanvas.drawBitmap(frameBmp, 0f, 0f, null)
                } finally {
                    inputSurface.unlockCanvasAndPost(surfaceCanvas)
                    frameBmp.recycle()
                }

                drainEncoder(
                    codec = codec,
                    bufferInfo = bufferInfo,
                    muxer = muxer,
                    endOfStream = false,
                    onFormatChanged = { outFmt ->
                        if (!muxerStarted) {
                            videoTrackIndex = muxer.addTrack(outFmt)
                            val ext = audioExtractor
                            if (ext != null && audioSrcTrack >= 0) {
                                audioTrackIndex = muxer.addTrack(ext.getTrackFormat(audioSrcTrack))
                            }
                            muxer.start()
                            muxerStarted = true
                        }
                    },
                    getVideoTrackIndex = { videoTrackIndex }
                )

                onProgress(ExportProgress(frameIdx + 1, totalFrames, "Encoding MP4 ${frameIdx + 1}/$totalFrames"))
            }

            codec.signalEndOfInputStream()
            drainEncoder(
                codec = codec,
                bufferInfo = bufferInfo,
                muxer = muxer,
                endOfStream = true,
                onFormatChanged = { outFmt ->
                    if (!muxerStarted) {
                        videoTrackIndex = muxer.addTrack(outFmt)
                        muxer.start()
                        muxerStarted = true
                    }
                },
                getVideoTrackIndex = { videoTrackIndex }
            )

            // Mux AAC audio samples up to project duration
            val ext = audioExtractor
            if (ext != null && audioTrackIndex >= 0 && muxerStarted) {
                val buf = ByteBuffer.allocate(256 * 1024)
                val aInfo = MediaCodec.BufferInfo()
                while (true) {
                    val sampleSize = ext.readSampleData(buf, 0)
                    if (sampleSize < 0) break
                    val pts = ext.sampleTime
                    if (pts > project.durationUs) break
                    aInfo.offset = 0
                    aInfo.size = sampleSize
                    aInfo.presentationTimeUs = pts.coerceAtLeast(0L)
                    aInfo.flags = ext.sampleFlags
                    muxer.writeSampleData(audioTrackIndex, buf, aInfo)
                    ext.advance()
                }
            }
        } finally {
            runCatching { audioExtractor?.release() }
            runCatching { codec.stop(); codec.release() }
            runCatching { inputSurface.release() }
            if (muxerStarted) {
                runCatching { muxer.stop() }
            }
            runCatching { muxer.release() }
        }
    }

    private fun drainEncoder(
        codec: MediaCodec,
        bufferInfo: MediaCodec.BufferInfo,
        muxer: MediaMuxer,
        endOfStream: Boolean,
        onFormatChanged: (MediaFormat) -> Unit,
        getVideoTrackIndex: () -> Int
    ) {
        val timeoutUs = if (endOfStream) 10_000L else 2_000L
        while (true) {
            val outIdx = codec.dequeueOutputBuffer(bufferInfo, timeoutUs)
            when {
                outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) break
                }
                outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    onFormatChanged(codec.outputFormat)
                }
                outIdx >= 0 -> {
                    val encodedData = codec.getOutputBuffer(outIdx)
                    if (encodedData != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size > 0) {
                        val trackIdx = getVideoTrackIndex()
                        if (trackIdx >= 0) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIdx, encodedData, bufferInfo)
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }
        }
    }
}

/**
 * Pure Kotlin Animated GIF89a Encoder with 6x6x6 RGB web-safe palette quantization
 * and LZW compression so GIF exports produce real multi-frame animated GIF files offline.
 */
class SimpleGifEncoder {
    private lateinit var out: OutputStream
    private var width = 0
    private var height = 0

    fun start(os: OutputStream, w: Int, h: Int, loopForever: Boolean) {
        out = os
        width = w
        height = h
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))
        writeShort(w)
        writeShort(h)
        // Global color table flag = 1, color res = 7, sort = 0, size = 7 (256 colors)
        out.write(0xF7)
        out.write(0) // background color index
        out.write(0) // pixel aspect ratio
        writeColorTable()
        if (loopForever) {
            out.write(0x21)
            out.write(0xFF)
            out.write(11)
            out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
            out.write(3)
            out.write(1)
            writeShort(0)
            out.write(0)
        }
    }

    fun addFrame(bitmap: Bitmap, delayMs: Int) {
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val indexed = ByteArray(pixels.size)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (((c ushr 16) and 0xFF) * 5) / 255
            val g = (((c ushr 8) and 0xFF) * 5) / 255
            val b = ((c and 0xFF) * 5) / 255
            indexed[i] = (r * 36 + g * 6 + b).toByte()
        }

        // Graphic Control Extension
        out.write(0x21)
        out.write(0xF9)
        out.write(4)
        out.write(0)
        writeShort((delayMs / 10).coerceAtLeast(2))
        out.write(0)
        out.write(0)

        // Image Descriptor
        out.write(0x2C)
        writeShort(0)
        writeShort(0)
        writeShort(width)
        writeShort(height)
        out.write(0)

        writeLzwPixels(indexed)
    }

    fun finish() {
        out.write(0x3B)
        out.flush()
    }

    private fun writeColorTable() {
        val table = ByteArray(256 * 3)
        var idx = 0
        for (r in 0..5) {
            for (g in 0..5) {
                for (b in 0..5) {
                    table[idx++] = (r * 51).toByte()
                    table[idx++] = (g * 51).toByte()
                    table[idx++] = (b * 51).toByte()
                }
            }
        }
        out.write(table)
    }

    private fun writeLzwPixels(indexed: ByteArray) {
        val minCodeSize = 8
        out.write(minCodeSize)
        val clearCode = 1 shl minCodeSize
        val eoiCode = clearCode + 1

        val baos = ByteArrayOutputStream()
        var bitBuf = 0
        var bitCount = 0

        fun emit(code: Int, bits: Int) {
            bitBuf = bitBuf or (code shl bitCount)
            bitCount += bits
            while (bitCount >= 8) {
                baos.write(bitBuf and 0xFF)
                bitBuf = bitBuf ushr 8
                bitCount -= 8
            }
        }

        // Uncompressed LZW stream using frequent clear codes (guaranteed valid GIF89a)
        emit(clearCode, 9)
        var countSinceClear = 0
        for (b in indexed) {
            emit(b.toInt() and 0xFF, 9)
            countSinceClear++
            if (countSinceClear >= 120) {
                emit(clearCode, 9)
                countSinceClear = 0
            }
        }
        emit(eoiCode, 9)
        if (bitCount > 0) baos.write(bitBuf and 0xFF)

        val data = baos.toByteArray()
        var offset = 0
        while (offset < data.size) {
            val chunk = minOf(255, data.size - offset)
            out.write(chunk)
            out.write(data, offset, chunk)
            offset += chunk
        }
        out.write(0)
    }

    private fun writeShort(v: Int) {
        out.write(v and 0xFF)
        out.write((v ushr 8) and 0xFF)
    }
}
