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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.typemotion.engine.Timebase
import com.nh.typemotion.model.AspectRatio
import com.nh.typemotion.model.TemplateCategory
import com.nh.typemotion.ui.components.PrimaryBlackButton
import com.nh.typemotion.ui.components.SecondaryOutlineButton
import com.nh.typemotion.ui.components.StudioCard
import com.nh.typemotion.ui.components.StudioTopBar
import com.nh.typemotion.ui.theme.TypeMotionColors
import com.nh.typemotion.viewmodel.MainViewModel
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    viewModel: MainViewModel,
    onNavigateHome: () -> Unit,
    onNavigateOnboarding: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    LaunchedEffect(settings.onboardingCompleted) {
        delay(650L)
        if (settings.onboardingCompleted) onNavigateHome() else onNavigateOnboarding()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TypeMotionColors.White),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(TypeMotionColors.Black),
                contentAlignment = Alignment.Center
            ) {
                Text("T", color = TypeMotionColors.White, fontSize = 36.sp, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.height(16.dp))
            Text("TypeMotion", style = MaterialTheme.typography.headlineLarge, color = TypeMotionColors.Black)
            Spacer(Modifier.height(4.dp))
            Text("Animated Typography Studio", style = MaterialTheme.typography.bodyMedium, color = TypeMotionColors.SubtleText)
        }
    }
}

