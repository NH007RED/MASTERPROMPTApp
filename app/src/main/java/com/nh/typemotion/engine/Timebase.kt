package com.nh.typemotion.engine

import kotlin.math.abs
import kotlin.math.roundToLong

object Timebase {
    const val US_PER_SECOND: Long = 1_000_000L

    fun frameToUs(frameIndex: Int, fps: Int): Long {
        require(fps > 0) { "FPS must be positive" }
        return (frameIndex.toLong() * US_PER_SECOND) / fps.toLong()
    }

    fun usToFrame(timeUs: Long, fps: Int): Int {
        require(fps > 0) { "FPS must be positive" }
        return ((timeUs * fps.toLong()) / US_PER_SECOND).toInt()
    }

    fun totalFrames(durationUs: Long, fps: Int): Int {
        require(fps > 0) { "FPS must be positive" }
        return ((durationUs * fps.toLong() + US_PER_SECOND - 1L) / US_PER_SECOND).toInt().coerceAtLeast(1)
    }

    fun clampUs(timeUs: Long, minUs: Long = 0L, maxUs: Long): Long {
        return timeUs.coerceIn(minUs, maxUs.coerceAtLeast(minUs))
    }

    fun formatTimecode(timeUs: Long): String {
        val totalMs = (timeUs / 1_000L).coerceAtLeast(0L)
        val minutes = totalMs / 60_000L
        val seconds = (totalMs % 60_000L) / 1_000L
        val centis = (totalMs % 1_000L) / 10L
        return "%02d:%02d.%02d".format(minutes, seconds, centis)
    }

    fun snapTimeUs(
        candidateUs: Long,
        snapTargetsUs: List<Long>,
        thresholdUs: Long = 80_000L
    ): Long {
        var best = candidateUs
        var minDist = Long.MAX_VALUE
        for (target in snapTargetsUs) {
            val dist = abs(candidateUs - target)
            if (dist <= thresholdUs && dist < minDist) {
                minDist = dist
                best = target
            }
        }
        return best
    }

    fun secToUs(seconds: Double): Long = (seconds * US_PER_SECOND).roundToLong()
}
