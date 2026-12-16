package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppLanguage
import com.example.core.LocalGameCopy
import com.example.model.CatalogItem
import com.example.model.CraftingJob
import com.example.model.GameCatalog
import com.example.model.ItemCategory
import com.example.model.PlayerProfile
import com.example.ui.components.ItemBadgeIcon

private enum class CraftFilter {
    ALL,
    COMPONENTS,
    PCS
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkshopScreen(
    profile: PlayerProfile?,
    inventory: Map<String, Int>,
    craftingJob: CraftingJob?,
    craftingProgress: Float,
    isBusy: Boolean,
    onCraft: (CatalogItem) -> Unit,
    onQuickSell: (CatalogItem) -> Unit,
    onUpgradeWorkshop: () -> Unit,
    onOpenAiRender: (CatalogItem) -> Unit
) {
    val copy = LocalGameCopy.current
    val lang = LocalAppLanguage.current
    var filter by remember { mutableStateOf(CraftFilter.ALL) }

    val currentTier = (profile?.workshopTier ?: 1L).toInt()
    val nextTierCost = GameCatalog.tierUpgradeCost(currentTier)
    val canUpgrade = currentTier < 5 && (profile?.coins ?: 0L) >= nextTierCost

    val displayedItems = remember(filter) {
        when (filter) {
            CraftFilter.ALL -> GameCatalog.craftables
            CraftFilter.COMPONENTS -> GameCatalog.craftables.filter { it.category == ItemCategory.COMPONENT }
            CraftFilter.PCS -> GameCatalog.craftables.filter { it.category == ItemCategory.COMPLETE_PC }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            // Workshop Tier & Upgrade Card
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${copy.zoneWorkshop} • ${copy.tierLabel} $currentTier / 5",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = copy.craftTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (currentTier < 5) {
                        Button(
                            onClick = onUpgradeWorkshop,
                            enabled = canUpgrade && !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("upgrade_workshop_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowUpward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("${copy.upgradeWorkshopBtn} ($nextTierCost)", maxLines = 1)
                        }
                    }
                }
            }
        }

        if (craftingJob != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${copy.craftingLabel} ${craftingJob.item.localizedName(lang)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "${(craftingProgress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { craftingProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surface
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filter == CraftFilter.ALL,
                    onClick = { filter = CraftFilter.ALL },
                    modifier = Modifier.testTag("craft_filter_all"),
                    label = { Text(copy.filterAll) }
                )
                FilterChip(
                    selected = filter == CraftFilter.COMPONENTS,
                    onClick = { filter = CraftFilter.COMPONENTS },
                    modifier = Modifier.testTag("craft_filter_components"),
                    label = { Text(copy.filterComponents) }
                )
                FilterChip(
                    selected = filter == CraftFilter.PCS,
                    onClick = { filter = CraftFilter.PCS },
                    modifier = Modifier.testTag("craft_filter_pcs"),
                    label = { Text(copy.filterPcs) }
                )
            }
        }

        items(displayedItems, key = { it.id }) { item ->
            val stock = inventory[item.id] ?: 0
            val unlocked = currentTier >= item.requiredTier
            val hasIngredients = item.recipe.all { (inventory[it.itemId] ?: 0) >= it.quantity }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ItemBadgeIcon(item = item, sizeDp = 48)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = item.localizedName(lang),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "${copy.stockLabel}: $stock",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.localizedDesc(lang),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = { onOpenAiRender(item) },
                            modifier = Modifier.testTag("ai_render_item_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "AI Blueprint",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = copy.ingredientsLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item.recipe.forEach { req ->
                            val have = inventory[req.itemId] ?: 0
                            val enough = have >= req.quantity
                            val ingName = GameCatalog.byId[req.itemId]?.localizedName(lang) ?: req.itemId
                            Surface(
                                color = if (enough) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                                else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "$ingName $have/${req.quantity}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (enough) MaterialTheme.colorScheme.onTertiaryContainer
                                    else MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onCraft(item) },
                            enabled = unlocked && hasIngredients && craftingJob == null && !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("craft_button_${item.id}")
                        ) {
                            Icon(
                                imageVector = if (unlocked) Icons.Default.Build else Icons.Default.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (unlocked) copy.craftBtn else "${copy.tierLocked} ${item.requiredTier}",
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = { onQuickSell(item) },
                            enabled = stock > 0 && !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("quick_sell_button_${item.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sell,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.MonetizationOn,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            Text("${item.baseSellPrice}", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
