package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.LocalAppLanguage
import com.example.core.LocalGameCopy
import com.example.model.AvatarAppearance
import com.example.model.AvatarCatalog
import com.example.model.LifeAndMissionsCatalog
import com.example.model.PlayerProfile
import com.example.model.PropertySpec
import com.example.model.SecretMissionSpec
import com.example.model.VehicleSpec
import com.example.ui.components.drawCartoonAvatar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LifeAndMissionsScreen(
    profile: PlayerProfile,
    inventory: Map<String, Int>,
    accruedRent: Long,
    isBusy: Boolean,
    canClaimMission: (SecretMissionSpec) -> Boolean,
    onSaveAvatar: (AvatarAppearance) -> Unit,
    onBuyVehicle: (VehicleSpec) -> Unit,
    onSetActiveVehicle: (String) -> Unit,
    onBuyProperty: (PropertySpec) -> Unit,
    onSetHomeProperty: (String) -> Unit,
    onCollectRent: () -> Unit,
    onNavigateToPoint: (Float, Float) -> Unit,
    onClaimMission: (SecretMissionSpec) -> Unit
) {
    val copy = LocalGameCopy.current
    val lang = LocalAppLanguage.current
    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }

    val subTabs = listOf(
        copy.subTabAvatar,
        copy.subTabVehicles,
        copy.subTabProperties,
        copy.subTabMissions
    )

    Column(modifier = Modifier.fillMaxSize()) {
        SecondaryScrollableTabRow(
            selectedTabIndex = selectedSubTab,
            containerColor = MaterialTheme.colorScheme.surface,
            edgePadding = 12.dp
        ) {
            subTabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedSubTab == index,
                    onClick = { selectedSubTab = index },
                    modifier = Modifier.testTag("life_subtab_$index"),
                    text = { Text(title, maxLines = 1) }
                )
            }
        }

        when (selectedSubTab) {
            0 -> AvatarDesignerTab(
                profile = profile,
                isBusy = isBusy,
                onSaveAvatar = onSaveAvatar
            )

            1 -> VehiclesShopTab(
                profile = profile,
                isBusy = isBusy,
                onBuyVehicle = onBuyVehicle,
                onSetActiveVehicle = onSetActiveVehicle
            )

            2 -> PropertiesTab(
                profile = profile,
                accruedRent = accruedRent,
                isBusy = isBusy,
                onBuyProperty = onBuyProperty,
                onSetHomeProperty = onSetHomeProperty,
                onCollectRent = onCollectRent,
                onNavigateToPoint = onNavigateToPoint
            )

            else -> SecretMissionsTab(
                profile = profile,
                inventory = inventory,
                isBusy = isBusy,
                canClaimMission = canClaimMission,
                onNavigateToPoint = onNavigateToPoint,
                onClaimMission = onClaimMission,
                lang = lang
            )
        }
    }
}

