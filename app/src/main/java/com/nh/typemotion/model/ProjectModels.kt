package com.nh.typemotion.model

import java.util.UUID

data class Project(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Untitled Project",
    val aspectRatio: AspectRatio = AspectRatio.RATIO_16_9,
    val fps: Int = 30,
    val durationUs: Long = 5_000_000L,
    val background: BackgroundConfig = BackgroundConfig(),
    val layers: List<TimelineLayer> = emptyList(),
    val beatMarkers: List<BeatMarker> = emptyList(),
    val markersUs: List<Long> = emptyList(),
    val version: Int = 1,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    fun canvasDimensions(shortSidePx: Int = 720): Pair<Int, Int> {
        val wRatio = aspectRatio.widthRatio
        val hRatio = aspectRatio.heightRatio
        val (w, h) = if (wRatio >= hRatio) {
            val width = (shortSidePx * wRatio) / hRatio
            width to shortSidePx
        } else {
            val height = (shortSidePx * hRatio) / wRatio
            shortSidePx to height
        }
        // Align to even numbers for H.264/H.265 MediaCodec compatibility
        return (w and 1.inv()) to (h and 1.inv())
    }
}

data class BackgroundConfig(
    val type: BackgroundType = BackgroundType.SOLID,
    val solidColor: Long = 0xFF0A0A0AL,
    val gradientStartColor: Long = 0xFF0A0A0AL,
    val gradientEndColor: Long = 0xFF27272AL,
    val gradientAngleDeg: Float = 135f,
    val mediaPath: String? = null,
    val blurRadius: Float = 0f,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f
)

data class TimelineLayer(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Layer",
    val type: LayerType = LayerType.TEXT,
    val startTimeUs: Long = 0L,
    val endTimeUs: Long = 5_000_000L,
    val zIndex: Int = 0,
    val isVisible: Boolean = true,
    val isLocked: Boolean = false,
    val isMuted: Boolean = false,
    val isSelected: Boolean = false,
    val groupId: String? = null,
    val posX: Float = 0.5f,
    val posY: Float = 0.5f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val rotationDeg: Float = 0f,
    val opacity: Float = 1f,
    val blendMode: BlendModeType = BlendModeType.NORMAL,
    val textProps: TextLayerProps? = null,
    val threeDProps: ThreeDTextProps? = null,
    val imageProps: ImageLayerProps? = null,
    val videoProps: VideoLayerProps? = null,
    val shapeProps: ShapeLayerProps? = null,
    val audioProps: AudioLayerProps? = null,
    val animations: List<AnimationConfig> = emptyList(),
    val keyframes: List<Keyframe> = emptyList(),
    val effects: EffectConfig = EffectConfig()
)

data class TextLayerProps(
    val text: String = "TYPEMOTION",
    val fontId: String = "sans_bold",
    val fontFamilyName: String = "Sans Serif",
    val fontFilePath: String? = null,
    val fontSizeSp: Float = 64f,
    val fontWeight: Int = 700,
    val isBold: Boolean = true,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val letterSpacingEm: Float = 0.02f,
    val wordSpacingPx: Float = 0f,
    val lineSpacingMultiplier: Float = 1.15f,
    val alignment: TextAlignMode = TextAlignMode.CENTER,
    val fillColor: Long = 0xFFFFFFFFL,
    val useGradientFill: Boolean = false,
    val gradientStartColor: Long = 0xFFFFFFFFL,
    val gradientEndColor: Long = 0xFFA1A1AAL,
    val strokeColor: Long = 0xFF000000L,
    val strokeWidthPx: Float = 0f,
    val shadowColor: Long = 0x88000000L,
    val shadowRadius: Float = 0f,
    val shadowOffsetX: Float = 4f,
    val shadowOffsetY: Float = 4f,
    val glowColor: Long = 0xFFFFFFFFL,
    val glowRadius: Float = 0f
)

data class ThreeDTextProps(
    val enabled: Boolean = false,
    val extrusionDepth: Float = 0.25f,
    val bevelSize: Float = 0.04f,
    val frontMaterial: MaterialType = MaterialType.GLOSSY,
    val sideMaterial: MaterialType = MaterialType.METALLIC,
    val frontColor: Long = 0xFFFFFFFFL,
    val sideColor: Long = 0xFF71717AL,
    val rotationXDeg: Float = 12f,
    val rotationYDeg: Float = -18f,
    val rotationZDeg: Float = 0f,
    val perspective: Float = 8f,
    val directionalLightIntensity: Float = 0.85f,
    val ambientLightIntensity: Float = 0.35f,
    val lightAzimuthDeg: Float = 45f,
    val reflectionStrength: Float = 0.4f,
    val castShadow: Boolean = true
)

