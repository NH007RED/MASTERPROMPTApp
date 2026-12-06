package com.nh.typemotion.data.repository

import com.nh.typemotion.model.AnimationConfig
import com.nh.typemotion.model.AnimationPresetType
import com.nh.typemotion.model.AspectRatio
import com.nh.typemotion.model.BackgroundConfig
import com.nh.typemotion.model.BackgroundType
import com.nh.typemotion.model.EasingType
import com.nh.typemotion.model.EffectConfig
import com.nh.typemotion.model.InterpolationType
import com.nh.typemotion.model.Keyframe
import com.nh.typemotion.model.KeyframeProperty
import com.nh.typemotion.model.LayerType
import com.nh.typemotion.model.MaterialType
import com.nh.typemotion.model.ParticleType
import com.nh.typemotion.model.Project
import com.nh.typemotion.model.ShapeLayerProps
import com.nh.typemotion.model.ShapeType
import com.nh.typemotion.model.TemplateCategory
import com.nh.typemotion.model.TemplateItem
import com.nh.typemotion.model.TextAlignMode
import com.nh.typemotion.model.TextLayerProps
import com.nh.typemotion.model.ThreeDTextProps
import com.nh.typemotion.model.TimelineLayer

object TemplateCatalog {

    private data class StyleSeed(
        val title: String,
        val subtitle: String,
        val bgStart: Long,
        val bgEnd: Long,
        val textFill: Long,
        val accent: Long,
        val preset: AnimationPresetType,
        val easing: EasingType,
        val is3D: Boolean = false,
        val glow: Float = 0f,
        val glitch: Float = 0f,
        val particles: ParticleType = ParticleType.NONE
    )

