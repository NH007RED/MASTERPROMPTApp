package com.nh.typemotion.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.typemotion.engine.Timebase
import com.nh.typemotion.model.AnimationConfig
import com.nh.typemotion.model.AnimationPresetType
import com.nh.typemotion.model.EasingType
import com.nh.typemotion.model.InterpolationType
import com.nh.typemotion.model.KeyframeProperty
import com.nh.typemotion.model.TextAlignMode
import com.nh.typemotion.model.TextLayerProps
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
fun TypographyEditorScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenTextProps: () -> Unit,
    onOpenAnimations: () -> Unit,
    onOpenKeyframes: () -> Unit,
    onOpenTimeline: () -> Unit,
    onOpenFonts: () -> Unit,
    onOpenBackground: () -> Unit,
    onOpenThreeD: () -> Unit,
    onOpenEffects: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenPreview: () -> Unit,
    onOpenExport: () -> Unit,
    onOpenProjectSettings: () -> Unit
) {
    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val playheadUs by viewModel.playheadUs.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
    val autoSave by viewModel.autoSaveStatus.collectAsStateWithLifecycle()
    val selectedId by viewModel.selectedLayerId.collectAsStateWithLifecycle()

    val proj = project
    val activeLayer = proj?.layers?.firstOrNull { it.id == selectedId } ?: proj?.layers?.firstOrNull()

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = {
            StudioTopBar(
                title = proj?.name ?: "Editor",
                subtitle = autoSave,
                onBack = onBack,
                actions = {
                    IconButton(onClick = { viewModel.undo() }, enabled = canUndo) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo")
                    }
                    IconButton(onClick = { viewModel.redo() }, enabled = canRedo) {
                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo")
                    }
                    IconButton(onClick = { viewModel.saveNow() }) {
                        Icon(Icons.Rounded.Save, contentDescription = "Save")
                    }
                    IconButton(onClick = onOpenProjectSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Project Settings")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (proj == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("No active project selected.")
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ProjectPreviewViewport(
                    project = proj,
                    playheadUs = playheadUs,
                    compositor = viewModel.compositor
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = { viewModel.togglePlayback() }) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play/Pause"
                        )
                    }
                    Slider(
                        value = playheadUs.toFloat(),
                        onValueChange = { viewModel.seekTo(it.toLong()) },
                        valueRange = 0f..proj.durationUs.toFloat().coerceAtLeast(1f),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        Timebase.formatTimecode(playheadUs),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            item {
                Text("Layers (${proj.layers.size})", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(proj.layers.sortedBy { it.zIndex }, key = { it.id }) { layer ->
                        FilterChip(
                            selected = activeLayer?.id == layer.id,
                            onClick = { viewModel.selectLayer(layer.id) },
                            label = { Text(layer.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = { viewModel.addTextLayer(is3D = false) },
                            label = { Text("+ Text") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = { viewModel.addTextLayer(is3D = true) },
                            label = { Text("+ 3D Text") }
                        )
                    }
                }
            }

            if (activeLayer?.textProps != null) {
                item {
                    OutlinedTextField(
                        value = activeLayer.textProps.text,
                        onValueChange = { newText ->
                            viewModel.mutateSelectedLayer("Edit Text") { l ->
                                l.copy(textProps = l.textProps?.copy(text = newText))
                            }
                        },
                        label = { Text("Edit Text Content") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                Text("Studio Tools", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                val tools = listOf(
                    "Text Props" to onOpenTextProps,
                    "Animations" to onOpenAnimations,
                    "Keyframes" to onOpenKeyframes,
                    "Timeline" to onOpenTimeline,
                    "Fonts" to onOpenFonts,
                    "Background" to onOpenBackground,
                    "3D Text" to onOpenThreeD,
                    "Effects" to onOpenEffects,
                    "Audio & Sync" to onOpenAudio,
                    "Full Preview" to onOpenPreview
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    tools.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { (label, action) ->
                                SecondaryOutlineButton(
                                    text = label,
                                    onClick = action,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            item {
                PrimaryBlackButton(
                    text = "Export Video / GIF / PNG",
                    onClick = onOpenExport,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun TextLayerPropertiesScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenFonts: () -> Unit
) {
    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val playheadUs by viewModel.playheadUs.collectAsStateWithLifecycle()
    val layer = viewModel.selectedLayer()
    val tp = layer?.textProps

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = { StudioTopBar(title = "Text Layer Properties", onBack = onBack) }
    ) { innerPadding ->
        if (tp == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("Select a Text or 3D Text layer first.")
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ProjectPreviewViewport(project, playheadUs, viewModel.compositor, previewShortSidePx = 360)
            }
            item {
                StudioCard(onClick = onOpenFonts) {
                    Text("Font Family: ${tp.fontFamilyName}", fontWeight = FontWeight.SemiBold)
                    Text("Tap to browse or import TTF/OTF font", style = MaterialTheme.typography.bodyMedium, color = TypeMotionColors.SubtleText)
                }
            }
            item {
                LabeledSlider(
                    label = "Font Size",
                    value = tp.fontSizeSp,
                    valueRange = 14f..180f,
                    valueLabel = "${tp.fontSizeSp.toInt()} sp",
                    onValueChange = { v ->
                        viewModel.mutateSelectedLayer("Font Size") { l -> l.copy(textProps = l.textProps?.copy(fontSizeSp = v)) }
                    }
                )
                LabeledSlider(
                    label = "Letter Spacing",
                    value = tp.letterSpacingEm,
                    valueRange = -0.1f..0.6f,
                    valueLabel = "%.2f em".format(tp.letterSpacingEm),
                    onValueChange = { v ->
                        viewModel.mutateSelectedLayer("Letter Spacing") { l -> l.copy(textProps = l.textProps?.copy(letterSpacingEm = v)) }
                    }
                )
                LabeledSlider(
                    label = "Line Spacing",
                    value = tp.lineSpacingMultiplier,
                    valueRange = 0.8f..2.2f,
                    valueLabel = "%.2fx".format(tp.lineSpacingMultiplier),
                    onValueChange = { v ->
                        viewModel.mutateSelectedLayer("Line Spacing") { l -> l.copy(textProps = l.textProps?.copy(lineSpacingMultiplier = v)) }
                    }
                )
                LabeledSlider(
                    label = "Stroke Width",
                    value = tp.strokeWidthPx,
                    valueRange = 0f..20f,
                    valueLabel = "${tp.strokeWidthPx.toInt()} px",
                    onValueChange = { v ->
                        viewModel.mutateSelectedLayer("Stroke Width") { l -> l.copy(textProps = l.textProps?.copy(strokeWidthPx = v)) }
                    }
                )
                LabeledSlider(
                    label = "Shadow Radius",
                    value = tp.shadowRadius,
                    valueRange = 0f..30f,
                    valueLabel = "${tp.shadowRadius.toInt()} px",
                    onValueChange = { v ->
                        viewModel.mutateSelectedLayer("Shadow") { l -> l.copy(textProps = l.textProps?.copy(shadowRadius = v)) }
                    }
                )
                LabeledSlider(
                    label = "Glow Radius",
                    value = tp.glowRadius,
                    valueRange = 0f..36f,
                    valueLabel = "${tp.glowRadius.toInt()} px",
                    onValueChange = { v ->
                        viewModel.mutateSelectedLayer("Glow") { l -> l.copy(textProps = l.textProps?.copy(glowRadius = v)) }
                    }
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = tp.isBold,
                        onClick = { viewModel.mutateSelectedLayer("Bold") { l -> l.copy(textProps = l.textProps?.copy(isBold = !tp.isBold)) } },
                        label = { Text("Bold") }
                    )
                    FilterChip(
                        selected = tp.isItalic,
                        onClick = { viewModel.mutateSelectedLayer("Italic") { l -> l.copy(textProps = l.textProps?.copy(isItalic = !tp.isItalic)) } },
                        label = { Text("Italic") }
                    )
                    FilterChip(
                        selected = tp.isUnderline,
                        onClick = { viewModel.mutateSelectedLayer("Underline") { l -> l.copy(textProps = l.textProps?.copy(isUnderline = !tp.isUnderline)) } },
                        label = { Text("Underline") }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextAlignMode.entries.forEach { mode ->
                        FilterChip(
                            selected = tp.alignment == mode,
                            onClick = { viewModel.mutateSelectedLayer("Align") { l -> l.copy(textProps = l.textProps?.copy(alignment = mode)) } },
                            label = { Text(mode.name) }
                        )
                    }
                }
            }
            item {
                ColorSwatchPicker("Fill Color", tp.fillColor) { c ->
                    viewModel.mutateSelectedLayer("Fill Color") { l -> l.copy(textProps = l.textProps?.copy(fillColor = c)) }
                }
                Spacer(Modifier.height(10.dp))
                ColorSwatchPicker("Stroke / Outline Color", tp.strokeColor) { c ->
                    viewModel.mutateSelectedLayer("Stroke Color") { l -> l.copy(textProps = l.textProps?.copy(strokeColor = c)) }
                }
            }
            item {
                LabeledSlider(
                    label = "Position X",
                    value = layer.posX,
                    valueRange = 0f..1f,
                    valueLabel = "${(layer.posX * 100).toInt()}%",
                    onValueChange = { v -> viewModel.mutateSelectedLayer("Pos X") { it.copy(posX = v) } }
                )
                LabeledSlider(
                    label = "Position Y",
                    value = layer.posY,
                    valueRange = 0f..1f,
                    valueLabel = "${(layer.posY * 100).toInt()}%",
                    onValueChange = { v -> viewModel.mutateSelectedLayer("Pos Y") { it.copy(posY = v) } }
                )
                LabeledSlider(
                    label = "Rotation",
                    value = layer.rotationDeg,
                    valueRange = -180f..180f,
                    valueLabel = "${layer.rotationDeg.toInt()}°",
                    onValueChange = { v -> viewModel.mutateSelectedLayer("Rotation") { it.copy(rotationDeg = v) } }
                )
                LabeledSlider(
                    label = "Opacity",
                    value = layer.opacity,
                    valueRange = 0f..1f,
                    valueLabel = "${(layer.opacity * 100).toInt()}%",
                    onValueChange = { v -> viewModel.mutateSelectedLayer("Opacity") { it.copy(opacity = v) } }
                )
            }
        }
    }
}

@Composable
fun AnimationPresetGalleryScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val playheadUs by viewModel.playheadUs.collectAsStateWithLifecycle()
    val layer = viewModel.selectedLayer()
    var isInMode by remember { mutableStateOf(true) }
    var selectedEasing by remember { mutableStateOf(EasingType.EASE_OUT) }
    var durationSec by remember { mutableStateOf(1.2f) }

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = { StudioTopBar(title = "Animation Presets", subtitle = layer?.name, onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ProjectPreviewViewport(project, playheadUs, viewModel.compositor, previewShortSidePx = 360)
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = isInMode, onClick = { isInMode = true }, label = { Text("In Animation") })
                    FilterChip(selected = !isInMode, onClick = { isInMode = false }, label = { Text("Out Animation") })
                }
                Spacer(Modifier.height(8.dp))
                LabeledSlider(
                    label = "Animation Duration",
                    value = durationSec,
                    valueRange = 0.2f..4.0f,
                    valueLabel = "%.1fs".format(durationSec),
                    onValueChange = { durationSec = it }
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EasingType.entries) { easing ->
                        FilterChip(
                            selected = selectedEasing == easing,
                            onClick = { selectedEasing = easing },
                            label = { Text(easing.displayName) }
                        )
                    }
                }
            }
            items(AnimationPresetType.entries) { preset ->
                val activePreset = layer?.animations?.any { it.preset == preset && it.isInAnimation == isInMode } == true
                StudioCard(onClick = {
                    val newAnim = AnimationConfig(
                        preset = preset,
                        isInAnimation = isInMode,
                        startTimeUs = 0L,
                        durationUs = (durationSec * 1_000_000f).toLong(),
                        easing = selectedEasing
                    )
                    viewModel.mutateSelectedLayer("Apply ${preset.displayName}") { l ->
                        val kept = l.animations.filterNot { it.isInAnimation == isInMode }
                        l.copy(animations = if (preset == AnimationPresetType.NONE) kept else kept + newAnim)
                    }
                }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(preset.displayName, fontWeight = FontWeight.SemiBold)
                            if (preset.isTextSequence) {
                                Text("Per-character / word sequence", style = MaterialTheme.typography.labelMedium, color = TypeMotionColors.SubtleText)
                            }
                        }
                        if (activePreset) {
                            Text("ACTIVE", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KeyframeEditorScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val playheadUs by viewModel.playheadUs.collectAsStateWithLifecycle()
    val layer = viewModel.selectedLayer()
    var selectedProp by remember { mutableStateOf(KeyframeProperty.OPACITY) }
    var selectedInterp by remember { mutableStateOf(InterpolationType.EASE_IN_OUT) }
    var propValue by remember { mutableStateOf(selectedProp.defaultValue) }

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = {
            StudioTopBar(
                title = "Keyframe Editor",
                subtitle = "Playhead ${Timebase.formatTimecode(playheadUs)}",
                onBack = onBack,
                actions = {
                    IconButton(onClick = { viewModel.copyLayerKeyframes() }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy Keyframes")
                    }
                    IconButton(onClick = { viewModel.pasteKeyframesAtPlayhead() }) {
                        Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste Keyframes")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val proj = project
                ProjectPreviewViewport(proj, playheadUs, viewModel.compositor, previewShortSidePx = 320)
                if (proj != null) {
                    Slider(
                        value = playheadUs.toFloat(),
                        onValueChange = { viewModel.seekTo(it.toLong()) },
                        valueRange = 0f..(proj.durationUs.toFloat().coerceAtLeast(1f))
                    )
                }
            }
            item {
                Text("Animated Property", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(KeyframeProperty.entries) { prop ->
                        FilterChip(
                            selected = selectedProp == prop,
                            onClick = {
                                selectedProp = prop
                                propValue = prop.defaultValue
                            },
                            label = { Text(prop.displayName) }
                        )
                    }
                }
            }
            item {
                val range = when (selectedProp) {
                    KeyframeProperty.OPACITY, KeyframeProperty.POSITION_X, KeyframeProperty.POSITION_Y, KeyframeProperty.VISIBILITY -> 0f..1f
                    KeyframeProperty.SCALE_X, KeyframeProperty.SCALE_Y -> 0.1f..3f
                    KeyframeProperty.ROTATION, KeyframeProperty.ROTATION_3D_X, KeyframeProperty.ROTATION_3D_Y, KeyframeProperty.ROTATION_3D_Z -> -180f..180f
                    KeyframeProperty.FONT_SIZE -> 12f..160f
                    else -> 0f..30f
                }
                LabeledSlider(
                    label = "Value at ${Timebase.formatTimecode(playheadUs)}",
                    value = propValue,
                    valueRange = range,
                    valueLabel = "%.2f".format(propValue),
                    onValueChange = { propValue = it }
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(InterpolationType.entries) { interp ->
                        FilterChip(
                            selected = selectedInterp == interp,
                            onClick = { selectedInterp = interp },
                            label = { Text(interp.displayName) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                PrimaryBlackButton(
                    text = "Set Keyframe at Playhead",
                    onClick = {
                        viewModel.addOrUpdateKeyframeAtPlayhead(selectedProp, propValue, selectedInterp)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            val kfs = layer?.keyframes.orEmpty().sortedBy { it.timeUs }
            item {
                Text("Layer Keyframes (${kfs.size})", style = MaterialTheme.typography.titleMedium)
            }
            items(kfs, key = { it.id }) { kf ->
                StudioCard(onClick = { viewModel.seekTo(kf.timeUs) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("${kf.property.displayName} = %.2f".format(kf.value), fontWeight = FontWeight.SemiBold)
                            Text("${Timebase.formatTimecode(kf.timeUs)} • ${kf.interpolation.displayName}", style = MaterialTheme.typography.bodyMedium, color = TypeMotionColors.SubtleText)
                        }
                        IconButton(onClick = { viewModel.deleteKeyframe(kf.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete Keyframe")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MultiLayerTimelineEditorScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val playheadUs by viewModel.playheadUs.collectAsStateWithLifecycle()
    val selectedId by viewModel.selectedLayerId.collectAsStateWithLifecycle()
    val proj = project

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = {
            StudioTopBar(
                title = "Multi-Layer Timeline",
                subtitle = Timebase.formatTimecode(playheadUs),
                onBack = onBack,
                actions = {
                    IconButton(onClick = { viewModel.addTextLayer(false) }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add Text")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (proj == null) return@Scaffold
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                ProjectPreviewViewport(proj, playheadUs, viewModel.compositor, previewShortSidePx = 300)
                Slider(
                    value = playheadUs.toFloat(),
                    onValueChange = { viewModel.seekTo(it.toLong()) },
                    valueRange = 0f..proj.durationUs.toFloat().coerceAtLeast(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryOutlineButton("Add Shape", { viewModel.addShapeLayer() }, Modifier.weight(1f))
                    SecondaryOutlineButton("Add 3D Text", { viewModel.addTextLayer(true) }, Modifier.weight(1f))
                }
            }
            items(proj.layers.sortedBy { it.zIndex }, key = { it.id }) { layer ->
                val isSel = layer.id == selectedId
                StudioCard(
                    modifier = Modifier.border(
                        width = if (isSel) 2.dp else 1.dp,
                        color = if (isSel) TypeMotionColors.Black else TypeMotionColors.CardBorder,
                        shape = RoundedCornerShape(16.dp)
                    ),
                    onClick = { viewModel.selectLayer(layer.id) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${layer.name} (${layer.type.name})", fontWeight = FontWeight.SemiBold)
                            Text(
                                "${Timebase.formatTimecode(layer.startTimeUs)} – ${Timebase.formatTimecode(layer.endTimeUs)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TypeMotionColors.SubtleText
                            )
                        }
                        IconButton(onClick = {
                            viewModel.mutateProject("Toggle Visible") { p ->
                                p.copy(layers = p.layers.map { if (it.id == layer.id) it.copy(isVisible = !it.isVisible) else it })
                            }
                        }) {
                            Icon(
                                if (layer.isVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = "Visibility"
                            )
                        }
                        IconButton(onClick = {
                            viewModel.mutateProject("Toggle Lock") { p ->
                                p.copy(layers = p.layers.map { if (it.id == layer.id) it.copy(isLocked = !it.isLocked) else it })
                            }
                        }) {
                            Icon(
                                if (layer.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                contentDescription = "Lock"
                            )
                        }
                    }
                    // Visual track bar proportional to project duration
                    val startFrac = (layer.startTimeUs.toFloat() / proj.durationUs.toFloat()).coerceIn(0f, 1f)
                    val endFrac = (layer.endTimeUs.toFloat() / proj.durationUs.toFloat()).coerceIn(startFrac, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(TypeMotionColors.CardBorder)
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            if (startFrac > 0f) Spacer(Modifier.weight(startFrac.coerceAtLeast(0.001f)))
                            Box(
                                modifier = Modifier
                                    .weight((endFrac - startFrac).coerceAtLeast(0.05f))
                                    .height(14.dp)
                                    .background(TypeMotionColors.Black)
                            )
                            if (1f - endFrac > 0f) Spacer(Modifier.weight((1f - endFrac).coerceAtLeast(0.001f)))
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { viewModel.moveLayerOrder(layer.id, -1) }) {
                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Up")
                        }
                        IconButton(onClick = { viewModel.moveLayerOrder(layer.id, 1) }) {
                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Down")
                        }
                        IconButton(onClick = { viewModel.splitLayerAtPlayhead(layer.id) }) {
                            Icon(Icons.Rounded.ContentCut, contentDescription = "Split")
                        }
                        IconButton(onClick = { viewModel.duplicateLayer(layer.id) }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate")
                        }
                        IconButton(onClick = { viewModel.deleteLayer(layer.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete")
                        }
                    }
                }
            }
        }
    }
}