@Composable
fun OnboardingScreen(
    viewModel: MainViewModel,
    onFinish: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    val titles = listOf(
        "Professional Motion Typography",
        "Keyframes, 3D Text & Audio Sync",
        "100% Offline Studio & Real Export"
    )
    val descriptions = listOf(
        "Design kinetic titles, social reels, and cinematic sequences with 120+ editable templates.",
        "Control every property with frame-accurate keyframes, extruded 3D geometry, and beat markers.",
        "Export real MP4 (H.264/H.265), animated GIFs, and transparent PNG sequences directly on-device."
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TypeMotionColors.White)
            .statusBarsPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(Modifier.height(24.dp))
        Column {
            Text(
                text = "0${step + 1} / 03",
                style = MaterialTheme.typography.labelMedium,
                color = TypeMotionColors.SubtleText
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = titles[step],
                style = MaterialTheme.typography.headlineLarge,
                color = TypeMotionColors.Black
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = descriptions[step],
                style = MaterialTheme.typography.bodyLarge,
                color = TypeMotionColors.MutedText
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PrimaryBlackButton(
                text = if (step < 2) "Continue" else "Start Creating",
                onClick = {
                    if (step < 2) step++ else {
                        viewModel.completeOnboarding()
                        onFinish()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (step < 2) {
                SecondaryOutlineButton(
                    text = "Skip",
                    onClick = {
                        viewModel.completeOnboarding()
                        onFinish()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun HomeDashboardScreen(
    viewModel: MainViewModel,
    onCreateProject: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenCategory: (TemplateCategory) -> Unit,
    onOpenEditor: () -> Unit,
    onOpenRecovery: () -> Unit,
    onOpenStorage: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val recoveries by viewModel.recoveries.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = {
            StudioTopBar(
                title = "TypeMotion",
                subtitle = "Offline Typography Studio",
                actions = {
                    IconButton(onClick = onOpenStorage) {
                        Icon(Icons.Rounded.Storage, contentDescription = "Storage")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (recoveries.isNotEmpty()) {
                item {
                    StudioCard(onClick = onOpenRecovery) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Restore, contentDescription = null)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Recovery Available (${recoveries.size})", fontWeight = FontWeight.SemiBold)
                                Text("Restore unsaved session or interrupted export", style = MaterialTheme.typography.bodyMedium, color = TypeMotionColors.SubtleText)
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PrimaryBlackButton(
                        text = "+ New Project",
                        onClick = onCreateProject,
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryOutlineButton(
                        text = "Templates (120)",
                        onClick = onOpenTemplates,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Categories", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "View All",
                        style = MaterialTheme.typography.labelMedium,
                        color = TypeMotionColors.SubtleText,
                        modifier = Modifier.clickable { onOpenTemplates() }
                    )
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TemplateCategory.entries) { cat ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(TypeMotionColors.SecondarySurface)
                                .border(1.dp, TypeMotionColors.CardBorder, RoundedCornerShape(12.dp))
                                .clickable { onOpenCategory(cat) }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(cat.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent Projects", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Library (${projects.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = TypeMotionColors.SubtleText,
                        modifier = Modifier.clickable { onOpenProjects() }
                    )
                }
            }

            if (projects.isEmpty()) {
                item {
                    StudioCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(36.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("No projects yet", fontWeight = FontWeight.SemiBold)
                            Text("Create a new project or pick from 120+ editable templates.", style = MaterialTheme.typography.bodyMedium, color = TypeMotionColors.SubtleText)
                        }
                    }
                }
            } else {
                items(projects.take(6), key = { it.id }) { proj ->
                    StudioCard(onClick = {
                        viewModel.openProject(proj)
                        onOpenEditor()
                    }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(proj.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${proj.aspectRatio.label} • ${proj.fps} FPS • ${Timebase.formatTimecode(proj.durationUs)} • ${proj.layers.size} layers",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TypeMotionColors.SubtleText
                                )
                            }
                            IconButton(onClick = { viewModel.duplicateProject(proj.id) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProjectLibraryScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onCreateProject: () -> Unit,
    onOpenEditor: () -> Unit
) {
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    var query by remember { mutableStateOf("") }
    val filtered = projects.filter { it.name.contains(query, ignoreCase = true) }

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = {
            StudioTopBar(
                title = "Project Library",
                subtitle = "${projects.size} local projects",
                onBack = onBack,
                actions = {
                    IconButton(onClick = onCreateProject) {
                        Icon(Icons.Rounded.Add, contentDescription = "New Project")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search projects") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.id }) { proj ->
                    StudioCard(onClick = {
                        viewModel.openProject(proj)
                        onOpenEditor()
                    }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(proj.name, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${proj.aspectRatio.label} • ${proj.fps}fps • ${Timebase.formatTimecode(proj.durationUs)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TypeMotionColors.SubtleText
                                )
                            }
                            IconButton(onClick = { viewModel.duplicateProject(proj.id) }) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate")
                            }
                            IconButton(onClick = { viewModel.deleteProject(proj.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreateNewProjectScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onCreated: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var name by remember { mutableStateOf("Motion Title") }
    var initialText by remember { mutableStateOf("TYPEMOTION") }
    var aspectRatio by remember { mutableStateOf(AspectRatio.RATIO_16_9) }
    var fps by remember { mutableIntStateOf(settings.defaultFps) }
    var durationSec by remember { mutableIntStateOf(5) }

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = { StudioTopBar(title = "Create New Project", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Project Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
            item {
                OutlinedTextField(
                    value = initialText,
                    onValueChange = { initialText = it },
                    label = { Text("Initial Headline Text") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Text("Aspect Ratio", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AspectRatio.entries.forEach { ratio ->
                        FilterChip(
                            selected = aspectRatio == ratio,
                            onClick = { aspectRatio = ratio },
                            label = { Text(ratio.label) }
                        )
                    }
                }
            }
            item {
                Text("Frame Rate (FPS)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(24, 25, 30, 50, 60).forEach { f ->
                        FilterChip(
                            selected = fps == f,
                            onClick = { fps = f },
                            label = { Text("$f") }
                        )
                    }
                }
            }
            item {
                Text("Duration (Seconds)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 5, 8, 10, 15).forEach { sec ->
                        FilterChip(
                            selected = durationSec == sec,
                            onClick = { durationSec = sec },
                            label = { Text("${sec}s") }
                        )
                    }
                }
            }
            item {
                PrimaryBlackButton(
                    text = "Create & Open Editor",
                    onClick = {
                        viewModel.createNewProject(name, aspectRatio, fps, durationSec, initialText)
                        onCreated()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
