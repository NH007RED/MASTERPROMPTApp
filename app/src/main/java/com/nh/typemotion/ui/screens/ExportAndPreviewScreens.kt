package com.nh.typemotion.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.typemotion.engine.Timebase
import com.nh.typemotion.model.ExportFormat
import com.nh.typemotion.model.ExportResolution
import com.nh.typemotion.ui.components.PrimaryBlackButton
import com.nh.typemotion.ui.components.ProjectPreviewViewport
import com.nh.typemotion.ui.components.SecondaryOutlineButton
import com.nh.typemotion.ui.components.StudioCard
import com.nh.typemotion.ui.components.StudioTopBar
import com.nh.typemotion.ui.components.formatBytes
import com.nh.typemotion.ui.theme.TypeMotionColors
import com.nh.typemotion.viewmodel.MainViewModel

@Composable
fun PreviewScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenExport: () -> Unit
) {
    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val playheadUs by viewModel.playheadUs.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val proj = project

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = { StudioTopBar(title = "Full Preview", subtitle = proj?.name, onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ProjectPreviewViewport(proj, playheadUs, viewModel.compositor, previewShortSidePx = 640)
            if (proj != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.togglePlayback() }) {
                        Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play/Pause")
                    }
                    Slider(
                        value = playheadUs.toFloat(),
                        onValueChange = { viewModel.seekTo(it.toLong()) },
                        valueRange = 0f..proj.durationUs.toFloat().coerceAtLeast(1f),
                        modifier = Modifier.weight(1f)
                    )
                    Text("${Timebase.formatTimecode(playheadUs)} / ${Timebase.formatTimecode(proj.durationUs)}")
                }
            }
            PrimaryBlackButton(
                text = "Proceed to Export",
                onClick = onOpenExport,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun ExportSettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onStartRender: () -> Unit
) {
    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val config by viewModel.exportConfig.collectAsStateWithLifecycle()
    val caps by viewModel.capabilities.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.refreshCapabilities() }

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = { StudioTopBar(title = "Export Settings", subtitle = project?.name, onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("Export Format", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExportFormat.entries.forEach { fmt ->
                        val supported = when (fmt) {
                            ExportFormat.MP4_H265 -> caps.supportsH265
                            ExportFormat.TRANSPARENT_VIDEO -> caps.supportsTransparentVideo
                            else -> true
                        }
                        StudioCard(onClick = {
                            if (supported) {
                                viewModel.updateExportConfig { it.copy(format = fmt) }
                            }
                        }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(fmt.displayName, fontWeight = FontWeight.SemiBold)
                                    if (!supported) {
                                        Text(
                                            if (fmt == ExportFormat.TRANSPARENT_VIDEO) caps.transparentVideoNote else "Not supported by device hardware encoder",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TypeMotionColors.AccentDanger
                                        )
                                    }
                                }
                                if (config.format == fmt) {
                                    Text("SELECTED", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("Resolution", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportResolution.entries.forEach { res ->
                        val enabled = res != ExportResolution.RES_4K || caps.supports4K
                        FilterChip(
                            selected = config.resolution == res,
                            enabled = enabled,
                            onClick = { viewModel.updateExportConfig { it.copy(resolution = res) } },
                            label = { Text(res.label) }
                        )
                    }
                }
            }

            item {
                Text("Frame Rate (FPS)", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(24, 25, 30, 50, 60).forEach { fps ->
                        val enabled = fps < 60 || caps.supports60Fps
                        FilterChip(
                            selected = config.fps == fps,
                            enabled = enabled,
                            onClick = { viewModel.updateExportConfig { it.copy(fps = fps) } },
                            label = { Text("$fps") }
                        )
                    }
                }
            }

            item {
                StudioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Include Audio Track", fontWeight = FontWeight.Medium)
                        Switch(
                            checked = config.includeAudio,
                            onCheckedChange = { inc -> viewModel.updateExportConfig { it.copy(includeAudio = inc) } }
                        )
                    }
                    if (config.format == ExportFormat.PNG_STILL || config.format == ExportFormat.PNG_SEQUENCE || config.format == ExportFormat.GIF) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Preserve Transparent Background", fontWeight = FontWeight.Medium)
                            Switch(
                                checked = config.transparentBackground,
                                onCheckedChange = { trans -> viewModel.updateExportConfig { it.copy(transparentBackground = trans) } }
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    "Available Storage: ${formatBytes(caps.availableStorageBytes)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TypeMotionColors.SubtleText
                )
                Spacer(Modifier.height(8.dp))
                PrimaryBlackButton(
                    text = "Start Real Render",
                    onClick = onStartRender,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun RenderingProgressScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onExportComplete: () -> Unit
) {
    val progress by viewModel.exportProgress.collectAsStateWithLifecycle()
    val isExporting by viewModel.isExporting.collectAsStateWithLifecycle()
    val error by viewModel.exportError.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.startExport { ok ->
            if (ok) onExportComplete()
        }
    }

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = { StudioTopBar(title = "Rendering Export", onBack = if (!isExporting) onBack else null) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(progress.stage, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(16.dp))
            LinearProgressIndicator(
                progress = { progress.fraction },
                modifier = Modifier.fillMaxWidth(),
                color = TypeMotionColors.Black,
                trackColor = TypeMotionColors.CardBorder
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "${(progress.fraction * 100).toInt()}% (${progress.currentFrame} / ${progress.totalFrames} frames)",
                style = MaterialTheme.typography.bodyMedium,
                color = TypeMotionColors.SubtleText
            )
            if (!error.isNullOrBlank()) {
                Spacer(Modifier.height(16.dp))
                Text(error!!, color = TypeMotionColors.AccentDanger, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                SecondaryOutlineButton(text = "Back to Settings", onClick = onBack, modifier = Modifier.fillMaxWidth())
            } else if (isExporting) {
                Spacer(Modifier.height(24.dp))
                SecondaryOutlineButton(
                    text = "Cancel Export",
                    onClick = {
                        viewModel.cancelExport()
                        onBack()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun ExportCompleteScreen(
    viewModel: MainViewModel,
    onBackToEditor: () -> Unit,
    onBackHome: () -> Unit
) {
    val record by viewModel.lastExportRecord.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = { StudioTopBar(title = "Export Complete", onBack = onBackToEditor) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = TypeMotionColors.AccentSuccess
            )
            Text("Render Verified & Saved", style = MaterialTheme.typography.headlineMedium)
            record?.let { rec ->
                StudioCard {
                    Text("Format: ${rec.format.displayName}", fontWeight = FontWeight.SemiBold)
                    Text("Dimensions: ${rec.width} x ${rec.height} @ ${rec.fps} FPS")
                    Text("File Size: ${formatBytes(rec.fileSizeBytes)}")
                    Text("Alpha Channel: ${if (rec.hasAlpha) "Preserved" else "Opaque"}")
                    Text("Path: ${rec.filePath}", style = MaterialTheme.typography.labelMedium, color = TypeMotionColors.SubtleText)
                }
                PrimaryBlackButton(
                    text = "Share Exported File",
                    onClick = {
                        val intent = viewModel.createShareIntent(rec.filePath)
                        if (intent != null) {
                            context.startActivity(android.content.Intent.createChooser(intent, "Share Export"))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            SecondaryOutlineButton(text = "Return to Editor", onClick = onBackToEditor, modifier = Modifier.fillMaxWidth())
            SecondaryOutlineButton(text = "Home Dashboard", onClick = onBackHome, modifier = Modifier.fillMaxWidth())
        }
    }
}
