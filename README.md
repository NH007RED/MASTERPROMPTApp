# TypeMotion – Animated Typography Studio

TypeMotion is a 100% offline Android Studio application for animated typography, kinetic titles, 3D extruded text, keyframe motion graphics, audio waveform synchronization, and real on-device video/GIF/PNG exporting.

## Key Features
- **31 Functional Screens** with Premium White + Black Material 3 UI and dark preview viewport.
- **120+ Editable Local Templates** across 20 categories (`TemplateCatalog`).
- **Deterministic Rendering Engine**: Preview and Export share the exact same `TimelineEvaluator`, `KeyframeEngine`, `AnimationEngine`, `TypographyRenderer`, `ThreeDRenderer`, `EffectsPipeline`, and `FrameCompositor`.
- **Genuine 3D Extruded Text**: Extracts glyph vector contours and builds extruded 3D geometry with perspective projection, Matte/Glossy/Metallic Blinn-Phong lighting, and X/Y/Z rotation.
- **Audio Engine**: `MediaExtractor` + `MediaCodec` PCM waveform peak extraction, trim/fade/volume controls, and manual beat marker snapping.
- **Real Export Engine**:
  - MP4 (H.264 / H.265 where supported) via Android `MediaCodec` + `MediaMuxer` with audio muxing.
  - Animated GIF89a via pure-Kotlin LZW encoder (`SimpleGifEncoder`).
  - PNG Still & Transparent PNG Sequence (ZIP) preserving full ARGB_8888 alpha.
- **Offline & Private**: Zero `INTERNET` permission, zero analytics, Storage Access Framework (SAF) for media/font import, and Room Database with 18 entities + auto-save recovery.

## Build Instructions (CI / Desktop / Phone-Friendly)

### Desktop / GitHub Actions
```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew lint
```

### Phone-Friendly Build (GitHub Actions)
Push this repository to GitHub; `.github/workflows/android.yml` automatically runs `gradle testDebugUnitTest` and `gradle assembleDebug` on JDK 17 + Gradle 8.7 and produces the debug APK artifact.