data class ImageLayerProps(
    val filePath: String = "",
    val cornerRadiusPx: Float = 0f
)

data class VideoLayerProps(
    val filePath: String = "",
    val trimStartUs: Long = 0L,
    val trimEndUs: Long = 5_000_000L,
    val volume: Float = 1f
)

data class ShapeLayerProps(
    val shapeType: ShapeType = ShapeType.RECTANGLE,
    val widthFraction: Float = 0.5f,
    val heightFraction: Float = 0.15f,
    val fillColor: Long = 0xFFFFFFFFL,
    val strokeColor: Long = 0xFF000000L,
    val strokeWidthPx: Float = 0f,
    val cornerRadiusPx: Float = 16f
)

data class AudioLayerProps(
    val filePath: String = "",
    val title: String = "Audio Track",
    val trimStartUs: Long = 0L,
    val trimEndUs: Long = 5_000_000L,
    val volume: Float = 1f,
    val fadeInUs: Long = 0L,
    val fadeOutUs: Long = 0L,
    val waveformPeaks: List<Float> = emptyList()
)

data class AnimationConfig(
    val id: String = UUID.randomUUID().toString(),
    val preset: AnimationPresetType = AnimationPresetType.FADE_IN,
    val isInAnimation: Boolean = true,
    val startTimeUs: Long = 0L,
    val durationUs: Long = 1_000_000L,
    val delayUs: Long = 0L,
    val easing: EasingType = EasingType.EASE_OUT,
    val speed: Float = 1f,
    val reverse: Boolean = false,
    val loopCount: Int = 1
)

data class Keyframe(
    val id: String = UUID.randomUUID().toString(),
    val timeUs: Long = 0L,
    val property: KeyframeProperty = KeyframeProperty.OPACITY,
    val value: Float = 1f,
    val interpolation: InterpolationType = InterpolationType.EASE_IN_OUT,
    val bezierX1: Float = 0.42f,
    val bezierY1: Float = 0f,
    val bezierX2: Float = 0.58f,
    val bezierY2: Float = 1f
)

data class EffectConfig(
    val blurRadius: Float = 0f,
    val glowStrength: Float = 0f,
    val glitchIntensity: Float = 0f,
    val noiseAmount: Float = 0f,
    val lightStreaks: Float = 0f,
    val vignetteStrength: Float = 0f,
    val motionBlurStrength: Float = 0f,
    val particleType: ParticleType = ParticleType.NONE,
    val particleDensity: Float = 0.5f,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f
)

data class BeatMarker(
    val id: String = UUID.randomUUID().toString(),
    val timeUs: Long = 0L,
    val label: String = "Beat"
)

data class CustomFontInfo(
    val id: String,
    val displayName: String,
    val familyName: String,
    val filePath: String?,
    val isSystemBuiltIn: Boolean = false,
    val licenseNote: String = "Bundled system/open font"
)

data class TemplateItem(
    val id: String,
    val name: String,
    val category: TemplateCategory,
    val description: String,
    val project: Project
)

data class ExportConfig(
    val format: ExportFormat = ExportFormat.MP4_H264,
    val resolution: ExportResolution = ExportResolution.RES_720P,
    val aspectRatio: AspectRatio = AspectRatio.RATIO_16_9,
    val fps: Int = 30,
    val bitrateMbps: Int = 8,
    val includeAudio: Boolean = true,
    val transparentBackground: Boolean = false,
    val gifLoopForever: Boolean = true,
    val gifQuality: Int = 80
)

data class ExportRecord(
    val id: String,
    val projectId: String,
    val projectName: String,
    val format: ExportFormat,
    val filePath: String,
    val width: Int,
    val height: Int,
    val fps: Int,
    val durationUs: Long,
    val fileSizeBytes: Long,
    val hasAlpha: Boolean,
    val status: ExportStatus,
    val createdAtMs: Long
)

data class RecoverySnapshot(
    val id: String,
    val projectId: String,
    val projectName: String,
    val reason: String,
    val savedAtMs: Long,
    val projectJson: String
)

data class AppSettings(
    val onboardingCompleted: Boolean = false,
    val defaultFps: Int = 30,
    val defaultResolution: ExportResolution = ExportResolution.RES_720P,
    val autoSaveIntervalSec: Int = 10,
    val snapToMarkers: Boolean = true,
    val showSafeAreaGuides: Boolean = true
)
