package com.nh.typemotion.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.typemotion.engine.Timebase
import com.nh.typemotion.model.LayerType
import com.nh.typemotion.ui.components.LabeledSlider
import com.nh.typemotion.ui.components.PrimaryBlackButton
import com.nh.typemotion.ui.components.SecondaryOutlineButton
import com.nh.typemotion.ui.components.StudioCard
import com.nh.typemotion.ui.components.StudioTopBar
import com.nh.typemotion.ui.theme.TypeMotionColors
import com.nh.typemotion.viewmodel.MainViewModel

@Composable
fun AudioImportEditorScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenWaveform: () -> Unit,
    onOpenMusicSync: () -> Unit
) {
    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val audioLayers = project?.layers?.filter { it.type == LayerType.AUDIO }.orEmpty()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importAudioTrack(uri)
    }

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = { StudioTopBar(title = "Audio & Music Editor", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PrimaryBlackButton(
                    text = "Import Local Audio (MP3 / AAC / WAV)",
                    onClick = { launcher.launch(arrayOf("audio/*")) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryOutlineButton("Waveform", onOpenWaveform, Modifier.weight(1f))
                    SecondaryOutlineButton("Beat Sync", onOpenMusicSync, Modifier.weight(1f))
                }
            }
            if (audioLayers.isEmpty()) {
                item {
                    StudioCard {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null)
                        Spacer(Modifier.height(6.dp))
                        Text("No audio tracks imported", fontWeight = FontWeight.SemiBold)
                        Text("Import a local audio file to generate its waveform and synchronize typography keyframes.", style = MaterialTheme.typography.bodyMedium, color = TypeMotionColors.SubtleText)
                    }
                }
            } else {
                items(audioLayers, key = { it.id }) { layer ->
                    val ap = layer.audioProps ?: return@items
                    StudioCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ap.title, fontWeight = FontWeight.SemiBold)
                                Text("Duration: ${Timebase.formatTimecode(ap.trimEndUs - ap.trimStartUs)}", style = MaterialTheme.typography.bodyMedium, color = TypeMotionColors.SubtleText)
                            }
                            Switch(
                                checked = !layer.isMuted,
                                onCheckedChange = { unmuted ->
                                    viewModel.mutateProject("Mute Audio") { p ->
                                        p.copy(layers = p.layers.map { if (it.id == layer.id) it.copy(isMuted = !unmuted) else it })
                                    }
                                }
                            )
                            IconButton(onClick = { viewModel.deleteLayer(layer.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete Audio")
                            }
                        }
                        LabeledSlider("Volume", ap.volume, 0f..1.5f, "${(ap.volume * 100).toInt()}%") { v ->
                            viewModel.mutateProject("Audio Volume") { p ->
                                p.copy(layers = p.layers.map {
                                    if (it.id == layer.id) it.copy(audioProps = ap.copy(volume = v)) else it
                                })
                            }
                        }
                        LabeledSlider("Fade In", ap.fadeInUs / 1_000_000f, 0f..3f, "%.1fs".format(ap.fadeInUs / 1_000_000f)) { sec ->
                            viewModel.mutateProject("Audio Fade In") { p ->
                                p.copy(layers = p.layers.map {
                                    if (it.id == layer.id) it.copy(audioProps = ap.copy(fadeInUs = (sec * 1_000_000f).toLong())) else it
                                })
                            }
                        }
                        LabeledSlider("Fade Out", ap.fadeOutUs / 1_000_000f, 0f..3f, "%.1fs".format(ap.fadeOutUs / 1_000_000f)) { sec ->
                            viewModel.mutateProject("Audio Fade Out") { p ->
                                p.copy(layers = p.layers.map {
                                    if (it.id == layer.id) it.copy(audioProps = ap.copy(fadeOutUs = (sec * 1_000_000f).toLong())) else it
                                })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AudioWaveformScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val playheadUs by viewModel.playheadUs.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val audioLayer = project?.layers?.firstOrNull { it.type == LayerType.AUDIO && it.audioProps != null }
    val peaks = audioLayer?.audioProps?.waveformPeaks.orEmpty()

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = { StudioTopBar(title = "Audio Waveform", subtitle = audioLayer?.name ?: "No Track", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(TypeMotionColors.Black)
                    .padding(16.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val bars = if (peaks.isEmpty()) List(48) { 0.15f } else peaks
                    val step = size.width / bars.size.coerceAtLeast(1)
                    val midY = size.height / 2f
                    bars.forEachIndexed { idx, amp ->
                        val x = idx * step + step * 0.5f
                        val h = (amp.coerceIn(0.05f, 1f) * size.height * 0.85f) / 2f
                        drawLine(
                            color = Color.White,
                            start = Offset(x, midY - h),
                            end = Offset(x, midY + h),
                            strokeWidth = (step * 0.55f).coerceAtLeast(2f)
                        )
                    }
                    val dur = (project?.durationUs ?: 1L).coerceAtLeast(1L)
                    val playX = (playheadUs.toFloat() / dur.toFloat()).coerceIn(0f, 1f) * size.width
                    drawLine(
                        color = Color.Red,
                        start = Offset(playX, 0f),
                        end = Offset(playX, size.height),
                        strokeWidth = 3f
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { viewModel.togglePlayback() }) {
                    Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play/Pause")
                }
                val maxDur = (project?.durationUs ?: 5_000_000L).toFloat().coerceAtLeast(1f)
                Slider(
                    value = playheadUs.toFloat(),
                    onValueChange = { viewModel.seekTo(it.toLong()) },
                    valueRange = 0f..maxDur,
                    modifier = Modifier.weight(1f)
                )
                Text(Timebase.formatTimecode(playheadUs))
            }
        }
    }
}

@Composable
fun MusicSyncEditorScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val playheadUs by viewModel.playheadUs.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val markers = project?.beatMarkers.orEmpty()

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = { StudioTopBar(title = "Music Synchronization", subtitle = "${markers.size} beat markers", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.togglePlayback() }) {
                        Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Play")
                    }
                    val maxDur = (project?.durationUs ?: 5_000_000L).toFloat().coerceAtLeast(1f)
                    Slider(
                        value = playheadUs.toFloat(),
                        onValueChange = { viewModel.seekTo(it.toLong()) },
                        valueRange = 0f..maxDur,
                        modifier = Modifier.weight(1f)
                    )
                    Text(Timebase.formatTimecode(playheadUs))
                }
                PrimaryBlackButton(
                    text = "Tap to Place Beat Marker at ${Timebase.formatTimecode(playheadUs)}",
                    onClick = { viewModel.addBeatMarkerAtPlayhead() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            items(markers, key = { it.id }) { marker ->
                StudioCard(onClick = { viewModel.seekTo(marker.timeUs) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(marker.label, fontWeight = FontWeight.SemiBold)
                            Text("Time: ${Timebase.formatTimecode(marker.timeUs)}", style = MaterialTheme.typography.bodyMedium, color = TypeMotionColors.SubtleText)
                        }
                        IconButton(onClick = { viewModel.removeBeatMarker(marker.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove Marker")
                        }
                    }
                }
            }
        }
    }
}