@Composable
private fun AvatarDesignerTab(
    profile: PlayerProfile,
    isBusy: Boolean,
    onSaveAvatar: (AvatarAppearance) -> Unit
) {
    val copy = LocalGameCopy.current
    val lang = LocalAppLanguage.current

    var skinIdx by remember(profile.avatarSkin) { mutableIntStateOf(profile.avatarSkin.toInt().coerceIn(0, AvatarCatalog.skinColors.lastIndex)) }
    var hairIdx by remember(profile.avatarHair) { mutableIntStateOf(profile.avatarHair.toInt().coerceIn(0, AvatarCatalog.hairStylesEn.lastIndex)) }
    var hairColorIdx by remember(profile.avatarHairColor) { mutableIntStateOf(profile.avatarHairColor.toInt().coerceIn(0, AvatarCatalog.hairColors.lastIndex)) }
    var outfitIdx by remember(profile.avatarOutfit) { mutableIntStateOf(profile.avatarOutfit.toInt().coerceIn(0, AvatarCatalog.outfitsEn.lastIndex)) }
    var outfitColorIdx by remember(profile.avatarOutfitColor) { mutableIntStateOf(profile.avatarOutfitColor.toInt().coerceIn(0, AvatarCatalog.outfitColors.lastIndex)) }
    var accessoryIdx by remember(profile.avatarAccessory) { mutableIntStateOf(profile.avatarAccessory.toInt().coerceIn(0, AvatarCatalog.accessoriesEn.lastIndex)) }

    val draft = AvatarAppearance(
        skinIndex = skinIdx,
        hairIndex = hairIdx,
        hairColorIndex = hairColorIdx,
        outfitIndex = outfitIdx,
        outfitColorIndex = outfitColorIdx,
        accessoryIndex = accessoryIdx
    )

    val activeVehicle = LifeAndMissionsCatalog.vehicles.firstOrNull { it.id == profile.activeVehicle }
    val transition = rememberInfiniteTransition(label = "avatar_idle")
    val walkPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.2831855f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "walk_phase"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color(0xFF1A2E4C),
                                    Color(0xFF0A111D)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("avatar_preview_canvas")
                    ) {
                        drawCartoonAvatar(
                            center = Offset(size.width / 2f, size.height / 2f + 8f),
                            scale = 2.6f,
                            appearance = draft,
                            walkPhase = walkPhase,
                            isMoving = true,
                            facingAngleRad = 0f,
                            activeVehicle = null
                        )
                    }
                    if (activeVehicle != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "${copy.drivingBadge}: ${activeVehicle.localizedName(lang)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            ColorSwatchSection(
                title = copy.skinLabel,
                colors = AvatarCatalog.skinColors,
                selectedIndex = skinIdx,
                testTagPrefix = "skin_color",
                onSelect = { skinIdx = it }
            )
        }

        item {
            StyleChipsSection(
                title = copy.hairStyleLabel,
                labels = if (lang == AppLanguage.URDU) AvatarCatalog.hairStylesUr else AvatarCatalog.hairStylesEn,
                selectedIndex = hairIdx,
                testTagPrefix = "hair_style",
                onSelect = { hairIdx = it }
            )
        }

        item {
            ColorSwatchSection(
                title = copy.hairColorLabel,
                colors = AvatarCatalog.hairColors,
                selectedIndex = hairColorIdx,
                testTagPrefix = "hair_color",
                onSelect = { hairColorIdx = it }
            )
        }

        item {
            StyleChipsSection(
                title = copy.outfitLabel,
                labels = if (lang == AppLanguage.URDU) AvatarCatalog.outfitsUr else AvatarCatalog.outfitsEn,
                selectedIndex = outfitIdx,
                testTagPrefix = "outfit_style",
                onSelect = { outfitIdx = it }
            )
        }

        item {
            ColorSwatchSection(
                title = copy.outfitColorLabel,
                colors = AvatarCatalog.outfitColors,
                selectedIndex = outfitColorIdx,
                testTagPrefix = "outfit_color",
                onSelect = { outfitColorIdx = it }
            )
        }

        item {
            StyleChipsSection(
                title = copy.accessoryLabel,
                labels = if (lang == AppLanguage.URDU) AvatarCatalog.accessoriesUr else AvatarCatalog.accessoriesEn,
                selectedIndex = accessoryIdx,
                testTagPrefix = "accessory_style",
                onSelect = { accessoryIdx = it }
            )
        }

        item {
            Button(
                onClick = { onSaveAvatar(draft) },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_avatar_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(copy.saveAvatarBtn)
            }
        }
    }
}