    private val seedsByCategory: Map<TemplateCategory, List<StyleSeed>> = mapOf(
        TemplateCategory.CINEMATIC_TITLES to listOf(
            StyleSeed("HORIZON", "A MOTION PICTURE", 0xFF050507L, 0xFF18181BL, 0xFFFFFFFFL, 0xFFE4E4E7L, AnimationPresetType.CINEMATIC_REVEAL, EasingType.EASE_OUT, particles = ParticleType.DUST),
            StyleSeed("ECLIPSE", "CHAPTER ONE", 0xFF09090BL, 0xFF27272AL, 0xFFF4F4F5L, 0xFFD4D4D8L, AnimationPresetType.TRACKING_EXPAND, EasingType.EASE_IN_OUT),
            StyleSeed("SOLSTICE", "DIRECTED BY STUDIO", 0xFF000000L, 0xFF1C1917L, 0xFFFEF3C7L, 0xFFF59E0BL, AnimationPresetType.BLUR_REVEAL, EasingType.EASE_OUT),
            StyleSeed("NOCTURNE", "ORIGINALS", 0xFF020617L, 0xFF0F172AL, 0xFFE2E8F0L, 0xFF38BDF8L, AnimationPresetType.FADE_IN, EasingType.EASE_IN_OUT, particles = ParticleType.DUST),
            StyleSeed("MONOLITH", "COMING SOON", 0xFF0A0A0AL, 0xFF262626L, 0xFFFFFFFFL, 0xFFA3A3A3L, AnimationPresetType.MASK_REVEAL, EasingType.CUBIC_BEZIER),
            StyleSeed("VANGUARD", "PROLOGUE", 0xFF111827L, 0xFF030712L, 0xFFF9FAFBL, 0xFF9CA3AFL, AnimationPresetType.SLIDE_UP, EasingType.EASE_OUT)
        ),
        TemplateCategory.THREE_D_TYPOGRAPHY to listOf(
            StyleSeed("DEPTH", "EXTRUDED 3D", 0xFF09090BL, 0xFF1E293BL, 0xFFFFFFFFL, 0xFF94A3B8L, AnimationPresetType.THREE_D_ROTATION, EasingType.EASE_IN_OUT, is3D = true),
            StyleSeed("CHROME", "METALLIC EDGE", 0xFF0F172AL, 0xFF334155L, 0xFFF8FAACL, 0xFFCBD5E1L, AnimationPresetType.THREE_D_ROTATION, EasingType.ELASTIC, is3D = true),
            StyleSeed("TITAN", "HEAVY BEVEL", 0xFF18181BL, 0xFF27272AL, 0xFFFAFAFAL, 0xFFEAB308L, AnimationPresetType.SCALE_IN, EasingType.BOUNCE, is3D = true),
            StyleSeed("PRISM", "GLOSSY FACE", 0xFF09090BL, 0xFF312E81L, 0xFFFFFFFFL, 0xFF818CF8L, AnimationPresetType.THREE_D_ROTATION, EasingType.EASE_OUT, is3D = true),
            StyleSeed("FORGE", "STUDIO 3D", 0xFF1C1917L, 0xFF44403CL, 0xFFF5F5F4L, 0xFFF97316L, AnimationPresetType.ZOOM_IN, EasingType.EASE_OUT, is3D = true),
            StyleSeed("VERTEX", "PERSPECTIVE", 0xFF000000L, 0xFF1E1B4BL, 0xFFE0E7FFL, 0xFF6366F1L, AnimationPresetType.THREE_D_ROTATION, EasingType.CUBIC_BEZIER, is3D = true)
        ),
        TemplateCategory.GAMING_TITLES to listOf(
            StyleSeed("VICTORY", "MATCH POINT", 0xFF09090BL, 0xFF450A0AL, 0xFFFFFFFFL, 0xFFEF4444L, AnimationPresetType.ZOOM_IN, EasingType.BOUNCE, glow = 12f),
            StyleSeed("RESPAWN", "SEASON 04", 0xFF020617L, 0xFF064E3BL, 0xFFECFDF5L, 0xFF10B981L, AnimationPresetType.GLITCH, EasingType.LINEAR, glitch = 0.45f),
            StyleSeed("OVERDRIVE", "ARENA LIVE", 0xFF1E1B4BL, 0xFF312E81L, 0xFFFFFFFFL, 0xFF38BDF8L, AnimationPresetType.SLIDE_LEFT, EasingType.ELASTIC, glow = 10f),
            StyleSeed("CLUTCH", "MVP HIGHLIGHT", 0xFF18181BL, 0xFF7C2D12L, 0xFFFFF7EDL, 0xFFFB923CL, AnimationPresetType.SCALE_IN, EasingType.BOUNCE),
            StyleSeed("CYBER", "LEVEL UP", 0xFF09090BL, 0xFF581C87L, 0xFFF5D0FEL, 0xFFD946EFL, AnimationPresetType.NEON_FLICKER, EasingType.LINEAR, glow = 14f),
            StyleSeed("APEX", "FINAL BOSS", 0xFF000000L, 0xFF27272AL, 0xFFFEF08AL, 0xFFEAB308L, AnimationPresetType.THREE_D_ROTATION, EasingType.EASE_OUT, is3D = true)
        ),
        TemplateCategory.NEON_TYPOGRAPHY to listOf(
            StyleSeed("NEON", "NIGHTS", 0xFF05050AL, 0xFF1E1B4BL, 0xFF67E8F9L, 0xFF06B6D4L, AnimationPresetType.NEON_FLICKER, EasingType.LINEAR, glow = 18f),
            StyleSeed("ELECTRIC", "PULSE", 0xFF09090BL, 0xFF4A044EL, 0xFFF0ABFAL, 0xFFD946EFL, AnimationPresetType.NEON_FLICKER, EasingType.EASE_OUT, glow = 16f),
            StyleSeed("LASER", "GRID 84", 0xFF020617L, 0xFF0C4A6EL, 0xFF38BDF8L, 0xFF0EA5E9L, AnimationPresetType.TRACKING_EXPAND, EasingType.EASE_OUT, glow = 16f),
            StyleSeed("ARCADE", "OPEN 24H", 0xFF09090BL, 0xFF450A0AL, 0xFFFCA5A5L, 0xFFEF4444L, AnimationPresetType.PULSE_LOOP, EasingType.EASE_IN_OUT, glow = 14f),
            StyleSeed("VOLTAGE", "HIGH ENERGY", 0xFF052E16L, 0xFF09090BL, 0xFF86EFACL, 0xFF22C55EL, AnimationPresetType.NEON_FLICKER, EasingType.LINEAR, glow = 18f),
            StyleSeed("SYNTH", "AFTERGLOW", 0xFF1E1B4BL, 0xFF701A75L, 0xFFFDE047L, 0xFFF43F5EL, AnimationPresetType.FADE_IN, EasingType.EASE_OUT, glow = 15f)
        ),
        TemplateCategory.MINIMAL_TYPOGRAPHY to listOf(
            StyleSeed("PURE", "ESSENTIAL DESIGN", 0xFFFFFFFFL, 0xFFF4F4F5L, 0xFF09090BL, 0xFF71717AL, AnimationPresetType.FADE_IN, EasingType.EASE_OUT),
            StyleSeed("FORM", "LESS IS MORE", 0xFFFAFAFAL, 0xFFE4E4E7L, 0xFF18181BL, 0xFF52525BL, AnimationPresetType.SLIDE_UP, EasingType.EASE_IN_OUT),
            StyleSeed("MONO", "STUDIO EDITION", 0xFF0A0A0AL, 0xFF18181BL, 0xFFFFFFFFL, 0xFFA1A1AAL, AnimationPresetType.MASK_REVEAL, EasingType.EASE_OUT),
            StyleSeed("SILENCE", "CLEAN LINES", 0xFFF4F4F5L, 0xFFFFFFFFL, 0xFF09090BL, 0xFF3F3F46L, AnimationPresetType.TRACKING_EXPAND, EasingType.EASE_OUT),
            StyleSeed("GRID", "SWISS TYPE", 0xFFFFFFFFL, 0xFFE4E4E7L, 0xFF000000L, 0xFF18181BL, AnimationPresetType.WIPE_TRANSITION, EasingType.CUBIC_BEZIER),
            StyleSeed("QUIET", "SPACE & TIME", 0xFF18181BL, 0xFF09090BL, 0xFFF4F4F5L, 0xFFA1A1AAL, AnimationPresetType.BLUR_REVEAL, EasingType.EASE_IN_OUT)
        ),
        TemplateCategory.MODERN_CORPORATE to listOf(
            StyleSeed("KEYNOTE", "ANNUAL SUMMIT", 0xFFFFFFFFL, 0xFFF1F5F9L, 0xFF0F172AL, 0xFF334155L, AnimationPresetType.SLIDE_UP, EasingType.EASE_OUT),
            StyleSeed("METRICS", "Q4 GROWTH", 0xFF0F172AL, 0xFF1E293BL, 0xFFF8FAACL, 0xFF38BDF8L, AnimationPresetType.WIPE_TRANSITION, EasingType.EASE_IN_OUT),
            StyleSeed("ENTERPRISE", "GLOBAL REACH", 0xFFF8FAACL, 0xFFE2E8F0L, 0xFF0F172AL, 0xFF0284C7L, AnimationPresetType.MASK_REVEAL, EasingType.CUBIC_BEZIER),
            StyleSeed("LAUNCH", "PRODUCT BRIEF", 0xFF09090BL, 0xFF27272AL, 0xFFFFFFFFL, 0xFFE4E4E7L, AnimationPresetType.LETTER_BY_LETTER, EasingType.EASE_OUT),
            StyleSeed("VISION", "ROADMAP 2027", 0xFFFFFFFFL, 0xFFE4E4E7L, 0xFF18181BL, 0xFF52525BL, AnimationPresetType.SCALE_IN, EasingType.EASE_OUT),
            StyleSeed("PARTNERS", "EXECUTIVE BRIEF", 0xFF1E293BL, 0xFF0F172AL, 0xFFFFFFFFL, 0xFF94A3B8L, AnimationPresetType.FADE_IN, EasingType.EASE_IN_OUT)
        ),
        TemplateCategory.SOCIAL_MEDIA_REELS to listOf(
            StyleSeed("TREND", "WATCH NOW", 0xFF09090BL, 0xFF27272AL, 0xFFFFFFFFL, 0xFFF43F5EL, AnimationPresetType.BOUNCE, EasingType.BOUNCE),
            StyleSeed("DAILY", "QUICK TIPS", 0xFFFFFFFFL, 0xFFF4F4F5L, 0xFF09090BL, 0xFF18181BL, AnimationPresetType.WORD_BY_WORD, EasingType.EASE_OUT),
            StyleSeed("DROP", "NEW ARRIVAL", 0xFF18181BL, 0xFF3F3F46L, 0xFFFEF08AL, 0xFFEAB308L, AnimationPresetType.ZOOM_IN, EasingType.ELASTIC),
            StyleSeed("RECAP", "WEEKEND VLOG", 0xFF0F172AL, 0xFF312E81L, 0xFFFFFFFFL, 0xFF818CF8L, AnimationPresetType.SLIDE_RIGHT, EasingType.EASE_OUT),
            StyleSeed("HOOK", "WAIT FOR IT", 0xFF000000L, 0xFF18181BL, 0xFFFFFFFFL, 0xFF22C55EL, AnimationPresetType.CHARACTER_REVEAL, EasingType.EASE_OUT),
            StyleSeed("STORY", "BEHIND SCENES", 0xFFFAF5FFL, 0xFFF3E8FFL, 0xFF3B0764L, 0xFF9333EAL, AnimationPresetType.SCALE_IN, EasingType.EASE_IN_OUT)
        ),
        TemplateCategory.YOUTUBE_INTRO to listOf(
            StyleSeed("SUBSCRIBE", "CREATOR CHANNEL", 0xFF09090BL, 0xFF450A0AL, 0xFFFFFFFFL, 0xFFEF4444L, AnimationPresetType.SLIDE_UP, EasingType.ELASTIC),
            StyleSeed("EPISODE 12", "TECH REVIEW", 0xFF0F172AL, 0xFF1E293BL, 0xFFF8FAACL, 0xFF38BDF8L, AnimationPresetType.MASK_REVEAL, EasingType.EASE_OUT),
            StyleSeed("STUDIO", "WEEKLY SHOW", 0xFFFFFFFFL, 0xFFE4E4E7L, 0xFF09090BL, 0xFF27272AL, AnimationPresetType.TRACKING_EXPAND, EasingType.EASE_OUT),
            StyleSeed("UNBOXING", "FIRST LOOK", 0xFF18181BL, 0xFF27272AL, 0xFFFFFFFFL, 0xFFF97316L, AnimationPresetType.ZOOM_IN, EasingType.EASE_OUT),
            StyleSeed("PODCAST", "LIVE SESSION", 0xFF09090BL, 0xFF14532DL, 0xFFDCFCE7L, 0xFF22C55EL, AnimationPresetType.TYPEWRITER, EasingType.LINEAR),
            StyleSeed("TUTORIAL", "STEP BY STEP", 0xFFF8FAACL, 0xFFCBD5E1L, 0xFF0F172AL, 0xFF0EA5E9L, AnimationPresetType.WORD_BY_WORD, EasingType.EASE_OUT)
        ),
        TemplateCategory.LOGO_TEXT to listOf(
            StyleSeed("APEX LABS", "DESIGN SYSTEM", 0xFF000000L, 0xFF18181BL, 0xFFFFFFFFL, 0xFFE4E4E7L, AnimationPresetType.TRACKING_EXPAND, EasingType.EASE_IN_OUT),
            StyleSeed("NORTH", "ARCHITECTURE", 0xFFFFFFFFL, 0xFFF4F4F5L, 0xFF09090BL, 0xFF52525BL, AnimationPresetType.MASK_REVEAL, EasingType.CUBIC_BEZIER),
            StyleSeed("KINETIC", "MOTION CO", 0xFF09090BL, 0xFF27272AL, 0xFFFFFFFFL, 0xFF38BDF8L, AnimationPresetType.ROTATE_IN, EasingType.ELASTIC),
            StyleSeed("ATELIER", "CRAFTED", 0xFF1C1917L, 0xFF292524L, 0xFFFEF3C7L, 0xFFD97706L, AnimationPresetType.CINEMATIC_REVEAL, EasingType.EASE_OUT),
            StyleSeed("VECTOR", "DIGITAL", 0xFF020617L, 0xFF0F172AL, 0xFFE2E8F0L, 0xFF6366F1L, AnimationPresetType.THREE_D_ROTATION, EasingType.EASE_OUT, is3D = true),
            StyleSeed("PUREFORM", "BRAND MARK", 0xFFFAFAFAL, 0xFFE4E4E7L, 0xFF09090BL, 0xFF18181BL, AnimationPresetType.SCALE_IN, EasingType.EASE_OUT)
        ),
        TemplateCategory.KINETIC_TYPOGRAPHY to listOf(
            StyleSeed("MOVE FAST", "BREAK LIMITS", 0xFF09090BL, 0xFF18181BL, 0xFFFFFFFFL, 0xFFFACC15L, AnimationPresetType.WORD_BY_WORD, EasingType.ELASTIC),
            StyleSeed("RHYTHM", "IN MOTION", 0xFFFFFFFFL, 0xFFE4E4E7L, 0xFF09090BL, 0xFF18181BL, AnimationPresetType.LETTER_BY_LETTER, EasingType.BOUNCE),
            StyleSeed("ENERGY", "NEVER STOPS", 0xFF18181BL, 0xFF3F3F46L, 0xFFFFFFFFL, 0xFF38BDF8L, AnimationPresetType.SLIDE_LEFT, EasingType.EASE_OUT),
            StyleSeed("FOCUS", "CREATE DAILY", 0xFF000000L, 0xFF27272AL, 0xFFF4F4F5L, 0xFFA1A1AAL, AnimationPresetType.CHARACTER_REVEAL, EasingType.EASE_IN_OUT),
            StyleSeed("IMPACT", "BOLD TYPE", 0xFF0F172AL, 0xFF1E293BL, 0xFFFEF08AL, 0xFFF59E0BL, AnimationPresetType.ZOOM_IN, EasingType.BOUNCE),
            StyleSeed("FLOW", "KEEP GOING", 0xFFF4F4F5L, 0xFFFFFFFFL, 0xFF09090BL, 0xFF3F3F46L, AnimationPresetType.PULSE_LOOP, EasingType.EASE_IN_OUT)
        ),
        TemplateCategory.GLITCH_EFFECTS to listOf(
            StyleSeed("SYSTEM", "SIGNAL LOST", 0xFF050505L, 0xFF18181BL, 0xFFFFFFFFL, 0xFFEF4444L, AnimationPresetType.GLITCH, EasingType.LINEAR, glitch = 0.7f),
            StyleSeed("CORRUPT", "DATA STREAM", 0xFF020617L, 0xFF1E1B4BL, 0xFF67E8F9L, 0xFFF43F5EL, AnimationPresetType.GLITCH, EasingType.LINEAR, glitch = 0.65f),
            StyleSeed("STATIC", "CHANNEL 99", 0xFF09090BL, 0xFF27272AL, 0xFFE4E4E7L, 0xFF22C55EL, AnimationPresetType.NEON_FLICKER, EasingType.LINEAR, glitch = 0.55f),
            StyleSeed("OVERRIDE", "ACCESS GRANTED", 0xFF000000L, 0xFF064E3BL, 0xFF6EE7B7L, 0xFF10B981L, AnimationPresetType.TYPEWRITER, EasingType.LINEAR, glitch = 0.4f),
            StyleSeed("SYNTAX", "ERROR 404", 0xFF09090BL, 0xFF450A0AL, 0xFFFECACAL, 0xFFEF4444L, AnimationPresetType.GLITCH, EasingType.LINEAR, glitch = 0.8f),
            StyleSeed("HACK", "TERMINAL", 0xFF052E16L, 0xFF000000L, 0xFF4ADE80L, 0xFF22C55EL, AnimationPresetType.CHARACTER_REVEAL, EasingType.LINEAR, glitch = 0.5f)
        ),
        TemplateCategory.RETRO_TYPOGRAPHY to listOf(
            StyleSeed("VINTAGE", "1978 EDITION", 0xFF451A03L, 0xFF78350FL, 0xFFFEF3C7L, 0xFFF59E0BL, AnimationPresetType.SLIDE_UP, EasingType.EASE_OUT),
            StyleSeed("CASSETTE", "SIDE A", 0xFF1C1917L, 0xFF44403CL, 0xFFFDE68AL, 0xFFFB923CL, AnimationPresetType.TYPEWRITER, EasingType.LINEAR),
            StyleSeed("POLAROID", "SUMMER 89", 0xFFFEFCE8L, 0xFFFEF08AL, 0xFF451A03L, 0xFFD97706L, AnimationPresetType.FADE_IN, EasingType.EASE_OUT),
            StyleSeed("DINER", "CLASSIC", 0xFF7F1D1DL, 0xFF450A0AL, 0xFFFEF2F2L, 0xFFFCA5A5L, AnimationPresetType.BOUNCE, EasingType.BOUNCE),
            StyleSeed("VHS", "PLAYBACK", 0xFF1E1B4BL, 0xFF312E81L, 0xFFE0E7FFL, 0xFFF472B6L, AnimationPresetType.GLITCH, EasingType.LINEAR, glitch = 0.3f),
            StyleSeed("GROOVE", "VINYL CLUB", 0xFF292524L, 0xFF1C1917L, 0xFFFED7AAL, 0xFFEA580CL, AnimationPresetType.ROTATE_IN, EasingType.EASE_OUT)
        ),
        TemplateCategory.LUXURY_TYPOGRAPHY to listOf(
            StyleSeed("MAISON", "PARIS", 0xFF09090BL, 0xFF1C1917L, 0xFFFEF3C7L, 0xFFD4AF37L, AnimationPresetType.CINEMATIC_REVEAL, EasingType.EASE_IN_OUT),
            StyleSeed("NOIR", "COLLECTION", 0xFF000000L, 0xFF0A0A0AL, 0xFFFFFFFFL, 0xFFD4D4D8L, AnimationPresetType.TRACKING_EXPAND, EasingType.EASE_OUT),
            StyleSeed("AURELIA", "FINE JEWELRY", 0xFF1C1917L, 0xFF292524L, 0xFFFDE68AL, 0xFFF59E0BL, AnimationPresetType.BLUR_REVEAL, EasingType.EASE_OUT, particles = ParticleType.SPARKS),
            StyleSeed("VELVET", "EVENING", 0xFF2E1065L, 0xFF09090BL, 0xFFFAF5FFL, 0xFFE9D5FFL, AnimationPresetType.FADE_IN, EasingType.EASE_IN_OUT),
            StyleSeed("CROWN", "HERITAGE", 0xFF0F172AL, 0xFF020617L, 0xFFFEF08AL, 0xFFEAB308L, AnimationPresetType.THREE_D_ROTATION, EasingType.EASE_OUT, is3D = true),
            StyleSeed("IVORY", "ATELIER", 0xFFFAF8F5L, 0xFFE7E5E4L, 0xFF1C1917L, 0xFF78716CL, AnimationPresetType.MASK_REVEAL, EasingType.CUBIC_BEZIER)
        ),
        TemplateCategory.SPORTS_TYPOGRAPHY to listOf(
            StyleSeed("CHAMPIONS", "FINALS", 0xFF09090BL, 0xFF1E293BL, 0xFFFFFFFFL, 0xFFEAB308L, AnimationPresetType.ZOOM_IN, EasingType.BOUNCE),
            StyleSeed("SPRINT", "NEW RECORD", 0xFF020617L, 0xFF0C4A6EL, 0xFFFFFFFFL, 0xFF38BDF8L, AnimationPresetType.SLIDE_RIGHT, EasingType.EASE_OUT),
            StyleSeed("STADIUM", "GAME DAY", 0xFF18181BL, 0xFF450A0AL, 0xFFFFFFFFL, 0xFFEF4444L, AnimationPresetType.SCALE_IN, EasingType.ELASTIC),
            StyleSeed("ENDURANCE", "TRAINING", 0xFF052E16L, 0xFF09090BL, 0xFFECFDF5L, 0xFF22C55EL, AnimationPresetType.WIPE_TRANSITION, EasingType.EASE_OUT),
            StyleSeed("KNOCKOUT", "ROUND 01", 0xFF000000L, 0xFF27272AL, 0xFFFEF08AL, 0xFFF97316L, AnimationPresetType.THREE_D_ROTATION, EasingType.BOUNCE, is3D = true),
            StyleSeed("VARSITY", "ALL STARS", 0xFF1E3A8AL, 0xFF0F172AL, 0xFFFFFFFFL, 0xFF93C5FDL, AnimationPresetType.WORD_BY_WORD, EasingType.EASE_OUT)
        ),
        TemplateCategory.MUSIC_VISUALIZER to listOf(
            StyleSeed("BASSLINE", "CLUB MIX", 0xFF09090BL, 0xFF4A044EL, 0xFFF5D0FEL, 0xFFD946EFL, AnimationPresetType.PULSE_LOOP, EasingType.EASE_IN_OUT, glow = 12f),
            StyleSeed("ACOUSTIC", "UNPLUGGED", 0xFF1C1917L, 0xFF44403CL, 0xFFFEF3C7L, 0xFFF59E0BL, AnimationPresetType.FADE_IN, EasingType.EASE_OUT),
            StyleSeed("TEMPO", "128 BPM", 0xFF020617L, 0xFF0E7490L, 0xFFECFEFFL, 0xFF22D3EEL, AnimationPresetType.PULSE_LOOP, EasingType.LINEAR, glow = 10f),
            StyleSeed("ALBUM", "OUT NOW", 0xFF000000L, 0xFF27272AL, 0xFFFFFFFFL, 0xFFA1A1AAL, AnimationPresetType.MASK_REVEAL, EasingType.EASE_OUT),
            StyleSeed("FESTIVAL", "MAIN STAGE", 0xFF312E81L, 0xFF701A75L, 0xFFFFFFFFL, 0xFFF43F5EL, AnimationPresetType.NEON_FLICKER, EasingType.EASE_OUT, particles = ParticleType.SPARKS),
            StyleSeed("LOFI", "LATE NIGHT", 0xFF1E1B4BL, 0xFF0F172AL, 0xFFE0E7FFL, 0xFF818CF8L, AnimationPresetType.BLUR_REVEAL, EasingType.EASE_IN_OUT)
        ),
        TemplateCategory.NEWS_HEADLINES to listOf(
            StyleSeed("BREAKING", "LIVE REPORT", 0xFF7F1D1DL, 0xFF450A0AL, 0xFFFFFFFFL, 0xFFEF4444L, AnimationPresetType.SLIDE_LEFT, EasingType.EASE_OUT),
            StyleSeed("HEADLINE", "DAILY BRIEF", 0xFFFFFFFFL, 0xFFF1F5F9L, 0xFF0F172AL, 0xFF1E293BL, AnimationPresetType.WIPE_TRANSITION, EasingType.EASE_OUT),
            StyleSeed("MARKETS", "CLOSING BELL", 0xFF0F172AL, 0xFF1E293BL, 0xFFF8FAACL, 0xFF22C55EL, AnimationPresetType.TYPEWRITER, EasingType.LINEAR),
            StyleSeed("WEATHER", "FORECAST", 0xFF0C4A6EL, 0xFF0284C7L, 0xFFFFFFFFL, 0xFFBAE6FDL, AnimationPresetType.SLIDE_UP, EasingType.EASE_OUT),
            StyleSeed("SPECIAL", "INVESTIGATION", 0xFF09090BL, 0xFF27272AL, 0xFFFFFFFFL, 0xFFF59E0BL, AnimationPresetType.MASK_REVEAL, EasingType.CUBIC_BEZIER),
            StyleSeed("UPDATE", "TECH DESK", 0xFFF8FAACL, 0xFFE2E8F0L, 0xFF09090BL, 0xFF0284C7L, AnimationPresetType.WORD_BY_WORD, EasingType.EASE_OUT)
        ),
        TemplateCategory.FESTIVAL_GREETINGS to listOf(
            StyleSeed("CELEBRATE", "JOY & LIGHT", 0xFF451A03L, 0xFF78350FL, 0xFFFEF3C7L, 0xFFFBBF24L, AnimationPresetType.SCALE_IN, EasingType.EASE_OUT, particles = ParticleType.SPARKS),
            StyleSeed("NEW YEAR", "2027", 0xFF09090BL, 0xFF1E1B4BL, 0xFFFEF08AL, 0xFFEAB308L, AnimationPresetType.THREE_D_ROTATION, EasingType.ELASTIC, is3D = true, particles = ParticleType.SPARKS),
            StyleSeed("WINTER", "WARM WISHES", 0xFF0F172AL, 0xFF1E3A8AL, 0xFFFFFFFFL, 0xFF93C5FDL, AnimationPresetType.FADE_IN, EasingType.EASE_OUT, particles = ParticleType.SNOW),
            StyleSeed("LANTERNS", "FESTIVAL", 0xFF7F1D1DL, 0xFF450A0AL, 0xFFFEF3C7L, 0xFFF59E0BL, AnimationPresetType.CINEMATIC_REVEAL, EasingType.EASE_OUT, particles = ParticleType.SPARKS),
            StyleSeed("HARVEST", "GRATITUDE", 0xFF431407L, 0xFF7C2D12L, 0xFFFFEDD5L, 0xFFFB923CL, AnimationPresetType.BLUR_REVEAL, EasingType.EASE_IN_OUT),
            StyleSeed("SPRING", "BLOOM", 0xFFFDF2F8L, 0xFFFCE7F3L, 0xFF831843L, 0xFFEC4899L, AnimationPresetType.LETTER_BY_LETTER, EasingType.EASE_OUT)
        ),
        TemplateCategory.BIRTHDAY_TITLES to listOf(
            StyleSeed("HAPPY BDAY", "MAKE A WISH", 0xFF3B0764L, 0xFF701A75L, 0xFFFFFFFFL, 0xFFF472B6L, AnimationPresetType.BOUNCE, EasingType.BOUNCE, particles = ParticleType.SPARKS),
            StyleSeed("PARTY", "TIME TO SHINE", 0xFF09090BL, 0xFF1E293BL, 0xFFFEF08AL, 0xFFEAB308L, AnimationPresetType.ZOOM_IN, EasingType.ELASTIC, particles = ParticleType.SPARKS),
            StyleSeed("CHEERS", "ANOTHER YEAR", 0xFFFAF5FFL, 0xFFF3E8FFL, 0xFF3B0764L, 0xFFA855F7L, AnimationPresetType.SLIDE_UP, EasingType.EASE_OUT),
            StyleSeed("MILESTONE", "30 YEARS", 0xFF1C1917L, 0xFF292524L, 0xFFFEF3C7L, 0xFFD97706L, AnimationPresetType.THREE_D_ROTATION, EasingType.EASE_OUT, is3D = true),
            StyleSeed("SURPRISE", "CELEBRATION", 0xFF0C4A6EL, 0xFF0369A1L, 0xFFFFFFFFL, 0xFF38BDF8L, AnimationPresetType.WORD_BY_WORD, EasingType.BOUNCE),
            StyleSeed("CAKE DAY", "BEST WISHES", 0xFFFFF1F2L, 0xFFFFE4E6L, 0xFF881337L, 0xFFF43F5EL, AnimationPresetType.CHARACTER_REVEAL, EasingType.EASE_OUT)
        ),
        TemplateCategory.TRAVEL_TITLES to listOf(
            StyleSeed("WANDER", "EXPLORE MORE", 0xFF0F172AL, 0xFF064E3BL, 0xFFFFFFFFL, 0xFF34D399L, AnimationPresetType.TRACKING_EXPAND, EasingType.EASE_OUT),
            StyleSeed("KYOTO", "AUTUMN DIARY", 0xFF450A0AL, 0xFF1C1917L, 0xFFFEF2F2L, 0xFFFCA5A5L, AnimationPresetType.CINEMATIC_REVEAL, EasingType.EASE_IN_OUT),
            StyleSeed("ALPINE", "SUMMIT TRAIL", 0xFF0C4A6EL, 0xFF1E293BL, 0xFFFFFFFFL, 0xFFBAE6FDL, AnimationPresetType.BLUR_REVEAL, EasingType.EASE_OUT, particles = ParticleType.SNOW),
            StyleSeed("COASTAL", "ROAD TRIP", 0xFFFEFCE8L, 0xFFE0F2FEL, 0xFF0C4A6EL, 0xFF0284C7L, AnimationPresetType.SLIDE_RIGHT, EasingType.EASE_OUT),
            StyleSeed("NOMAD", "PASSPORT", 0xFF1C1917L, 0xFF292524L, 0xFFF5F5F4L, 0xFFD6D3D1L, AnimationPresetType.TYPEWRITER, EasingType.LINEAR),
            StyleSeed("HORIZONS", "WORLD TOUR", 0xFF020617L, 0xFF1E3A8AL, 0xFFFFFFFFL, 0xFF60A5FAL, AnimationPresetType.MASK_REVEAL, EasingType.EASE_OUT)
        ),
        TemplateCategory.QUOTE_ANIMATIONS to listOf(
            StyleSeed("CREATE", "EVERY SINGLE DAY", 0xFFFFFFFFL, 0xFFF4F4F5L, 0xFF09090BL, 0xFF52525BL, AnimationPresetType.WORD_BY_WORD, EasingType.EASE_OUT),
            StyleSeed("BREATHE", "STAY PRESENT", 0xFF18181BL, 0xFF09090BL, 0xFFF4F4F5L, 0xFFA1A1AAL, AnimationPresetType.FADE_IN, EasingType.EASE_IN_OUT),
            StyleSeed("PERSIST", "UNTIL IT HAPPENS", 0xFF0F172AL, 0xFF1E293BL, 0xFFFFFFFFL, 0xFF94A3B8L, AnimationPresetType.TYPEWRITER, EasingType.LINEAR),
            StyleSeed("CLARITY", "LEADS TO ACTION", 0xFFFAFAFAL, 0xFFE4E4E7L, 0xFF18181BL, 0xFF71717AL, AnimationPresetType.LETTER_BY_LETTER, EasingType.EASE_OUT),
            StyleSeed("COURAGE", "START NOW", 0xFF1C1917L, 0xFF292524L, 0xFFFEF3C7L, 0xFFF59E0BL, AnimationPresetType.BLUR_REVEAL, EasingType.EASE_OUT),
            StyleSeed("BELIEVE", "IN THE PROCESS", 0xFF000000L, 0xFF18181BL, 0xFFFFFFFFL, 0xFFE4E4E7L, AnimationPresetType.CINEMATIC_REVEAL, EasingType.EASE_IN_OUT)
        )
    )

