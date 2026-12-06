package com.nh.typemotion.engine

import com.nh.typemotion.model.InterpolationType
import com.nh.typemotion.model.Keyframe
import com.nh.typemotion.model.KeyframeProperty
import java.util.UUID

object KeyframeEngine {

    fun evaluateProperty(
        keyframes: List<Keyframe>,
        property: KeyframeProperty,
        timeUs: Long,
        fallback: Float
    ): Float {
        val matching = keyframes
            .filter { it.property == property }
            .sortedBy { it.timeUs }
        if (matching.isEmpty()) return fallback
        if (timeUs <= matching.first().timeUs) return matching.first().value
        if (timeUs >= matching.last().timeUs) return matching.last().value

        for (i in 0 until matching.size - 1) {
            val k0 = matching[i]
            val k1 = matching[i + 1]
            if (timeUs in k0.timeUs..k1.timeUs) {
                if (k0.interpolation == InterpolationType.HOLD || k1.timeUs == k0.timeUs) {
                    return k0.value
                }
                val rawT = (timeUs - k0.timeUs).toFloat() / (k1.timeUs - k0.timeUs).toFloat()
                val easedT = EasingEngine.evaluateInterpolation(
                    type = k0.interpolation,
                    t = rawT,
                    x1 = k0.bezierX1,
                    y1 = k0.bezierY1,
                    x2 = k0.bezierX2,
                    y2 = k0.bezierY2
                )
                return if (property == KeyframeProperty.COLOR_ARGB) {
                    lerpColorFloat(k0.value, k1.value, easedT)
                } else {
                    k0.value + (k1.value - k0.value) * easedT
                }
            }
        }
        return matching.last().value
    }

    fun upsertKeyframe(
        list: List<Keyframe>,
        timeUs: Long,
        property: KeyframeProperty,
        value: Float,
        interpolation: InterpolationType = InterpolationType.EASE_IN_OUT,
        toleranceUs: Long = 16_000L
    ): List<Keyframe> {
        val existingIdx = list.indexOfFirst {
            it.property == property && kotlin.math.abs(it.timeUs - timeUs) <= toleranceUs
        }
        return if (existingIdx >= 0) {
            list.toMutableList().apply {
                this[existingIdx] = this[existingIdx].copy(value = value, interpolation = interpolation)
            }
        } else {
            (list + Keyframe(
                id = UUID.randomUUID().toString(),
                timeUs = timeUs,
                property = property,
                value = value,
                interpolation = interpolation
            )).sortedBy { it.timeUs }
        }
    }

    fun deleteKeyframe(list: List<Keyframe>, keyframeId: String): List<Keyframe> =
        list.filterNot { it.id == keyframeId }

    fun moveKeyframe(list: List<Keyframe>, keyframeId: String, newTimeUs: Long): List<Keyframe> =
        list.map { if (it.id == keyframeId) it.copy(timeUs = newTimeUs.coerceAtLeast(0L)) else it }
            .sortedBy { it.timeUs }

    fun pasteKeyframesAt(
        existing: List<Keyframe>,
        clipboard: List<Keyframe>,
        targetTimeUs: Long
    ): List<Keyframe> {
        if (clipboard.isEmpty()) return existing
        val minTime = clipboard.minOf { it.timeUs }
        var result = existing
        for (kf in clipboard) {
            val shifted = (targetTimeUs + (kf.timeUs - minTime)).coerceAtLeast(0L)
            result = upsertKeyframe(result, shifted, kf.property, kf.value, kf.interpolation)
        }
        return result
    }

    private fun lerpColorFloat(c0: Float, c1: Float, t: Float): Float {
        val a0 = (c0.toLong() ushr 24) and 0xFF
        val r0 = (c0.toLong() ushr 16) and 0xFF
        val g0 = (c0.toLong() ushr 8) and 0xFF
        val b0 = c0.toLong() and 0xFF

        val a1 = (c1.toLong() ushr 24) and 0xFF
        val r1 = (c1.toLong() ushr 16) and 0xFF
        val g1 = (c1.toLong() ushr 8) and 0xFF
        val b1 = c1.toLong() and 0xFF

        val a = (a0 + (a1 - a0) * t).toLong().coerceIn(0, 255)
        val r = (r0 + (r1 - r0) * t).toLong().coerceIn(0, 255)
        val g = (g0 + (g1 - g0) * t).toLong().coerceIn(0, 255)
        val b = (b0 + (b1 - b0) * t).toLong().coerceIn(0, 255)

        val argb = (a shl 24) or (r shl 16) or (g shl 8) or b
        return argb.toInt().toFloat()
    }
}
