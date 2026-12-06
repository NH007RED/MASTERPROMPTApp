package com.nh.typemotion.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nh.typemotion.model.TemplateCategory
import com.nh.typemotion.ui.screens.AboutAndLicensesScreen
import com.nh.typemotion.ui.screens.AnimationPresetGalleryScreen
import com.nh.typemotion.ui.screens.AppSettingsScreen
import com.nh.typemotion.ui.screens.AudioImportEditorScreen
import com.nh.typemotion.ui.screens.AudioWaveformScreen
import com.nh.typemotion.ui.screens.AutoSaveRecoveryScreen
import com.nh.typemotion.ui.screens.BackgroundEditorScreen
import com.nh.typemotion.ui.screens.CreateNewProjectScreen
import com.nh.typemotion.ui.screens.CustomFontImportScreen
import com.nh.typemotion.ui.screens.EffectsStudioScreen
import com.nh.typemotion.ui.screens.ExportCompleteScreen
import com.nh.typemotion.ui.screens.ExportSettingsScreen
import com.nh.typemotion.ui.screens.FontLibraryScreen
import com.nh.typemotion.ui.screens.HomeDashboardScreen
import com.nh.typemotion.ui.screens.ImageVideoBackgroundImportScreen
import com.nh.typemotion.ui.screens.KeyframeEditorScreen
import com.nh.typemotion.ui.screens.MaterialLightingEditorScreen
import com.nh.typemotion.ui.screens.MultiLayerTimelineEditorScreen
import com.nh.typemotion.ui.screens.MusicSyncEditorScreen
import com.nh.typemotion.ui.screens.OnboardingScreen
import com.nh.typemotion.ui.screens.PreviewScreen
import com.nh.typemotion.ui.screens.ProjectLibraryScreen
import com.nh.typemotion.ui.screens.ProjectSettingsScreen
import com.nh.typemotion.ui.screens.RenderingProgressScreen
import com.nh.typemotion.ui.screens.SplashScreen
import com.nh.typemotion.ui.screens.StorageManagementScreen
import com.nh.typemotion.ui.screens.TemplateCategoryScreen
import com.nh.typemotion.ui.screens.TemplateGalleryScreen
import com.nh.typemotion.ui.screens.TextLayerPropertiesScreen
import com.nh.typemotion.ui.screens.ThreeDTextEditorScreen
import com.nh.typemotion.ui.screens.TypographyEditorScreen
import com.nh.typemotion.viewmodel.MainViewModel

