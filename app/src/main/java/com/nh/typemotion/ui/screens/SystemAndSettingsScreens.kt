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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.typemotion.model.AspectRatio
import com.nh.typemotion.model.RecoverySnapshot
import com.nh.typemotion.ui.components.PrimaryBlackButton
import com.nh.typemotion.ui.components.SecondaryOutlineButton
import com.nh.typemotion.ui.components.StudioCard
import com.nh.typemotion.ui.components.StudioTopBar
import com.nh.typemotion.ui.components.formatBytes
import com.nh.typemotion.ui.theme.TypeMotionColors
import com.nh.typemotion.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AutoSaveRecoveryScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onRestoredToEditor: () -> Unit
) {
    val recoveries by viewModel.recoveries.collectAsStateWithLifecycle()
    var pendingDiscard by remember { mutableStateOf<RecoverySnapshot?>(null) }

    if (pendingDiscard != null) {
        AlertDialog(
            onDismissRequest = { pendingDiscard = null },
            title = { Text("Discard Recovery Snapshot?") },
            text = { Text("This action cannot be undone. '${pendingDiscard!!.projectName}' recovery state will be permanently deleted.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.discardRecovery(pendingDiscard!!.id)
                    pendingDiscard = null
                }) { Text("Discard") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDiscard = null }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = { StudioTopBar(title = "Auto-Save & Recovery", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (recoveries.isEmpty()) {
                item {
                    StudioCard {
                        Text("No pending recovery snapshots", fontWeight = FontWeight.SemiBold)
                        Text("All projects are cleanly saved.", style = MaterialTheme.typography.bodyMedium, color = TypeMotionColors.SubtleText)
                    }
                }
            } else {
                items(recoveries, key = { it.id }) { snap ->
                    val dateStr = SimpleDateFormat("MMM dd, HH:mm:ss", Locale.getDefault()).format(Date(snap.savedAtMs))
                    StudioCard {
                        Text(snap.projectName, fontWeight = FontWeight.SemiBold)
                        Text("${snap.reason} • $dateStr", style = MaterialTheme.typography.bodyMedium, color = TypeMotionColors.SubtleText)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryBlackButton(
                                text = "Restore",
                                onClick = {
                                    viewModel.restoreRecovery(snap)
                                    onRestoredToEditor()
                                },
                                modifier = Modifier.weight(1f)
                            )
                            SecondaryOutlineButton(
                                text = "Discard",
                                onClick = { pendingDiscard = snap },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProjectSettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val proj = project ?: return
    var name by remember(proj.id) { mutableStateOf(proj.name) }

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = { StudioTopBar(title = "Project Settings", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        viewModel.mutateProject("Rename Project") { p -> p.copy(name = it) }
                    },
                    label = { Text("Project Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
            item {
                Text("Aspect Ratio", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AspectRatio.entries.forEach { ratio ->
                        FilterChip(
                            selected = proj.aspectRatio == ratio,
                            onClick = { viewModel.mutateProject("Aspect Ratio") { p -> p.copy(aspectRatio = ratio) } },
                            label = { Text(ratio.label) }
                        )
                    }
                }
            }
            item {
                Text("Frame Rate (FPS)", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(24, 25, 30, 50, 60).forEach { f ->
                        FilterChip(
                            selected = proj.fps == f,
                            onClick = { viewModel.mutateProject("Project FPS") { p -> p.copy(fps = f) } },
                            label = { Text("$f") }
                        )
                    }
                }
            }
            item {
                Text("Duration", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 5, 8, 10, 15, 30).forEach { sec ->
                        val durUs = sec * 1_000_000L
                        FilterChip(
                            selected = proj.durationUs == durUs,
                            onClick = { viewModel.mutateProject("Project Duration") { p -> p.copy(durationUs = durUs) } },
                            label = { Text("${sec}s") }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StorageManagementScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val stats by viewModel.storageStats.collectAsStateWithLifecycle()
    val exports by viewModel.exports.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.refreshStorageStats() }

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = { StudioTopBar(title = "Storage Management", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                StudioCard {
                    Text("Total App Storage: ${formatBytes(stats.totalBytes)}", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text("Projects: ${formatBytes(stats.projectsBytes)}")
                    Text("Exports: ${formatBytes(stats.exportsBytes)}")
                    Text("Imported Fonts: ${formatBytes(stats.fontsBytes)}")
                    Text("Imported Media: ${formatBytes(stats.mediaBytes)}")
                    Text("Cache: ${formatBytes(stats.cacheBytes)}")
                }
            }
            item {
                SecondaryOutlineButton(
                    text = "Clear Frame & Temp Cache",
                    onClick = { viewModel.clearCache() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Text("Export History (${exports.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(exports, key = { it.id }) { exp ->
                StudioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${exp.projectName} (${exp.format.displayName})", fontWeight = FontWeight.SemiBold)
                            Text("${exp.width}x${exp.height} • ${formatBytes(exp.fileSizeBytes)}", style = MaterialTheme.typography.bodyMedium, color = TypeMotionColors.SubtleText)
                        }
                        IconButton(onClick = { viewModel.deleteExport(exp) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete Export")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppSettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = { StudioTopBar(title = "App Settings", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                StudioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Snap Timeline to Beat Markers", fontWeight = FontWeight.Medium)
                        Switch(
                            checked = settings.snapToMarkers,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(snapToMarkers = v) } }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Show Safe Area Guides", fontWeight = FontWeight.Medium)
                        Switch(
                            checked = settings.showSafeAreaGuides,
                            onCheckedChange = { v -> viewModel.updateSettings { it.copy(showSafeAreaGuides = v) } }
                        )
                    }
                }
            }
            item {
                Text("Default FPS", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(24, 30, 60).forEach { f ->
                        FilterChip(
                            selected = settings.defaultFps == f,
                            onClick = { viewModel.updateSettings { it.copy(defaultFps = f) } },
                            label = { Text("$f FPS") }
                        )
                    }
                }
            }
            item {
                SecondaryOutlineButton(
                    text = "About & Open-Source Licenses",
                    onClick = onOpenAbout,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun AboutAndLicensesScreen(
    onBack: () -> Unit
) {
    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = { StudioTopBar(title = "About & Licenses", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                StudioCard {
                    Text("TypeMotion – Animated Typography Studio", fontWeight = FontWeight.Bold)
                    Text("Version 1.0.0 • 100% Offline Architecture (Zero INTERNET permission)")
                }
            }
            item {
                StudioCard {
                    Text("Open-Source & Platform Dependencies", fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Text("• AndroidX Jetpack Compose, Material 3, Navigation, Room, DataStore, WorkManager — Apache License 2.0")
                    Text("• Kotlin Standard Library & Coroutines — Apache License 2.0")
                    Text("• Android Native MediaCodec / MediaMuxer / MediaExtractor / Skia Canvas — AOSP Apache License 2.0")
                    Text("• Bundled System Fonts (Roboto / Noto Serif / Droid Sans Mono) — Apache 2.0 / SIL OFL 1.1")
                }
            }
        }
    }
}
