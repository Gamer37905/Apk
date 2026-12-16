package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppLanguage
import com.example.core.LocalGameCopy
import com.example.data.BlueprintAspectRatio
import com.example.data.BlueprintImageSize
import com.example.model.CatalogItem
import com.example.model.GameCatalog
import com.example.viewmodel.GeneratedRender
import com.example.viewmodel.ImageGenUiState

@Composable
fun AiDesignStudioScreen(
    uiState: ImageGenUiState,
    selectedSize: BlueprintImageSize,
    selectedAspect: BlueprintAspectRatio,
    gallery: List<GeneratedRender>,
    preselectedItem: CatalogItem?,
    onSelectSize: (BlueprintImageSize) -> Unit,
    onSelectAspect: (BlueprintAspectRatio) -> Unit,
    onGenerate: (String, String) -> Unit
) {
    val copy = LocalGameCopy.current
    val lang = LocalAppLanguage.current

    var prompt by rememberSaveable {
        mutableStateOf(
            preselectedItem?.aiPromptTemplate
                ?: GameCatalog.craftables.first { it.id == "gaming_pc" }.aiPromptTemplate
        )
    }
    var activeTitle by rememberSaveable {
        mutableStateOf(preselectedItem?.nameEn ?: "Neon RTX Gaming PC")
    }

    LaunchedEffect(preselectedItem?.id) {
        if (preselectedItem != null && preselectedItem.aiPromptTemplate.isNotBlank()) {
            prompt = preselectedItem.aiPromptTemplate
            activeTitle = preselectedItem.nameEn
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = copy.aiStudioTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = copy.aiStudioSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Preset crafted item chips
        item {
            Text(
                text = copy.aiPresetsLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GameCatalog.craftables.filter { it.aiPromptTemplate.isNotBlank() }.forEach { item ->
                    FilterChip(
                        selected = activeTitle == item.nameEn,
                        onClick = {
                            activeTitle = item.nameEn
                            prompt = item.aiPromptTemplate
                        },
                        modifier = Modifier.testTag("ai_preset_${item.id}"),
                        label = { Text(item.localizedName(lang), maxLines = 1) }
                    )
                }
            }
        }

        // Image Size Selector: 1K, 2K, 4K (explicitly required)
        item {
            Text(
                text = copy.aiSizeLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BlueprintImageSize.entries.forEach { sizeOption ->
                    FilterChip(
                        selected = selectedSize == sizeOption,
                        onClick = { onSelectSize(sizeOption) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_size_${sizeOption.label.lowercase()}"),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.HighQuality,
                                contentDescription = sizeOption.label,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = "${sizeOption.label} (${sizeOption.resolutionHint})",
                                maxLines = 1
                            )
                        }
                    )
                }
            }
        }

        // Aspect Ratio Selector
        item {
            Text(
                text = copy.aiAspectLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BlueprintAspectRatio.entries.forEach { aspect ->
                    FilterChip(
                        selected = selectedAspect == aspect,
                        onClick = { onSelectAspect(aspect) },
                        modifier = Modifier.testTag("ai_aspect_${aspect.name.lowercase()}"),
                        label = { Text(aspect.label) }
                    )
                }
            }
        }

        // Custom Prompt Input + Generate Button
        item {
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text(copy.aiPromptLabel) },
                placeholder = { Text(copy.aiPromptHint) },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_prompt_input")
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { onGenerate(prompt, activeTitle) },
                enabled = uiState !is ImageGenUiState.Loading && prompt.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("ai_generate_button")
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("${copy.aiGenerateBtn} (${selectedSize.label})")
            }
        }

        // Output Preview Area
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        RoundedCornerShape(18.dp)
                    )
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                when (val state = uiState) {
                    is ImageGenUiState.Idle -> {
                        Text(
                            text = copy.aiEmptyHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 28.dp)
                        )
                    }

                    is ImageGenUiState.Loading -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 32.dp)
                        ) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = copy.aiGeneratingMsg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    is ImageGenUiState.Error -> {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    }

                    is ImageGenUiState.Success -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(
                                bitmap = state.bitmap.asImageBitmap(),
                                contentDescription = state.promptUsed,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(300.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "gemini-nano-banana-3 • ${state.sizeLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (gallery.size > 1) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    gallery.drop(1).forEach { render ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(100.dp)
                        ) {
                            Image(
                                bitmap = render.bitmap.asImageBitmap(),
                                contentDescription = render.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = render.sizeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
