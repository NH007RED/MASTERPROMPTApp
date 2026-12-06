package com.nh.typemotion.engine

import com.nh.typemotion.model.AnimationConfig
import com.nh.typemotion.model.AnimationPresetType
import kotlin.math.PI
import kotlin.math.sin

data class AnimationEvalDelta(
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = 0f,
    val scaleMultiplierX: Float = 1f,
    val scaleMultiplierY: Float = 1f,
    val rotationDeltaDeg: Float = 0f,
    val opacityMultiplier: Float = 1f,
    val letterSpacingDeltaEm: Float = 0f,
    val blurAddPx: Float = 0f,
    val glitchMultiplier: Float = 0f,
    val glowMultiplier: Float = 1f,
    val wipeProgress: Float = 1f,
    val textRevealFraction: Float = 1f,
    val wordByWordMode: Boolean = false,
    val threeDRotXDelta: Float = 0f,
    val threeDRotYDelta: Float = 0f,
    val threeDRotZDelta: Float = 0f
)

object AnimationEngine {

    fun evaluate(
        animations: List<AnimationConfig>,
        layerLocalTimeUs: Long,
        layerDurationUs: Long
    ): AnimationEvalDelta {
        var delta = AnimationEvalDelta()
        for (anim in animations) {
            if (anim.preset == AnimationPresetType.NONE) continue
            val effectiveStart = if (anim.isInAnimation) {
                anim.startTimeUs + anim.delayUs
            } else {
                (layerDurationUs - anim.durationUs - anim.delayUs).coerceAtLeast(0L)
            }
            val dur = (anim.durationUs / anim.speed.coerceAtLeast(0.1f)).toLong().coerceAtLeast(1L)
            val loops = anim.loopCount.coerceAtLeast(1)
            val elapsed = layerLocalTimeUs - effectiveStart
            if (elapsed < 0L) {
                if (anim.isInAnimation) {
                    delta = combine(delta, evalPreset(anim.preset, 0f))
                }
                continue
            }
            val totalSpan = dur * loops
            var rawT = if (elapsed >= totalSpan) {
                1f
            } else {
                ((elapsed % dur).toFloat() / dur.toFloat())
            }
            if (anim.reverse) rawT = 1f - rawT
            val eased = EasingEngine.evaluate(anim.easing, rawT)
            delta = combine(delta, evalPreset(anim.preset, eased))
        }
        return delta
    }