    val allTemplates: List<TemplateItem> by lazy {
        val list = mutableListOf<TemplateItem>()
        TemplateCategory.entries.forEach { category ->
            val seeds = seedsByCategory[category].orEmpty()
            seeds.forEachIndexed { idx, seed ->
                val templateId = "tpl_${category.name.lowercase()}_${idx + 1}"
                val durationUs = 4_000_000L + (idx % 3) * 1_000_000L
                val ratio = when (category) {
                    TemplateCategory.SOCIAL_MEDIA_REELS -> AspectRatio.RATIO_9_16
                    TemplateCategory.QUOTE_ANIMATIONS -> AspectRatio.RATIO_1_1
                    else -> AspectRatio.RATIO_16_9
                }

                val accentBar = TimelineLayer(
                    id = "${templateId}_bar",
                    name = "Accent Bar",
                    type = LayerType.SHAPE,
                    startTimeUs = 200_000L,
                    endTimeUs = durationUs,
                    zIndex = 0,
                    posX = 0.5f,
                    posY = 0.63f,
                    shapeProps = ShapeLayerProps(
                        shapeType = ShapeType.ROUNDED_RECT,
                        widthFraction = 0.28f,
                        heightFraction = 0.012f,
                        fillColor = seed.accent,
                        cornerRadiusPx = 8f
                    ),
                    animations = listOf(
                        AnimationConfig(
                            preset = AnimationPresetType.WIPE_TRANSITION,
                            startTimeUs = 200_000L,
                            durationUs = 800_000L,
                            easing = EasingType.EASE_OUT
                        )
                    )
                )

                val mainTitle = TimelineLayer(
                    id = "${templateId}_title",
                    name = "Main Title",
                    type = if (seed.is3D) LayerType.THREE_D_TEXT else LayerType.TEXT,
                    startTimeUs = 0L,
                    endTimeUs = durationUs,
                    zIndex = 1,
                    posX = 0.5f,
                    posY = 0.45f,
                    textProps = TextLayerProps(
                        text = seed.title,
                        fontSizeSp = if (seed.title.length > 8) 60f else 76f,
                        isBold = true,
                        letterSpacingEm = 0.08f,
                        alignment = TextAlignMode.CENTER,
                        fillColor = seed.textFill,
                        glowColor = seed.accent,
                        glowRadius = seed.glow,
                        shadowRadius = if (seed.glow > 0f) 0f else 8f
                    ),
                    threeDProps = if (seed.is3D) {
                        ThreeDTextProps(
                            enabled = true,
                            extrusionDepth = 0.28f,
                            frontMaterial = MaterialType.GLOSSY,
                            sideMaterial = MaterialType.METALLIC,
                            frontColor = seed.textFill,
                            sideColor = seed.accent,
                            rotationXDeg = 14f,
                            rotationYDeg = -18f
                        )
                    } else null,
                    animations = listOf(
                        AnimationConfig(
                            preset = seed.preset,
                            startTimeUs = 0L,
                            durationUs = 1_300_000L,
                            easing = seed.easing
                        )
                    ),
                    keyframes = listOf(
                        Keyframe(
                            timeUs = 0L,
                            property = KeyframeProperty.OPACITY,
                            value = 0f,
                            interpolation = InterpolationType.EASE_OUT
                        ),
                        Keyframe(
                            timeUs = 600_000L,
                            property = KeyframeProperty.OPACITY,
                            value = 1f,
                            interpolation = InterpolationType.LINEAR
                        )
                    ),
                    effects = EffectConfig(
                        glowStrength = seed.glow,
                        glitchIntensity = seed.glitch,
                        particleType = seed.particles,
                        particleDensity = 0.45f
                    )
                )

                val subTitle = TimelineLayer(
                    id = "${templateId}_sub",
                    name = "Subtitle",
                    type = LayerType.TEXT,
                    startTimeUs = 400_000L,
                    endTimeUs = durationUs,
                    zIndex = 2,
                    posX = 0.5f,
                    posY = 0.72f,
                    textProps = TextLayerProps(
                        text = seed.subtitle,
                        fontSizeSp = 24f,
                        isBold = false,
                        letterSpacingEm = 0.18f,
                        alignment = TextAlignMode.CENTER,
                        fillColor = seed.accent
                    ),
                    animations = listOf(
                        AnimationConfig(
                            preset = AnimationPresetType.FADE_IN,
                            startTimeUs = 400_000L,
                            durationUs = 900_000L,
                            easing = EasingType.EASE_OUT
                        )
                    )
                )

                val project = Project(
                    id = templateId,
                    name = "${seed.title} – ${category.displayName}",
                    aspectRatio = ratio,
                    fps = 30,
                    durationUs = durationUs,
                    background = BackgroundConfig(
                        type = BackgroundType.GRADIENT,
                        solidColor = seed.bgStart,
                        gradientStartColor = seed.bgStart,
                        gradientEndColor = seed.bgEnd,
                        gradientAngleDeg = 135f
                    ),
                    layers = listOf(accentBar, mainTitle, subTitle)
                )

                list.add(
                    TemplateItem(
                        id = templateId,
                        name = "${seed.title} ${idx + 1}",
                        category = category,
                        description = "${seed.subtitle} • ${seed.preset.displayName}",
                        project = project
                    )
                )
            }
        }
        list
    }

    fun byCategory(category: TemplateCategory): List<TemplateItem> =
        allTemplates.filter { it.category == category }

    fun findById(id: String): TemplateItem? =
        allTemplates.firstOrNull { it.id == id }
}