@Composable
private fun ColorSwatchSection(
    title: String,
    colors: List<Long>,
    selectedIndex: Int,
    testTagPrefix: String,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            colors.forEachIndexed { idx, hex ->
                val selected = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(
                            width = if (selected) 3.dp else 1.5.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                        .clickable { onSelect(idx) }
                        .testTag("${testTagPrefix}_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StyleChipsSection(
    title: String,
    labels: List<String>,
    selectedIndex: Int,
    testTagPrefix: String,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            labels.forEachIndexed { idx, label ->
                FilterChip(
                    selected = idx == selectedIndex,
                    onClick = { onSelect(idx) },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("${testTagPrefix}_$idx"),
                    label = { Text(label, maxLines = 1) }
                )
            }
        }
    }
}

@Composable
private fun VehiclesShopTab(
    profile: PlayerProfile,
    isBusy: Boolean,
    onBuyVehicle: (VehicleSpec) -> Unit,
    onSetActiveVehicle: (String) -> Unit
) {
    val copy = LocalGameCopy.current
    val lang = LocalAppLanguage.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(LifeAndMissionsCatalog.vehicles, key = { it.id }) { vehicle ->
            val owned = vehicle.id in profile.ownedVehicles
            val driving = profile.activeVehicle == vehicle.id
            val accent = Color(vehicle.primaryHex)

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent.copy(alpha = 0.18f))
                                .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (vehicle.id == "cyber_scooter") Icons.Default.TwoWheeler else Icons.Default.DirectionsCar,
                                contentDescription = vehicle.localizedName(lang),
                                tint = accent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = vehicle.localizedName(lang),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (driving) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = copy.drivingBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                } else if (owned) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = copy.ownedBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = vehicle.localizedDesc(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Speed, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${vehicle.speedMultiplier}x",
                                style = MaterialTheme.typography.labelLarge,
                                color = accent
                            )
                        }

                        if (!owned) {
                            Button(
                                onClick = { onBuyVehicle(vehicle) },
                                enabled = profile.coins >= vehicle.price && !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("buy_vehicle_${vehicle.id}")
                            ) {
                                Icon(Icons.Default.MonetizationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("${copy.buyBtn} (${vehicle.price})")
                            }
                        } else if (driving) {
                            OutlinedButton(
                                onClick = { onSetActiveVehicle("") },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("park_vehicle_${vehicle.id}")
                            ) {
                                Text(copy.walkBtn)
                            }
                        } else {
                            Button(
                                onClick = { onSetActiveVehicle(vehicle.id) },
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.tertiary,
                                    contentColor = MaterialTheme.colorScheme.onTertiary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("drive_vehicle_${vehicle.id}")
                            ) {
                                Icon(Icons.Default.DirectionsCar, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(copy.driveBtn)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PropertiesTab(
    profile: PlayerProfile,
    accruedRent: Long,
    isBusy: Boolean,
    onBuyProperty: (PropertySpec) -> Unit,
    onSetHomeProperty: (String) -> Unit,
    onCollectRent: () -> Unit,
    onNavigateToPoint: (Float, Float) -> Unit
) {
    val copy = LocalGameCopy.current
    val lang = LocalAppLanguage.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                shape = RoundedCornerShape(18.dp),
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
                            text = copy.collectRentBtn,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "+$accruedRent ${copy.coinsLabel}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Button(
                        onClick = onCollectRent,
                        enabled = accruedRent > 0L && !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("collect_rent_button")
                    ) {
                        Icon(Icons.Default.MonetizationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(copy.collectRentBtn)
                    }
                }
            }
        }

        items(LifeAndMissionsCatalog.properties, key = { it.id }) { prop ->
            val owned = prop.id in profile.ownedProperties
            val isHome = profile.homeProperty == prop.id
            val accent = Color(prop.accentHex)

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(accent.copy(alpha = 0.18f))
                                .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (prop.id == "silicon_tower") Icons.Default.Apartment else Icons.Default.Home,
                                contentDescription = prop.localizedName(lang),
                                tint = accent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = prop.localizedName(lang),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (isHome) {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = "Home",
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = prop.localizedDesc(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "+${prop.passiveCoinsPerTick} ${copy.coinsLabel} / 20s",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (!owned) {
                        Button(
                            onClick = { onBuyProperty(prop) },
                            enabled = profile.coins >= prop.price && !isBusy,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("buy_property_${prop.id}")
                        ) {
                            Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("${copy.buyBtn} (${prop.price} ${copy.coinsLabel})")
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onNavigateToPoint(prop.worldX, prop.worldY) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("visit_property_${prop.id}")
                            ) {
                                Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(copy.goToBeaconBtn, maxLines = 1)
                            }
                            if (!isHome) {
                                Button(
                                    onClick = { onSetHomeProperty(prop.id) },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("set_home_${prop.id}")
                                ) {
                                    Text(copy.setHomeBtn, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecretMissionsTab(
    profile: PlayerProfile,
    inventory: Map<String, Int>,
    isBusy: Boolean,
    canClaimMission: (SecretMissionSpec) -> Boolean,
    onNavigateToPoint: (Float, Float) -> Unit,
    onClaimMission: (SecretMissionSpec) -> Unit,
    lang: AppLanguage
) {
    val copy = LocalGameCopy.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(LifeAndMissionsCatalog.secretMissions, key = { it.id }) { mission ->
            val completed = mission.id in profile.completedMissions
            // Trigger recomputation when inventory/profile change
            val claimable = remember(profile, inventory, mission.id) {
                canClaimMission(mission)
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (completed) MaterialTheme.colorScheme.surfaceContainerLow
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (completed) MaterialTheme.colorScheme.tertiaryContainer
                                    else Color(0xFFEC4899).copy(alpha = 0.2f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (completed) Icons.Default.CheckCircle else Icons.Default.Psychology,
                                contentDescription = mission.localizedTitle(lang),
                                tint = if (completed) MaterialTheme.colorScheme.tertiary else Color(0xFFF472B6),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mission.localizedTitle(lang),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = mission.localizedClue(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "+${mission.rewardCoins} ${copy.coinsLabel} • +${mission.rewardXp} XP",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    if (completed) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = copy.secretCompletedBadge,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onNavigateToPoint(mission.beaconX, mission.beaconY) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("goto_secret_${mission.id}")
                            ) {
                                Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(copy.goToBeaconBtn, maxLines = 1)
                            }
                            Button(
                                onClick = { onClaimMission(mission) },
                                enabled = claimable && !isBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.tertiary,
                                    contentColor = MaterialTheme.colorScheme.onTertiary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("claim_mission_${mission.id}")
                            ) {
                                Icon(
                                    if (claimable) Icons.Default.CheckCircle else Icons.Default.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(copy.secretClaimBtn, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