    private fun evalPreset(preset: AnimationPresetType, p: Float): AnimationEvalDelta {
        val inv = 1f - p
        return when (preset) {
            AnimationPresetType.NONE -> AnimationEvalDelta()
            AnimationPresetType.FADE_IN -> AnimationEvalDelta(opacityMultiplier = p)
            AnimationPresetType.FADE_OUT -> AnimationEvalDelta(opacityMultiplier = inv)
            AnimationPresetType.SLIDE_UP -> AnimationEvalDelta(offsetYFraction = inv * 0.25f, opacityMultiplier = p)
            AnimationPresetType.SLIDE_DOWN -> AnimationEvalDelta(offsetYFraction = -inv * 0.25f, opacityMultiplier = p)
            AnimationPresetType.SLIDE_LEFT -> AnimationEvalDelta(offsetXFraction = inv * 0.35f, opacityMultiplier = p)
            AnimationPresetType.SLIDE_RIGHT -> AnimationEvalDelta(offsetXFraction = -inv * 0.35f, opacityMultiplier = p)
            AnimationPresetType.SCALE_IN -> AnimationEvalDelta(scaleMultiplierX = 0.2f + 0.8f * p, scaleMultiplierY = 0.2f + 0.8f * p, opacityMultiplier = p)
            AnimationPresetType.SCALE_OUT -> AnimationEvalDelta(scaleMultiplierX = 0.2f + 0.8f * inv, scaleMultiplierY = 0.2f + 0.8f * inv, opacityMultiplier = inv)
            AnimationPresetType.ZOOM_IN -> AnimationEvalDelta(scaleMultiplierX = 1.8f - 0.8f * p, scaleMultiplierY = 1.8f - 0.8f * p, opacityMultiplier = p)
            AnimationPresetType.ZOOM_OUT -> AnimationEvalDelta(scaleMultiplierX = 1f + 0.8f * p, scaleMultiplierY = 1f + 0.8f * p, opacityMultiplier = inv)
            AnimationPresetType.ROTATE_IN -> AnimationEvalDelta(rotationDeltaDeg = -45f * inv, scaleMultiplierX = 0.6f + 0.4f * p, scaleMultiplierY = 0.6f + 0.4f * p, opacityMultiplier = p)
            AnimationPresetType.BOUNCE -> AnimationEvalDelta(offsetYFraction = -kotlin.math.abs(sin(p * PI.toFloat() * 2.5f)) * inv * 0.25f, opacityMultiplier = (p * 2f).coerceAtMost(1f))
            AnimationPresetType.ELASTIC -> AnimationEvalDelta(scaleMultiplierX = 0.5f + 0.5f * p, scaleMultiplierY = 0.5f + 0.5f * p, opacityMultiplier = (p * 3f).coerceAtMost(1f))
            AnimationPresetType.TYPEWRITER,
            AnimationPresetType.LETTER_BY_LETTER,
            AnimationPresetType.CHARACTER_REVEAL -> AnimationEvalDelta(textRevealFraction = p)
            AnimationPresetType.WORD_BY_WORD -> AnimationEvalDelta(textRevealFraction = p, wordByWordMode = true)
            AnimationPresetType.MASK_REVEAL,
            AnimationPresetType.WIPE_TRANSITION -> AnimationEvalDelta(wipeProgress = p)
            AnimationPresetType.BLUR_REVEAL -> AnimationEvalDelta(blurAddPx = inv * 24f, opacityMultiplier = p)
            AnimationPresetType.GLITCH -> AnimationEvalDelta(glitchMultiplier = if (p < 0.9f) sin(p * 40f) else 0f)
            AnimationPresetType.NEON_FLICKER -> {
                val flicker = if (p < 0.85f) (0.35f + 0.65f * kotlin.math.abs(sin(p * 28f))) else 1f
                AnimationEvalDelta(opacityMultiplier = flicker, glowMultiplier = 0.5f + flicker)
            }
            AnimationPresetType.TRACKING_EXPAND -> AnimationEvalDelta(letterSpacingDeltaEm = inv * 0.35f, opacityMultiplier = p)
            AnimationPresetType.THREE_D_ROTATION -> AnimationEvalDelta(
                threeDRotYDelta = -90f * inv,
                threeDRotXDelta = 15f * inv,
                opacityMultiplier = (p * 1.5f).coerceAtMost(1f)
            )
            AnimationPresetType.CINEMATIC_REVEAL -> AnimationEvalDelta(
                letterSpacingDeltaEm = inv * 0.22f,
                scaleMultiplierX = 1.12f - 0.12f * p,
                scaleMultiplierY = 1.12f - 0.12f * p,
                blurAddPx = inv * 8f,
                opacityMultiplier = p
            )
            AnimationPresetType.PULSE_LOOP -> {
                val s = 1f + 0.08f * sin(p * 2f * PI.toFloat())
                AnimationEvalDelta(scaleMultiplierX = s, scaleMultiplierY = s)
            }
        }
    }

    private fun combine(a: AnimationEvalDelta, b: AnimationEvalDelta): AnimationEvalDelta {
        return AnimationEvalDelta(
            offsetXFraction = a.offsetXFraction + b.offsetXFraction,
            offsetYFraction = a.offsetYFraction + b.offsetYFraction,
            scaleMultiplierX = a.scaleMultiplierX * b.scaleMultiplierX,
            scaleMultiplierY = a.scaleMultiplierY * b.scaleMultiplierY,
            rotationDeltaDeg = a.rotationDeltaDeg + b.rotationDeltaDeg,
            opacityMultiplier = (a.opacityMultiplier * b.opacityMultiplier).coerceIn(0f, 1f),
            letterSpacingDeltaEm = a.letterSpacingDeltaEm + b.letterSpacingDeltaEm,
            blurAddPx = a.blurAddPx + b.blurAddPx,
            glitchMultiplier = a.glitchMultiplier + b.glitchMultiplier,
            glowMultiplier = a.glowMultiplier * b.glowMultiplier,
            wipeProgress = minOf(a.wipeProgress, b.wipeProgress),
            textRevealFraction = minOf(a.textRevealFraction, b.textRevealFraction),
            wordByWordMode = a.wordByWordMode || b.wordByWordMode,
            threeDRotXDelta = a.threeDRotXDelta + b.threeDRotXDelta,
            threeDRotYDelta = a.threeDRotYDelta + b.threeDRotYDelta,
            threeDRotZDelta = a.threeDRotZDelta + b.threeDRotZDelta
        )
    }

    fun applyTextReveal(text: String, fraction: Float, wordByWord: Boolean): String {
        val f = fraction.coerceIn(0f, 1f)
        if (f >= 0.999f) return text
        if (f <= 0.001f) return ""
        return if (wordByWord) {
            val words = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) "" else {
                val count = (words.size * f).toInt().coerceIn(0, words.size)
                words.take(count).joinToString(" ")
            }
        } else {
            val count = (text.length * f).toInt().coerceIn(0, text.length)
            text.take(count)
        }
    }
}