@Composable
fun TypeMotionNavHost(viewModel: MainViewModel) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = NavRoutes.SPLASH) {
        composable(NavRoutes.SPLASH) {
            SplashScreen(
                viewModel = viewModel,
                onNavigateHome = {
                    navController.navigate(NavRoutes.HOME) {
                        popUpTo(NavRoutes.SPLASH) { inclusive = true }
                    }
                },
                onNavigateOnboarding = {
                    navController.navigate(NavRoutes.ONBOARDING) {
                        popUpTo(NavRoutes.SPLASH) { inclusive = true }
                    }
                }
            )
        }
        composable(NavRoutes.ONBOARDING) {
            OnboardingScreen(
                viewModel = viewModel,
                onFinish = {
                    navController.navigate(NavRoutes.HOME) {
                        popUpTo(NavRoutes.ONBOARDING) { inclusive = true }
                    }
                }
            )
        }
        composable(NavRoutes.HOME) {
            HomeDashboardScreen(
                viewModel = viewModel,
                onCreateProject = { navController.navigate(NavRoutes.CREATE_PROJECT) },
                onOpenProjects = { navController.navigate(NavRoutes.PROJECTS) },
                onOpenTemplates = { navController.navigate(NavRoutes.TEMPLATES) },
                onOpenCategory = { cat -> navController.navigate(NavRoutes.templateCategoryRoute(cat.name)) },
                onOpenEditor = { navController.navigate(NavRoutes.EDITOR) },
                onOpenRecovery = { navController.navigate(NavRoutes.RECOVERY) },
                onOpenStorage = { navController.navigate(NavRoutes.STORAGE) },
                onOpenSettings = { navController.navigate(NavRoutes.APP_SETTINGS) }
            )
        }
        composable(NavRoutes.PROJECTS) {
            ProjectLibraryScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onCreateProject = { navController.navigate(NavRoutes.CREATE_PROJECT) },
                onOpenEditor = { navController.navigate(NavRoutes.EDITOR) }
            )
        }
        composable(NavRoutes.CREATE_PROJECT) {
            CreateNewProjectScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onCreated = {
                    navController.navigate(NavRoutes.EDITOR) {
                        popUpTo(NavRoutes.CREATE_PROJECT) { inclusive = true }
                    }
                }
            )
        }
        composable(NavRoutes.TEMPLATES) {
            TemplateGalleryScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenCategory = { cat -> navController.navigate(NavRoutes.templateCategoryRoute(cat.name)) },
                onUseTemplate = { navController.navigate(NavRoutes.EDITOR) }
            )
        }
        composable(
            route = NavRoutes.TEMPLATE_CATEGORY,
            arguments = listOf(navArgument("category") { type = NavType.StringType })
        ) { backStackEntry ->
            val catName = backStackEntry.arguments?.getString("category").orEmpty()
            val category = runCatching { TemplateCategory.valueOf(catName) }
                .getOrDefault(TemplateCategory.CINEMATIC_TITLES)
            TemplateCategoryScreen(
                category = category,
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onUseTemplate = { navController.navigate(NavRoutes.EDITOR) }
            )
        }
        composable(NavRoutes.EDITOR) {
            TypographyEditorScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenTextProps = { navController.navigate(NavRoutes.TEXT_PROPERTIES) },
                onOpenAnimations = { navController.navigate(NavRoutes.ANIMATIONS) },
                onOpenKeyframes = { navController.navigate(NavRoutes.KEYFRAMES) },
                onOpenTimeline = { navController.navigate(NavRoutes.TIMELINE) },
                onOpenFonts = { navController.navigate(NavRoutes.FONTS) },
                onOpenBackground = { navController.navigate(NavRoutes.BACKGROUND) },
                onOpenThreeD = { navController.navigate(NavRoutes.THREE_D_TEXT) },
                onOpenEffects = { navController.navigate(NavRoutes.EFFECTS) },
                onOpenAudio = { navController.navigate(NavRoutes.AUDIO_EDITOR) },
                onOpenPreview = { navController.navigate(NavRoutes.PREVIEW) },
                onOpenExport = { navController.navigate(NavRoutes.EXPORT_SETTINGS) },
                onOpenProjectSettings = { navController.navigate(NavRoutes.PROJECT_SETTINGS) }
            )
        }
        composable(NavRoutes.TEXT_PROPERTIES) {
            TextLayerPropertiesScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenFonts = { navController.navigate(NavRoutes.FONTS) }
            )
        }
        composable(NavRoutes.ANIMATIONS) {
            AnimationPresetGalleryScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.KEYFRAMES) {
            KeyframeEditorScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.TIMELINE) {
            MultiLayerTimelineEditorScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.FONTS) {
            FontLibraryScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenImport = { navController.navigate(NavRoutes.FONT_IMPORT) }
            )
        }
        composable(NavRoutes.FONT_IMPORT) {
            CustomFontImportScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.BACKGROUND) {
            BackgroundEditorScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenMediaImport = { navController.navigate(NavRoutes.BG_MEDIA_IMPORT) }
            )
        }
        composable(NavRoutes.BG_MEDIA_IMPORT) {
            ImageVideoBackgroundImportScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.THREE_D_TEXT) {
            ThreeDTextEditorScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenMaterialLighting = { navController.navigate(NavRoutes.MATERIAL_LIGHTING) }
            )
        }
        composable(NavRoutes.MATERIAL_LIGHTING) {
            MaterialLightingEditorScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.EFFECTS) {
            EffectsStudioScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.AUDIO_EDITOR) {
            AudioImportEditorScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenWaveform = { navController.navigate(NavRoutes.AUDIO_WAVEFORM) },
                onOpenMusicSync = { navController.navigate(NavRoutes.MUSIC_SYNC) }
            )
        }
        composable(NavRoutes.AUDIO_WAVEFORM) {
            AudioWaveformScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.MUSIC_SYNC) {
            MusicSyncEditorScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.PREVIEW) {
            PreviewScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenExport = { navController.navigate(NavRoutes.EXPORT_SETTINGS) }
            )
        }
        composable(NavRoutes.EXPORT_SETTINGS) {
            ExportSettingsScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onStartRender = { navController.navigate(NavRoutes.RENDERING_PROGRESS) }
            )
        }
        composable(NavRoutes.RENDERING_PROGRESS) {
            RenderingProgressScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onExportComplete = {
                    navController.navigate(NavRoutes.EXPORT_COMPLETE) {
                        popUpTo(NavRoutes.RENDERING_PROGRESS) { inclusive = true }
                    }
                }
            )
        }
        composable(NavRoutes.EXPORT_COMPLETE) {
            ExportCompleteScreen(
                viewModel = viewModel,
                onBackToEditor = {
                    navController.popBackStack(NavRoutes.EDITOR, inclusive = false)
                },
                onBackHome = {
                    navController.popBackStack(NavRoutes.HOME, inclusive = false)
                }
            )
        }
        composable(NavRoutes.RECOVERY) {
            AutoSaveRecoveryScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onRestoredToEditor = { navController.navigate(NavRoutes.EDITOR) }
            )
        }
        composable(NavRoutes.PROJECT_SETTINGS) {
            ProjectSettingsScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.STORAGE) {
            StorageManagementScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(NavRoutes.APP_SETTINGS) {
            AppSettingsScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenAbout = { navController.navigate(NavRoutes.ABOUT) }
            )
        }
        composable(NavRoutes.ABOUT) {
            AboutAndLicensesScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
