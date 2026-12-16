package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.model.CustomerOrder
import com.example.model.GameCatalog
import com.example.model.ListingStatus
import com.example.model.MarketListing
import com.example.model.PlayerProfile
import com.example.ui.components.ItemBadgeIcon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketScreen(
    currentUserId: String,
    profile: PlayerProfile?,
    inventory: Map<String, Int>,
    marketMultipliers: Map<String, Float>,
    customerOrders: List<CustomerOrder>,
    openListings: List<MarketListing>,
    myListings: List<MarketListing>,
    isBusy: Boolean,
    initialSubTab: Int = 0,
    onBuyRaw: (CatalogItem, Int) -> Unit,
    onFulfillOrder: (CustomerOrder) -> Unit,
    onRefreshOrders: () -> Unit,
    onListOnExchange: (CatalogItem, Int, Long) -> Unit,
    onBuyExchangeListing: (MarketListing) -> Unit,
    onClaimPayout: (MarketListing) -> Unit,
    onCancelListing: (MarketListing) -> Unit
) {
    val copy = LocalGameCopy.current
    val lang = LocalAppLanguage.current
    var selectedSubTab by remember(initialSubTab) { mutableIntStateOf(initialSubTab) }
    var showCreateListingDialog by remember { mutableStateOf(false) }

    val subTabs = listOf(copy.subTabDepot, copy.subTabOrders, copy.subTabExchange)
    val playerCoins = profile?.coins ?: 0L

    Column(modifier = Modifier.fillMaxSize()) {
        SecondaryTabRow(
            selectedTabIndex = selectedSubTab,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            subTabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedSubTab == index,
                    onClick = { selectedSubTab = index },
                    modifier = Modifier.testTag("market_subtab_$index"),
                    text = { Text(title, maxLines = 1) }
                )
            }
        }

        when (selectedSubTab) {
            0 -> {
                // Supply Depot: Buy Raw Materials
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(GameCatalog.rawMaterials, key = { it.id }) { item ->
                        val mult = marketMultipliers[item.id] ?: 1.0f
                        val unitPrice = (item.baseBuyPrice * mult).toInt().coerceAtLeast(8)
                        val deltaPct = ((mult - 1.0f) * 100).toInt()
                        val stock = inventory[item.id] ?: 0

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
                                    ItemBadgeIcon(item = item, sizeDp = 46)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = item.localizedName(lang),
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Surface(
                                                color = if (deltaPct <= 0) MaterialTheme.colorScheme.tertiaryContainer
                                                else MaterialTheme.colorScheme.secondaryContainer,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = if (deltaPct >= 0) "+$deltaPct%" else "$deltaPct%",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (deltaPct <= 0) MaterialTheme.colorScheme.onTertiaryContainer
                                                    else MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${copy.stockLabel}: $stock • $unitPrice ${copy.coinsLabel}/ea",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onBuyRaw(item, 1) },
                                        enabled = playerCoins >= unitPrice && !isBusy,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("buy_1_${item.id}")
                                    ) {
                                        Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("${copy.buyBtn} 1 ($unitPrice)")
                                    }
                                    OutlinedButton(
                                        onClick = { onBuyRaw(item, 5) },
                                        enabled = playerCoins >= unitPrice * 5L && !isBusy,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("buy_5_${item.id}")
                                    ) {
                                        Text("${copy.buyBtn} 5 (${unitPrice * 5})")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Customer Orders (Direct Contracts with Bonus Payout)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = copy.subTabOrders,
                                style = MaterialTheme.typography.titleLarge
                            )
                            OutlinedButton(
                                onClick = onRefreshOrders,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("refresh_orders_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(copy.refreshOrdersBtn)
                            }
                        }
                    }

                    items(customerOrders, key = { it.id }) { order ->
                        val item = GameCatalog.byId[order.itemId] ?: return@items
                        val have = inventory[order.itemId] ?: 0
                        val canDeliver = have >= order.quantity
                        val payout = ((item.baseSellPrice * order.quantity) * (1f + order.bonusPercent / 100f)).toInt()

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
                                    ItemBadgeIcon(item = item, sizeDp = 46)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = order.localizedClient(lang),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${order.quantity}x ${item.localizedName(lang)}",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "${copy.stockLabel}: $have/${order.quantity} • +${order.bonusPercent}% ${copy.bonusLabel}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Default.MonetizationOn,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = "$payout",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(10.dp))

                                Button(
                                    onClick = { onFulfillOrder(order) },
                                    enabled = canDeliver && !isBusy,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.tertiary,
                                        contentColor = MaterialTheme.colorScheme.onTertiary
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("deliver_order_${order.id}")
                                ) {
                                    Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (canDeliver) copy.fulfillOrderBtn else copy.missingStock)
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                // Global Tech Exchange (Firestore Player-to-Player Market)
                val craftableStock = remember(inventory) {
                    GameCatalog.craftables.filter { (inventory[it.id] ?: 0) > 0 }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Button(
                            onClick = { showCreateListingDialog = true },
                            enabled = craftableStock.isNotEmpty() && !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("open_list_item_dialog")
                        ) {
                            Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (craftableStock.isNotEmpty()) copy.listForSaleBtn
                                else copy.emptyInventoryHint
                            )
                        }
                    }

                    // Seller's own active / sold listings
                    items(myListings.filter { !it.payoutClaimed && it.status != ListingStatus.CANCELLED.name }, key = { "mine_${it.id}" }) { listing ->
                        val item = GameCatalog.byId[listing.itemId]
                        val status = ListingStatus.safeFrom(listing.status)

                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${listing.quantity}x ${item?.localizedName(lang) ?: listing.itemName}",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "${listing.price} ${copy.coinsLabel} • ${if (status == ListingStatus.SOLD) copy.soldBadge else copy.openBadge}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (status == ListingStatus.SOLD) MaterialTheme.colorScheme.tertiary
                                        else MaterialTheme.colorScheme.primary
                                    )
                                }

                                if (status == ListingStatus.SOLD) {
                                    Button(
                                        onClick = { onClaimPayout(listing) },
                                        enabled = !isBusy,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.tertiary,
                                            contentColor = MaterialTheme.colorScheme.onTertiary
                                        ),
                                        modifier = Modifier.testTag("claim_listing_${listing.id}")
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(copy.claimPayoutBtn)
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { onCancelListing(listing) },
                                        enabled = !isBusy,
                                        modifier = Modifier.testTag("cancel_listing_${listing.id}")
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(copy.cancelListingBtn)
                                    }
                                }
                            }
                        }
                    }

                    // Open listings from other players
                    val otherOpen = openListings.filter { it.sellerId != currentUserId }
                    if (otherOpen.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Storefront,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = copy.emptyExchangeHint,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(otherOpen, key = { it.id }) { listing ->
                            val item = GameCatalog.byId[listing.itemId]
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (item != null) {
                                        ItemBadgeIcon(item = item, sizeDp = 44)
                                        Spacer(Modifier.width(12.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${listing.quantity}x ${item?.localizedName(lang) ?: listing.itemName}",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "${listing.sellerName} • ${listing.price} ${copy.coinsLabel}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Button(
                                        onClick = { onBuyExchangeListing(listing) },
                                        enabled = playerCoins >= listing.price && !isBusy,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("buy_listing_${listing.id}")
                                    ) {
                                        Text("${copy.buyBtn} (${listing.price})")
                                    }
                                }
                            }
                        }
                    }
                }

                if (showCreateListingDialog && craftableStock.isNotEmpty()) {
                    CreateListingDialog(
                        availableItems = craftableStock,
                        inventory = inventory,
                        onDismiss = { showCreateListingDialog = false },
                        onConfirm = { item, qty, price ->
                            showCreateListingDialog = false
                            onListOnExchange(item, qty, price)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateListingDialog(
    availableItems: List<CatalogItem>,
    inventory: Map<String, Int>,
    onDismiss: () -> Unit,
    onConfirm: (CatalogItem, Int, Long) -> Unit
) {
    val copy = LocalGameCopy.current
    val lang = LocalAppLanguage.current
    var selectedItem by remember { mutableStateOf(availableItems.first()) }
    var priceText by remember(selectedItem) {
        mutableStateOf((selectedItem.baseSellPrice * 1.15f).toInt().toString())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(copy.listForSaleBtn) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                availableItems.take(5).forEach { item ->
                    val stock = inventory[item.id] ?: 0
                    FilterChip(
                        selected = selectedItem.id == item.id,
                        onClick = { selectedItem = item },
                        label = { Text("${item.localizedName(lang)} ($stock)") }
                    )
                }
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { input -> priceText = input.filter { it.isDigit() } },
                    label = { Text(copy.coinsLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val parsedPrice = priceText.toLongOrNull() ?: 0L
            Button(
                onClick = { onConfirm(selectedItem, 1, parsedPrice) },
                enabled = parsedPrice in 1L..10_000_000L
            ) {
                Text(copy.listForSaleBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(copy.cancelListingBtn)
            }
        }
    )
}
