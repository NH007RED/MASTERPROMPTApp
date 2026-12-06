# TypeMotion – Animated Typography Studio: Architecture Plan

## Phase 1: Project Identity & Core Specifications
- **App Name**: TypeMotion – Animated Typography Studio
- **Package ID**: `com.nh.typemotion`
- **SDK & Toolchain**: `compileSdk = 35`, `minSdk = 26`, `targetSdk = 35`, JDK 17, Gradle 8.7, AGP 8.5.2, Kotlin 2.0.21, Compose BOM `2024.10.01`, `org.jetbrains.kotlin.plugin.compose`, `android.enableR8.fullMode=false`
- **Theme Palette**: Premium White + Black (`#FFFFFF` background, `#0A0A0A` primary text & primary action buttons, `#F4F4F6` secondary cards/surfaces, `#E4E4E7` borders, `#000000` dark preview viewport surface).
- **Offline & Privacy**: Zero `INTERNET` permission, zero analytics, zero cloud sync. Storage Access Framework (SAF) + app-private storage + `MediaStore` export.

## Phase 2: Navigation Routes (31 Screens)
1. `splash` -> `SplashScreen`
2. `onboarding` -> `OnboardingScreen`
3. `home` -> `HomeDashboardScreen`
4. `projects` -> `ProjectLibraryScreen`
5. `create_project` -> `CreateNewProjectScreen`
6. `templates` -> `TemplateGalleryScreen`
7. `template_category/{category}` -> `TemplateCategoryScreen`
8. `editor` -> `TypographyEditorScreen`
9. `text_properties` -> `TextLayerPropertiesScreen`
10. `animations` -> `AnimationPresetGalleryScreen`
11. `keyframes` -> `KeyframeEditorScreen`
12. `timeline` -> `MultiLayerTimelineEditorScreen`
13. `fonts` -> `FontLibraryScreen`
14. `font_import` -> `CustomFontImportScreen`
15. `background` -> `BackgroundEditorScreen`
16. `bg_media_import` -> `ImageVideoBackgroundImportScreen`
17. `three_d_text` -> `ThreeDTextEditorScreen`
18. `material_lighting` -> `MaterialLightingEditorScreen`
19. `effects` -> `EffectsStudioScreen`
20. `audio_editor` -> `AudioImportEditorScreen`
21. `audio_waveform` -> `AudioWaveformScreen`
22. `music_sync` -> `MusicSyncEditorScreen`
23. `preview` -> `PreviewScreen`
24. `export_settings` -> `ExportSettingsScreen`
25. `rendering_progress` -> `RenderingProgressScreen`
26. `export_complete` -> `ExportCompleteScreen`
27. `recovery` -> `AutoSaveRecoveryScreen`
28. `project_settings` -> `ProjectSettingsScreen`
29. `storage` -> `StorageManagementScreen`
30. `app_settings` -> `AppSettingsScreen`
31. `about` -> `AboutAndLicensesScreen`

## Room Database Entities (18 Entities)
1. `ProjectEntity`
2. `ProjectAssetEntity`
3. `TimelineLayerEntity`
4. `TextLayerEntity`
5. `ImageLayerEntity`
6. `VideoLayerEntity`
7. `AudioLayerEntity`
8. `ShapeLayerEntity`
9. `KeyframeEntity`
10. `AnimationEntity`
11. `FontEntity`
12. `EffectEntity`
13. `BackgroundEntity`
14. `ExportEntity`
15. `EditingHistoryEntity`
16. `RecoveryEntity`
17. `TemplateEntity`
18. `BeatMarkerEntity`

## Package Mapping
- `com.nh.typemotion.model`: Enums, immutable data classes, R8-safe `JSONObject` project codec
- `com.nh.typemotion.data.db`: 18 Room entities, DAOs, database & migration
- `com.nh.typemotion.data.repository`: `SettingsStore` (DataStore), `TemplateCatalog` (105+ editable templates), `ProjectRepository`
- `com.nh.typemotion.engine`: `Timebase`, `EasingEngine`, `KeyframeEngine`, `AnimationEngine`, `TimelineEvaluator`, `UndoRedoManager`, `TypographyRenderer`, `ThreeDRenderer`, `EffectsPipeline`, `FrameCompositor`, `AudioEngine`, `FontManager`, `ExportEngine`
- `com.nh.typemotion.viewmodel`: `MainViewModel`
- `com.nh.typemotion.ui.theme`: `Theme.kt`
- `com.nh.typemotion.ui.components`: `CommonComponents.kt`, `PreviewCanvas.kt`
- `com.nh.typemotion.ui.screens`: 8 grouped screen files covering all 31 screens
- `com.nh.typemotion.ui.navigation`: `NavRoutes.kt`, `TypeMotionNavHost.kt`
- `com.nh.typemotion`: `MainActivity.kt`, `TypeMotionApp.kt`
