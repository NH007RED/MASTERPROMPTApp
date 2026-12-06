package com.nh.typemotion.model

enum class LayerType {
    TEXT,
    THREE_D_TEXT,
    IMAGE,
    VIDEO,
    SHAPE,
    PARTICLE,
    AUDIO,
    BACKGROUND
}

enum class TextAlignMode {
    LEFT,
    CENTER,
    RIGHT
}

enum class BlendModeType {
    NORMAL,
    MULTIPLY,
    SCREEN,
    OVERLAY,
    ADD
}

enum class AnimationPresetType(val displayName: String, val isTextSequence: Boolean = false) {
    NONE("None"),
    FADE_IN("Fade In"),
    FADE_OUT("Fade Out"),
    SLIDE_UP("Slide Up"),
    SLIDE_DOWN("Slide Down"),
    SLIDE_LEFT("Slide Left"),
    SLIDE_RIGHT("Slide Right"),
    SCALE_IN("Scale In"),
    SCALE_OUT("Scale Out"),
    ZOOM_IN("Zoom In"),
    ZOOM_OUT("Zoom Out"),
    ROTATE_IN("Rotate In"),
    BOUNCE("Bounce"),
    ELASTIC("Elastic"),
    TYPEWRITER("Typewriter", isTextSequence = true),
    LETTER_BY_LETTER("Letter by Letter", isTextSequence = true),
    WORD_BY_WORD("Word by Word", isTextSequence = true),
    CHARACTER_REVEAL("Character Reveal", isTextSequence = true),
    MASK_REVEAL("Mask Reveal"),
    WIPE_TRANSITION("Wipe Transition"),
    BLUR_REVEAL("Blur Reveal"),
    GLITCH("Glitch"),
    NEON_FLICKER("Neon Flicker"),
    TRACKING_EXPAND("Tracking Expand"),
    THREE_D_ROTATION("3D Rotation"),
    CINEMATIC_REVEAL("Cinematic Reveal"),
    PULSE_LOOP("Pulse Loop")
}

enum class EasingType(val displayName: String) {
    LINEAR("Linear"),
    EASE_IN("Ease In"),
    EASE_OUT("Ease Out"),
    EASE_IN_OUT("Ease In Out"),
    CUBIC_BEZIER("Cubic Bezier"),
    BOUNCE("Bounce"),
    ELASTIC("Elastic")
}

enum class InterpolationType(val displayName: String) {
    LINEAR("Linear"),
    EASE_IN("Ease In"),
    EASE_OUT("Ease Out"),
    EASE_IN_OUT("Ease In Out"),
    CUBIC_BEZIER("Cubic Bezier"),
    HOLD("Hold")
}

enum class KeyframeProperty(val displayName: String, val defaultValue: Float) {
    POSITION_X("Position X", 0.5f),
    POSITION_Y("Position Y", 0.5f),
    SCALE_X("Scale X", 1.0f),
    SCALE_Y("Scale Y", 1.0f),
    ROTATION("Rotation", 0f),
    OPACITY("Opacity", 1.0f),
    FONT_SIZE("Font Size", 64f),
    LETTER_SPACING("Letter Spacing", 0f),
    WORD_SPACING("Word Spacing", 0f),
    COLOR_ARGB("Color", -1f),
    STROKE_WIDTH("Stroke Width", 0f),
    SHADOW_STRENGTH("Shadow Strength", 0f),
    BLUR("Blur", 0f),
    ROTATION_3D_X("3D Rot X", 0f),
    ROTATION_3D_Y("3D Rot Y", 0f),
    ROTATION_3D_Z("3D Rot Z", 0f),
    PERSPECTIVE("Perspective", 8f),
    VISIBILITY("Visibility", 1f)
}

enum class MaterialType(val displayName: String) {
    MATTE("Matte"),
    GLOSSY("Glossy"),
    METALLIC("Metallic")
}

enum class BackgroundType(val displayName: String) {
    SOLID("Solid Color"),
    GRADIENT("Gradient"),
    IMAGE("Image"),
    VIDEO("Video"),
    TRANSPARENT("Transparent")
}

enum class ShapeType(val displayName: String) {
    RECTANGLE("Rectangle"),
    ROUNDED_RECT("Rounded Rect"),
    CIRCLE("Circle"),
    LINE("Line")
}

enum class ParticleType(val displayName: String) {
    NONE("None"),
    DUST("Floating Dust"),
    SPARKS("Sparks"),
    SNOW("Snow"),
    BOKEH("Bokeh")
}

enum class ExportFormat(val displayName: String, val extension: String) {
    MP4_H264("MP4 (H.264)", "mp4"),
    MP4_H265("MP4 (H.265 / HEVC)", "mp4"),
    GIF("Animated GIF", "gif"),
    PNG_STILL("PNG Still Frame", "png"),
    PNG_SEQUENCE("Transparent PNG Sequence", "zip"),
    TRANSPARENT_VIDEO("Transparent Video (WebM VP9)", "webm")
}

enum class AspectRatio(val label: String, val widthRatio: Int, val heightRatio: Int) {
    RATIO_16_9("16:9", 16, 9),
    RATIO_9_16("9:16", 9, 16),
    RATIO_1_1("1:1", 1, 1),
    RATIO_4_5("4:5", 4, 5)
}

enum class ExportResolution(val label: String, val shortSidePx: Int) {
    RES_480P("480p", 480),
    RES_720P("720p", 720),
    RES_1080P("1080p", 1080),
    RES_4K("4K", 2160)
}

enum class ExportStatus {
    QUEUED,
    RENDERING,
    COMPLETED,
    FAILED,
    CANCELLED
}

enum class TemplateCategory(val displayName: String) {
    CINEMATIC_TITLES("Cinematic Titles"),
    THREE_D_TYPOGRAPHY("3D Typography"),
    GAMING_TITLES("Gaming Titles"),
    NEON_TYPOGRAPHY("Neon Typography"),
    MINIMAL_TYPOGRAPHY("Minimal Typography"),
    MODERN_CORPORATE("Modern Corporate Titles"),
    SOCIAL_MEDIA_REELS("Social Media Reels"),
    YOUTUBE_INTRO("YouTube Intro Titles"),
    LOGO_TEXT("Logo Text Animation"),
    KINETIC_TYPOGRAPHY("Kinetic Typography"),
    GLITCH_EFFECTS("Glitch Effects"),
    RETRO_TYPOGRAPHY("Retro Typography"),
    LUXURY_TYPOGRAPHY("Luxury Typography"),
    SPORTS_TYPOGRAPHY("Sports Typography"),
    MUSIC_VISUALIZER("Music Visualizer Titles"),
    NEWS_HEADLINES("News Headlines"),
    FESTIVAL_GREETINGS("Festival Greetings"),
    BIRTHDAY_TITLES("Birthday Titles"),
    TRAVEL_TITLES("Travel Titles"),
    QUOTE_ANIMATIONS("Quote Animations")
}
