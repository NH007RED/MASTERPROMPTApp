package com.nh.typemotion.engine

import com.nh.typemotion.model.EasingType
import com.nh.typemotion.model.InterpolationType
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

object EasingEngine {

    fun evaluate(easing: EasingType, t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return when (easing) {
            EasingType.LINEAR -> x
            EasingType.EASE_IN -> x * x * x
            EasingType.EASE_OUT -> 1f - (1f - x).pow(3)
            EasingType.EASE_IN_OUT -> if (x < 0.5f) 4f * x * x * x else 1f - (-2f * x + 2f).pow(3) / 2f
            EasingType.CUBIC_BEZIER -> cubicBezier(x, 0.22f, 1f, 0.36f, 1f)
            EasingType.BOUNCE -> bounceOut(x)
            EasingType.ELASTIC -> elasticOut(x)
        }
    }

    fun evaluateInterpolation(
        type: InterpolationType,
        t: Float,
        x1: Float = 0.42f,
        y1: Float = 0f,
        x2: Float = 0.58f,
        y2: Float = 1f
    ): Float {
        val x = t.coerceIn(0f, 1f)
        return when (type) {
            InterpolationType.LINEAR -> x
            InterpolationType.EASE_IN -> x * x
            InterpolationType.EASE_OUT -> 1f - (1f - x) * (1f - x)
            InterpolationType.EASE_IN_OUT -> if (x < 0.5f) 2f * x * x else 1f - (-2f * x + 2f).pow(2) / 2f
            InterpolationType.CUBIC_BEZIER -> cubicBezier(x, x1, y1, x2, y2)
            InterpolationType.HOLD -> if (x >= 1f) 1f else 0f
        }
    }

    fun cubicBezier(t: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        if (t <= 0f) return 0f
        if (t >= 1f) return 1f
        // Binary search u in [0, 1] such that B_x(u) == t
        var lo = 0f
        var hi = 1f
        var u = t
        for (i in 0 until 16) {
            u = 0.5f * (lo + hi)
            val bx = sampleBezier(u, x1, x2)
            if (bx < t) lo = u else hi = u
        }
        return sampleBezier(u, y1, y2)
    }

    private fun sampleBezier(u: Float, p1: Float, p2: Float): Float {
        val inv = 1f - u
        return 3f * inv * inv * u * p1 + 3f * inv * u * u * p2 + u * u * u
    }

    private fun bounceOut(x: Float): Float {
        val n1 = 7.5625f
        val d1 = 2.75f
        return when {
            x < 1f / d1 -> n1 * x * x
            x < 2f / d1 -> {
                val t = x - 1.5f / d1
                n1 * t * t + 0.75f
            }
            x < 2.5f / d1 -> {
                val t = x - 2.25f / d1
                n1 * t * t + 0.9375f
            }
            else -> {
                val t = x - 2.625f / d1
                n1 * t * t + 0.984375f
            }
        }
    }

    private fun elasticOut(x: Float): Float {
        if (x == 0f || x == 1f) return x
        val c4 = (2.0 * PI) / 3.0
        return (2.0.pow(-10.0 * x) * sin((x * 10.0 - 0.75) * c4) + 1.0).toFloat()
    }
}
