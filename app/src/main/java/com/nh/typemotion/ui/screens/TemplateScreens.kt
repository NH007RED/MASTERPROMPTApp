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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nh.typemotion.model.TemplateCategory
import com.nh.typemotion.model.TemplateItem
import com.nh.typemotion.ui.components.PrimaryBlackButton
import com.nh.typemotion.ui.components.ProjectPreviewViewport
import com.nh.typemotion.ui.components.StudioCard
import com.nh.typemotion.ui.components.StudioTopBar
import com.nh.typemotion.ui.theme.TypeMotionColors
import com.nh.typemotion.viewmodel.MainViewModel

@Composable
fun TemplateGalleryScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenCategory: (TemplateCategory) -> Unit,
    onUseTemplate: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    val templates = viewModel.templates
    val filtered = if (search.isBlank()) emptyList() else {
        templates.filter {
            it.name.contains(search, ignoreCase = true) ||
                it.category.displayName.contains(search, ignoreCase = true) ||
                it.description.contains(search, ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = {
            StudioTopBar(
                title = "Template Gallery",
                subtitle = "${templates.size} offline editable templates",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Search ${templates.size} templates") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
            if (search.isNotBlank()) {
                items(filtered, key = { it.id }) { tpl ->
                    TemplateCardRow(
                        template = tpl,
                        viewModel = viewModel,
                        onUseTemplate = {
                            viewModel.createFromTemplate(tpl)
                            onUseTemplate()
                        }
                    )
                }
            } else {
                items(TemplateCategory.entries) { cat ->
                    val count = viewModel.templatesByCategory(cat).size
                    StudioCard(onClick = { onOpenCategory(cat) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(cat.displayName, fontWeight = FontWeight.SemiBold)
                                Text("$count editable templates", style = MaterialTheme.typography.bodyMedium, color = TypeMotionColors.SubtleText)
                            }
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TemplateCategoryScreen(
    category: TemplateCategory,
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onUseTemplate: () -> Unit
) {
    val items = remember(category) { viewModel.templatesByCategory(category) }

    Scaffold(
        containerColor = TypeMotionColors.White,
        topBar = {
            StudioTopBar(
                title = category.displayName,
                subtitle = "${items.size} templates",
                onBack = onBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(items, key = { it.id }) { tpl ->
                TemplateCardRow(
                    template = tpl,
                    viewModel = viewModel,
                    onUseTemplate = {
                        viewModel.createFromTemplate(tpl)
                        onUseTemplate()
                    }
                )
            }
        }
    }
}

@Composable
private fun TemplateCardRow(
    template: TemplateItem,
    viewModel: MainViewModel,
    onUseTemplate: () -> Unit
) {
    StudioCard {
        ProjectPreviewViewport(
            project = template.project,
            playheadUs = 900_000L,
            compositor = viewModel.compositor,
            previewShortSidePx = 320
        )
        Spacer(Modifier.height(10.dp))
        Text(template.name, style = MaterialTheme.typography.titleMedium)
        Text(template.description, style = MaterialTheme.typography.bodyMedium, color = TypeMotionColors.SubtleText)
        Spacer(Modifier.height(10.dp))
        PrimaryBlackButton(
            text = "Use & Edit Template",
            onClick = onUseTemplate,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
