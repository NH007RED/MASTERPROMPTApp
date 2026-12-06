package com.nh.typemotion.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.typemotion.engine.ThreeDRenderer
import com.nh.typemotion.model.LayerType
import com.nh.typemotion.model.MaterialType
import com.nh.typemotion.model.ParticleType
import com.nh.typemotion.model.ThreeDTextProps
import com.nh.typemotion.ui.components.ColorSwatchPicker
import com.nh.typemotion.ui.components.LabeledSlider
import com.nh.typemotion.ui.components.ProjectPreviewViewport
import com.nh.typemotion.ui.components.SecondaryOutlineButton
import com.nh.typemotion.ui.components.StudioCard
import com.nh.typemotion.ui.components.StudioTopBar
import com.nh.typemotion.ui.theme.TypeMotionColors
import com.nh.typemotion.viewmodel.MainViewModel

@Composable
fun ThreeDTextEditorScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenMaterialLighting: () -> Unit
) {
    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val playheadUs by viewModel.playheadUs.collectAsStateWithLifecycle()
    val layer = viewModel.selectedLayer()
    val td = layer?.threeDProps ?: ThreeDTextProps(enabled = false)
    val glOk = ThreeDRenderer.isOpenGlEsSupported()

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = { StudioTopBar(title = "3D Text Studio", subtitle = if (glOk) "3D Extruded Mesh Engine" else "Software 3D Mesh Fallback", onBack = onBack) }
    ) { innerPadding ->
        if (layer == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("Select a text layer first.")
            }
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ProjectPreviewViewport(project, playheadUs, viewModel.compositor, previewShortSidePx = 360)
            }
            item {
                StudioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enable 3D Extruded Geometry", fontWeight = FontWeight.SemiBold)
                        Switch(
                            checked = td.enabled,
                            onCheckedChange = { enabled ->
                                viewModel.mutateSelectedLayer("Toggle 3D") { l ->
                                    l.copy(
                                        type = if (enabled) LayerType.THREE_D_TEXT else LayerType.TEXT,
                                        threeDProps = (l.threeDProps ?: ThreeDTextProps()).copy(enabled = enabled)
                                    )
                                }
                            }
                        )
                    }
                }
            }
            item {
                LabeledSlider("Extrusion Depth", td.extrusionDepth, 0.05f..0.8f, "%.2f".format(td.extrusionDepth)) { v ->
                    viewModel.mutateSelectedLayer("3D Depth") { l ->
                        l.copy(threeDProps = (l.threeDProps ?: ThreeDTextProps(enabled = true)).copy(extrusionDepth = v))
                    }
                }
                LabeledSlider("Bevel Size", td.bevelSize, 0f..0.2f, "%.2f".format(td.bevelSize)) { v ->
                    viewModel.mutateSelectedLayer("3D Bevel") { l ->
                        l.copy(threeDProps = (l.threeDProps ?: ThreeDTextProps(enabled = true)).copy(bevelSize = v))
                    }
                }
                LabeledSlider("3D Rotation X", td.rotationXDeg, -75f..75f, "${td.rotationXDeg.toInt()}°") { v ->
                    viewModel.mutateSelectedLayer("3D Rot X") { l ->
                        l.copy(threeDProps = (l.threeDProps ?: ThreeDTextProps(enabled = true)).copy(rotationXDeg = v))
                    }
                }
                LabeledSlider("3D Rotation Y", td.rotationYDeg, -75f..75f, "${td.rotationYDeg.toInt()}°") { v ->
                    viewModel.mutateSelectedLayer("3D Rot Y") { l ->
                        l.copy(threeDProps = (l.threeDProps ?: ThreeDTextProps(enabled = true)).copy(rotationYDeg = v))
                    }
                }
                LabeledSlider("3D Rotation Z", td.rotationZDeg, -180f..180f, "${td.rotationZDeg.toInt()}°") { v ->
                    viewModel.mutateSelectedLayer("3D Rot Z") { l ->
                        l.copy(threeDProps = (l.threeDProps ?: ThreeDTextProps(enabled = true)).copy(rotationZDeg = v))
                    }
                }
                LabeledSlider("Camera Perspective", td.perspective, 3f..16f, "%.1f".format(td.perspective)) { v ->
                    viewModel.mutateSelectedLayer("Perspective") { l ->
                        l.copy(threeDProps = (l.threeDProps ?: ThreeDTextProps(enabled = true)).copy(perspective = v))
                    }
                }
            }
            item {
                SecondaryOutlineButton(
                    text = "Materials & Lighting Editor",
                    onClick = onOpenMaterialLighting,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun MaterialLightingEditorScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val playheadUs by viewModel.playheadUs.collectAsStateWithLifecycle()
    val layer = viewModel.selectedLayer()
    val td = layer?.threeDProps ?: ThreeDTextProps(enabled = true)

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = { StudioTopBar(title = "Materials & Lighting", onBack = onBack) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ProjectPreviewViewport(project, playheadUs, viewModel.compositor, previewShortSidePx = 340)
            }
            item {
                Text("Front Material", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MaterialType.entries.forEach { m ->
                        FilterChip(
                            selected = td.frontMaterial == m,
                            onClick = {
                                viewModel.mutateSelectedLayer("Front Material") { l ->
                                    l.copy(threeDProps = (l.threeDProps ?: ThreeDTextProps(enabled = true)).copy(frontMaterial = m))
                                }
                            },
                            label = { Text(m.displayName) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Extruded Side Material", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MaterialType.entries.forEach { m ->
                        FilterChip(
                            selected = td.sideMaterial == m,
                            onClick = {
                                viewModel.mutateSelectedLayer("Side Material") { l ->
                                    l.copy(threeDProps = (l.threeDProps ?: ThreeDTextProps(enabled = true)).copy(sideMaterial = m))
                                }
                            },
                            label = { Text(m.displayName) }
                        )
                    }
                }
            }
            item {
                ColorSwatchPicker("Front Face Color", td.frontColor) { c ->
                    viewModel.mutateSelectedLayer("Front Color") { l ->
                        l.copy(threeDProps = (l.threeDProps ?: ThreeDTextProps(enabled = true)).copy(frontColor = c))
                    }
                }
                Spacer(Modifier.height(10.dp))
                ColorSwatchPicker("Side Extrusion Color", td.sideColor) { c ->
                    viewModel.mutateSelectedLayer("Side Color") { l ->
                        l.copy(threeDProps = (l.threeDProps ?: ThreeDTextProps(enabled = true)).copy(sideColor = c))
                    }
                }
            }
            item {
                LabeledSlider("Directional Light", td.directionalLightIntensity, 0f..1.5f, "%.2f".format(td.directionalLightIntensity)) { v ->
                    viewModel.mutateSelectedLayer("Directional Light") { l ->
                        l.copy(threeDProps = (l.threeDProps ?: ThreeDTextProps(enabled = true)).copy(directionalLightIntensity = v))
                    }
                }
                LabeledSlider("Ambient Light", td.ambientLightIntensity, 0f..1f, "%.2f".format(td.ambientLightIntensity)) { v ->
                    viewModel.mutateSelectedLayer("Ambient Light") { l ->
                        l.copy(threeDProps = (l.threeDProps ?: ThreeDTextProps(enabled = true)).copy(ambientLightIntensity = v))
                    }
                }
                LabeledSlider("Light Azimuth", td.lightAzimuthDeg, -180f..180f, "${td.lightAzimuthDeg.toInt()}°") { v ->
                    viewModel.mutateSelectedLayer("Light Angle") { l ->
                        l.copy(threeDProps = (l.threeDProps ?: ThreeDTextProps(enabled = true)).copy(lightAzimuthDeg = v))
                    }
                }
                LabeledSlider("Specular Reflection", td.reflectionStrength, 0f..1f, "%.2f".format(td.reflectionStrength)) { v ->
                    viewModel.mutateSelectedLayer("Reflection") { l ->
                        l.copy(threeDProps = (l.threeDProps ?: ThreeDTextProps(enabled = true)).copy(reflectionStrength = v))
                    }
                }
            }
        }
    }
}

@Composable
fun EffectsStudioScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val project by viewModel.activeProject.collectAsStateWithLifecycle()
    val playheadUs by viewModel.playheadUs.collectAsStateWithLifecycle()
    val layer = viewModel.selectedLayer()
    val fx = layer?.effects ?: return

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = { StudioTopBar(title = "Effects Studio", subtitle = layer.name, onBack = onBack) }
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
                Text("Particle Overlay", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ParticleType.entries) { pType ->
                        FilterChip(
                            selected = fx.particleType == pType,
                            onClick = {
                                viewModel.mutateSelectedLayer("Particles") { it.copy(effects = it.effects.copy(particleType = pType)) }
                            },
                            label = { Text(pType.displayName) }
                        )
                    }
                }
            }
            item {
                LabeledSlider("Blur", fx.blurRadius, 0f..30f, "${fx.blurRadius.toInt()} px") { v ->
                    viewModel.mutateSelectedLayer("Blur") { it.copy(effects = it.effects.copy(blurRadius = v)) }
                }
                LabeledSlider("Glow", fx.glowStrength, 0f..36f, "${fx.glowStrength.toInt()} px") { v ->
                    viewModel.mutateSelectedLayer("Glow") { it.copy(effects = it.effects.copy(glowStrength = v)) }
                }
                LabeledSlider("Glitch", fx.glitchIntensity, 0f..1f, "${(fx.glitchIntensity * 100).toInt()}%") { v ->
                    viewModel.mutateSelectedLayer("Glitch") { it.copy(effects = it.effects.copy(glitchIntensity = v)) }
                }
                LabeledSlider("Light Streaks", fx.lightStreaks, 0f..1f, "${(fx.lightStreaks * 100).toInt()}%") { v ->
                    viewModel.mutateSelectedLayer("Light Streaks") { it.copy(effects = it.effects.copy(lightStreaks = v)) }
                }
                LabeledSlider("Vignette", fx.vignetteStrength, 0f..1f, "${(fx.vignetteStrength * 100).toInt()}%") { v ->
                    viewModel.mutateSelectedLayer("Vignette") { it.copy(effects = it.effects.copy(vignetteStrength = v)) }
                }
                LabeledSlider("Film Grain / Noise", fx.noiseAmount, 0f..1f, "${(fx.noiseAmount * 100).toInt()}%") { v ->
                    viewModel.mutateSelectedLayer("Noise") { it.copy(effects = it.effects.copy(noiseAmount = v)) }
                }
            }
        }
    }
}
