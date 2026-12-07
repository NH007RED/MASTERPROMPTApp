package com.nh.typemotion.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.typemotion.model.BackgroundType
import com.nh.typemotion.ui.components.ColorSwatchPicker
import com.nh.typemotion.ui.components.LabeledSlider
import com.nh.typemotion.ui.components.PrimaryBlackButton
import com.nh.typemotion.ui.components.ProjectPreviewViewport
import com.nh.typemotion.ui.components.SecondaryOutlineButton
import com.nh.typemotion.ui.components.StudioCard
import com.nh.typemotion.ui.components.StudioTopBar
import com.nh.typemotion.ui.theme.TypeMotionColors
import com.nh.typemotion.viewmodel.MainViewModel

@Composable
fun FontLibraryScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenImport: () -> Unit
) {
    val fonts by viewModel.fonts.collectAsStateWithLifecycle()
    val activeLayer = viewModel.selectedLayer()

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = {
            StudioTopBar(
                title = "Font Library",
                subtitle = "${fonts.size} available fonts",
                onBack = onBack,
                actions = {
                    IconButton(onClick = onOpenImport) {
                        Icon(Icons.Rounded.Add, contentDescription = "Import Font")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                PrimaryBlackButton(
                    text = "Import Custom Font (TTF / OTF)",
                    onClick = onOpenImport,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            items(fonts, key = { it.id }) { font ->
                val isSelected = activeLayer?.textProps?.fontId == font.id
                StudioCard(onClick = {
                    viewModel.mutateSelectedLayer("Change Font") { l ->
                        l.copy(
                            textProps = l.textProps?.copy(
                                fontId = font.id,
                                fontFamilyName = font.displayName,
                                fontFilePath = font.filePath
                            )
                        )
                    }
                    onBack()
                }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(font.displayName, fontWeight = FontWeight.SemiBold)
                            Text(font.licenseNote, style = MaterialTheme.typography.labelMedium, color = TypeMotionColors.SubtleText)
                        }
                        if (isSelected) {
                            Text("ACTIVE", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        if (!font.isSystemBuiltIn) {
                            IconButton(onClick = { viewModel.deleteFont(font) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete Font")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomFontImportScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val status by viewModel.statusMessage.collectAsStateWithLifecycle()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importCustomFont(uri)
    }

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = { StudioTopBar(title = "Import Custom Font", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            StudioCard {
                Icon(Icons.Rounded.FontDownload, contentDescription = null)
                Spacer(Modifier.height(8.dp))
                Text("Supported Formats: TTF & OTF", fontWeight = FontWeight.SemiBold)
                Text(
                    "Fonts are validated locally via Android FreeType/Skia and stored in app-private storage. Ensure you have redistribution rights before exporting commercial projects.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TypeMotionColors.SubtleText
                )
            }
            PrimaryBlackButton(
                text = "Select TTF / OTF File",
                onClick = { launcher.launch(arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/octet-stream", "*/*")) },
                modifier = Modifier.fillMaxWidth()
            )
            val msg = status
            if (!msg.isNullOrBlank()) {
                StudioCard {
                    Text(msg, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
fun BackgroundEditorScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenMediaImport: () -> Unit
) {
    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val playheadUs by viewModel.playheadUs.collectAsStateWithLifecycle()
    val bg = project?.background ?: return

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = { StudioTopBar(title = "Background Editor", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ProjectPreviewViewport(project, playheadUs, viewModel.compositor, previewShortSidePx = 360)
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BackgroundType.entries.forEach { t ->
                        FilterChip(
                            selected = bg.type == t,
                            onClick = {
                                viewModel.mutateProject("BG Type") { it.copy(background = it.background.copy(type = t)) }
                            },
                            label = { Text(t.displayName) }
                        )
                    }
                }
            }
            if (bg.type == BackgroundType.SOLID) {
                item {
                    ColorSwatchPicker("Solid Background Color", bg.solidColor) { c ->
                        viewModel.mutateProject("BG Color") { it.copy(background = it.background.copy(solidColor = c)) }
                    }
                }
            }
            if (bg.type == BackgroundType.GRADIENT) {
                item {
                    ColorSwatchPicker("Gradient Start", bg.gradientStartColor) { c ->
                        viewModel.mutateProject("Gradient Start") { it.copy(background = it.background.copy(gradientStartColor = c)) }
                    }
                    Spacer(Modifier.height(10.dp))
                    ColorSwatchPicker("Gradient End", bg.gradientEndColor) { c ->
                        viewModel.mutateProject("Gradient End") { it.copy(background = it.background.copy(gradientEndColor = c)) }
                    }
                    Spacer(Modifier.height(10.dp))
                    LabeledSlider(
                        label = "Gradient Angle",
                        value = bg.gradientAngleDeg,
                        valueRange = 0f..360f,
                        valueLabel = "${bg.gradientAngleDeg.toInt()}°",
                        onValueChange = { deg ->
                            viewModel.mutateProject("Gradient Angle") { it.copy(background = it.background.copy(gradientAngleDeg = deg)) }
                        }
                    )
                }
            }
            if (bg.type == BackgroundType.IMAGE || bg.type == BackgroundType.VIDEO) {
                item {
                    SecondaryOutlineButton(
                        text = "Import Background Image / Video",
                        onClick = onOpenMediaImport,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun ImageVideoBackgroundImportScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val imgLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.importBackgroundMedia(uri, isVideo = false)
            onBack()
        }
    }
    val vidLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.importBackgroundMedia(uri, isVideo = true)
            onBack()
        }
    }

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = { StudioTopBar(title = "Import Background Media", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PrimaryBlackButton(
                text = "Import Image Background",
                onClick = { imgLauncher.launch(arrayOf("image/*")) },
                modifier = Modifier.fillMaxWidth()
            )
            SecondaryOutlineButton(
                text = "Import Video Background",
                onClick = { vidLauncher.launch(arrayOf("video/*")) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
