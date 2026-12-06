package com.nh.typemotion.engine

import com.nh.typemotion.model.KeyframeProperty
import com.nh.typemotion.model.Project
import com.nh.typemotion.model.TimelineLayer

data class EvaluatedLayer(
    val layer: TimelineLayer,
    val posX: Float,
    val posY: Float,
    val scaleX: Float,
    val scaleY: Float,
    val rotationDeg: Float,
    val opacity: Float,
    val fontSizeSp: Float,
    val letterSpacingEm: Float,
    val wordSpacingPx: Float,
    val strokeWidthPx: Float,
    val shadowRadius: Float,
    val blurRadius: Float,
    val threeDRotX: Float,
    val threeDRotY: Float,
    val threeDRotZ: Float,
    val threeDPerspective: Float,
    val wipeProgress: Float,
    val textRevealFraction: Float,
    val wordByWordMode: Boolean,
    val glitchIntensity: Float,
    val glowStrength: Float
)

object TimelineEvaluator {

    fun evaluateFrame(project: Project, timeUs: Long): List<EvaluatedLayer> {
        val clamped = Timebase.clampUs(timeUs, 0L, project.durationUs)
        return project.layers
            .asSequence()
            .filter { it.isVisible && clamped in it.startTimeUs..it.endTimeUs }
            .sortedBy { it.zIndex }
            .map { evaluateLayer(it, clamped) }
            .filter { it.opacity > 0.001f }
            .toList()
    }

    fun evaluateLayer(layer: TimelineLayer, projectTimeUs: Long): EvaluatedLayer {
        val localTimeUs = (projectTimeUs - layer.startTimeUs).coerceAtLeast(0L)
        val durationUs = (layer.endTimeUs - layer.startTimeUs).coerceAtLeast(1L)

        val kfs = layer.keyframes
        val baseVis = KeyframeEngine.evaluateProperty(kfs, KeyframeProperty.VISIBILITY, projectTimeUs, 1f)
        val basePosX = KeyframeEngine.evaluateProperty(kfs, KeyframeProperty.POSITION_X, projectTimeUs, layer.posX)
        val basePosY = KeyframeEngine.evaluateProperty(kfs, KeyframeProperty.POSITION_Y, projectTimeUs, layer.posY)
        val baseScaleX = KeyframeEngine.evaluateProperty(kfs, KeyframeProperty.SCALE_X, projectTimeUs, layer.scaleX)
        val baseScaleY = KeyframeEngine.evaluateProperty(kfs, KeyframeProperty.SCALE_Y, projectTimeUs, layer.scaleY)
        val baseRot = KeyframeEngine.evaluateProperty(kfs, KeyframeProperty.ROTATION, projectTimeUs, layer.rotationDeg)
        val baseOpacity = KeyframeEngine.evaluateProperty(kfs, KeyframeProperty.OPACITY, projectTimeUs, layer.opacity) * baseVis

        val tp = layer.textProps
        val baseFontSize = KeyframeEngine.evaluateProperty(kfs, KeyframeProperty.FONT_SIZE, projectTimeUs, tp?.fontSizeSp ?: 64f)
        val baseLetterSp = KeyframeEngine.evaluateProperty(kfs, KeyframeProperty.LETTER_SPACING, projectTimeUs, tp?.letterSpacingEm ?: 0f)
        val baseWordSp = KeyframeEngine.evaluateProperty(kfs, KeyframeProperty.WORD_SPACING, projectTimeUs, tp?.wordSpacingPx ?: 0f)
        val baseStroke = KeyframeEngine.evaluateProperty(kfs, KeyframeProperty.STROKE_WIDTH, projectTimeUs, tp?.strokeWidthPx ?: 0f)
        val baseShadow = KeyframeEngine.evaluateProperty(kfs, KeyframeProperty.SHADOW_STRENGTH, projectTimeUs, tp?.shadowRadius ?: 0f)
        val baseBlur = KeyframeEngine.evaluateProperty(kfs, KeyframeProperty.BLUR, projectTimeUs, layer.effects.blurRadius)

        val td = layer.threeDProps
        val base3dX = KeyframeEngine.evaluateProperty(kfs, KeyframeProperty.ROTATION_3D_X, projectTimeUs, td?.rotationXDeg ?: 0f)
        val base3dY = KeyframeEngine.evaluateProperty(kfs, KeyframeProperty.ROTATION_3D_Y, projectTimeUs, td?.rotationYDeg ?: 0f)
        val base3dZ = KeyframeEngine.evaluateProperty(kfs, KeyframeProperty.ROTATION_3D_Z, projectTimeUs, td?.rotationZDeg ?: 0f)
        val basePersp = KeyframeEngine.evaluateProperty(kfs, KeyframeProperty.PERSPECTIVE, projectTimeUs, td?.perspective ?: 8f)

        val animDelta = AnimationEngine.evaluate(layer.animations, localTimeUs, durationUs)

        return EvaluatedLayer(
            layer = layer,
            posX = basePosX + animDelta.offsetXFraction,
            posY = basePosY + animDelta.offsetYFraction,
            scaleX = baseScaleX * animDelta.scaleMultiplierX,
            scaleY = baseScaleY * animDelta.scaleMultiplierY,
            rotationDeg = baseRot + animDelta.rotationDeltaDeg,
            opacity = (baseOpacity * animDelta.opacityMultiplier).coerceIn(0f, 1f),
            fontSizeSp = baseFontSize.coerceAtLeast(6f),
            letterSpacingEm = baseLetterSp + animDelta.letterSpacingDeltaEm,
            wordSpacingPx = baseWordSp,
            strokeWidthPx = baseStroke.coerceAtLeast(0f),
            shadowRadius = baseShadow.coerceAtLeast(0f),
            blurRadius = (baseBlur + animDelta.blurAddPx).coerceAtLeast(0f),
            threeDRotX = base3dX + animDelta.threeDRotXDelta,
            threeDRotY = base3dY + animDelta.threeDRotYDelta,
            threeDRotZ = base3dZ + animDelta.threeDRotZDelta,
            threeDPerspective = basePersp.coerceIn(2f, 20f),
            wipeProgress = animDelta.wipeProgress,
            textRevealFraction = animDelta.textRevealFraction,
            wordByWordMode = animDelta.wordByWordMode,
            glitchIntensity = (layer.effects.glitchIntensity + kotlin.math.abs(animDelta.glitchMultiplier)).coerceIn(0f, 1f),
            glowStrength = ((tp?.glowRadius ?: 0f) + layer.effects.glowStrength) * animDelta.glowMultiplier
        )
    }
}
