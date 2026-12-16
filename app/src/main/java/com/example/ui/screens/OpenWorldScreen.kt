package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Recycling
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.core.LocalAppLanguage
import com.example.core.LocalGameCopy
import com.example.model.AvatarAppearance
import com.example.model.GameCatalog
import com.example.model.LifeAndMissionsCatalog
import com.example.model.NpcBuyer
import com.example.model.PlayerProfile
import com.example.model.ScrapNode
import com.example.model.SecretMissionSpec
import com.example.model.WORLD_HEIGHT
import com.example.model.WORLD_WIDTH
import com.example.model.WorldDefaults
import com.example.model.ZoneType
import com.example.ui.components.drawCartoonAvatar
import com.example.viewmodel.WorldUiState
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun OpenWorldScreen(
    worldState: WorldUiState,
    profile: PlayerProfile?,
    inventory: Map<String, Int>,
    onJoystickMove: (Float, Float) -> Unit,
    onWalkToPoint: (Float, Float) -> Unit,
    onJumpToZone: (ZoneType) -> Unit,
    onEnterZone: (ZoneType) -> Unit,
    onSellToNpc: (NpcBuyer) -> Unit,
    onScavenge: (ScrapNode) -> Unit,
    onClaimSecretMission: (SecretMissionSpec) -> Unit
) {
    val copy = LocalGameCopy.current
    val lang = LocalAppLanguage.current
    var canvasSize by remember { mutableStateOf(IntSize(1000, 1200)) }

    val avatarAppearance = remember(profile) {
        AvatarAppearance(
            skinIndex = profile?.avatarSkin?.toInt() ?: 1,
            hairIndex = profile?.avatarHair?.toInt() ?: 0,
            hairColorIndex = profile?.avatarHairColor?.toInt() ?: 0,
            outfitIndex = profile?.avatarOutfit?.toInt() ?: 0,
            outfitColorIndex = profile?.avatarOutfitColor?.toInt() ?: 0,
            accessoryIndex = profile?.avatarAccessory?.toInt() ?: 0
        )
    }
    val activeVehicle = remember(profile?.activeVehicle) {
        LifeAndMissionsCatalog.vehicles.firstOrNull { it.id == profile?.activeVehicle }
    }
    val ownedProperties = remember(profile?.ownedProperties) {
        val ownedIds = profile?.ownedProperties?.toSet().orEmpty()
        LifeAndMissionsCatalog.properties.filter { it.id in ownedIds }
    }
    val uncompletedSecrets = remember(profile?.completedMissions) {
        val completedIds = profile?.completedMissions?.toSet().orEmpty()
        LifeAndMissionsCatalog.secretMissions.filter { it.id !in completedIds }
    }

    val zoneColors = mapOf(
        ZoneType.WORKSHOP to MaterialTheme.colorScheme.primary,
        ZoneType.SUPPLY_DEPOT to MaterialTheme.colorScheme.secondary,
        ZoneType.TECH_BAZAAR to MaterialTheme.colorScheme.tertiary,
        ZoneType.SCRAPYARD to Color(0xFFF97316),
        ZoneType.AI_LAB to Color(0xFFA78BFA)
    )

    fun zoneTitle(type: ZoneType): String = when (type) {
        ZoneType.WORKSHOP -> copy.zoneWorkshop
        ZoneType.SUPPLY_DEPOT -> copy.zoneDepot
        ZoneType.TECH_BAZAAR -> copy.zoneBazaar
        ZoneType.SCRAPYARD -> copy.zoneScrapyard
        ZoneType.AI_LAB -> copy.zoneAiLab
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF080E17))
    ) {
        val viewW = canvasSize.width.toFloat().coerceAtLeast(1f)
        val viewH = canvasSize.height.toFloat().coerceAtLeast(1f)
        val camX = (worldState.playerX - viewW / 2f).coerceIn(0f, (WORLD_WIDTH - viewW).coerceAtLeast(0f))
        val camY = (worldState.playerY - viewH / 2f).coerceIn(0f, (WORLD_HEIGHT - viewH).coerceAtLeast(0f))
        val nowMs = System.currentTimeMillis()

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { canvasSize = it }
                .pointerInput(camX, camY) {
                    detectTapGestures { tapOffset ->
                        val worldTapX = tapOffset.x + camX
                        val worldTapY = tapOffset.y + camY
                        onWalkToPoint(worldTapX, worldTapY)
                    }
                }
                .testTag("open_world_canvas")
        ) {
            // Subtle circuit-board city grid
            val gridStep = 80f
            val startX = -(camX % gridStep)
            val startY = -(camY % gridStep)
            var gx = startX
            while (gx < size.width) {
                drawLine(
                    color = Color(0xFF132238),
                    start = Offset(gx, 0f),
                    end = Offset(gx, size.height),
                    strokeWidth = 1.5f
                )
                gx += gridStep
            }
            var gy = startY
            while (gy < size.height) {
                drawLine(
                    color = Color(0xFF132238),
                    start = Offset(0f, gy),
                    end = Offset(size.width, gy),
                    strokeWidth = 1.5f
                )
                gy += gridStep
            }

            // Road traces connecting districts
            val workshopCenter = WorldDefaults.zones.first { it.type == ZoneType.WORKSHOP }
            WorldDefaults.zones.filter { it.type != ZoneType.WORKSHOP }.forEach { zone ->
                val p1 = Offset(workshopCenter.centerX - camX, workshopCenter.centerY - camY)
                val p2 = Offset(zone.centerX - camX, zone.centerY - camY)
                drawLine(color = Color(0xFF1B314F), start = p1, end = p2, strokeWidth = 26f)
                drawLine(
                    color = Color(0xFF00E5FF).copy(alpha = 0.28f),
                    start = p1,
                    end = p2,
                    strokeWidth = 3f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f)
                )
            }

            // South Residential Boulevard for owned Homes / Properties
            drawLine(
                color = Color(0xFF1E293B),
                start = Offset(180f - camX, 930f - camY),
                end = Offset(1400f - camX, 930f - camY),
                strokeWidth = 24f
            )

            // District Zones
            WorldDefaults.zones.forEach { zone ->
                val screenPos = Offset(zone.centerX - camX, zone.centerY - camY)
                val zColor = zoneColors[zone.type] ?: Color.Cyan

                drawCircle(color = zColor.copy(alpha = 0.10f), radius = zone.radius, center = screenPos)
                drawCircle(
                    color = zColor.copy(alpha = 0.5f),
                    radius = zone.radius,
                    center = screenPos,
                    style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f))
                )
                drawRoundRect(
                    color = zColor.copy(alpha = 0.24f),
                    topLeft = Offset(screenPos.x - 42f, screenPos.y - 42f),
                    size = Size(84f, 84f),
                    cornerRadius = CornerRadius(18f, 18f)
                )
                drawRoundRect(
                    color = zColor,
                    topLeft = Offset(screenPos.x - 42f, screenPos.y - 42f),
                    size = Size(84f, 84f),
                    cornerRadius = CornerRadius(18f, 18f),
                    style = Stroke(width = 3f)
                )
            }

            // Player-Owned Houses & Real Estate Properties
            ownedProperties.forEach { prop ->
                val pos = Offset(prop.worldX - camX, prop.worldY - camY)
                val pColor = Color(prop.accentHex)
                val isHome = profile?.homeProperty == prop.id
                drawCircle(color = pColor.copy(alpha = 0.18f), radius = 64f, center = pos)
                // Cartoon house silhouette
                drawRoundRect(
                    color = pColor.copy(alpha = 0.35f),
                    topLeft = Offset(pos.x - 32f, pos.y - 18f),
                    size = Size(64f, 46f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
                drawRoundRect(
                    color = pColor,
                    topLeft = Offset(pos.x - 32f, pos.y - 18f),
                    size = Size(64f, 46f),
                    cornerRadius = CornerRadius(10f, 10f),
                    style = Stroke(width = 3f)
                )
                val roof = Path().apply {
                    moveTo(pos.x - 40f, pos.y - 16f)
                    lineTo(pos.x, pos.y - 46f)
                    lineTo(pos.x + 40f, pos.y - 16f)
                    close()
                }
                drawPath(roof, pColor)
                if (isHome) {
                    drawCircle(color = Color(0xFFFACC15), radius = 7f, center = Offset(pos.x, pos.y + 6f))
                }
            }

            // Secret Mission Beacons
            uncompletedSecrets.forEach { mission ->
                val pos = Offset(mission.beaconX - camX, mission.beaconY - camY)
                drawCircle(
                    color = Color(0xFFEC4899).copy(alpha = 0.22f),
                    radius = 36f,
                    center = pos
                )
                drawCircle(
                    color = Color(0xFFF472B6),
                    radius = 22f,
                    center = pos,
                    style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f))
                )
                drawCircle(color = Color(0xFFFACC15), radius = 8f, center = pos)
            }

            // Scavenge Scrap Nodes
            worldState.scrapNodes.forEach { node ->
                val active = node.cooldownUntilMs <= nowMs
                val pos = Offset(node.x - camX, node.y - camY)
                val nodeColor = if (active) Color(0xFFFFB74D) else Color(0xFF334155)
                drawRoundRect(
                    color = nodeColor.copy(alpha = if (active) 0.25f else 0.15f),
                    topLeft = Offset(pos.x - 20f, pos.y - 20f),
                    size = Size(40f, 40f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawRoundRect(
                    color = nodeColor,
                    topLeft = Offset(pos.x - 20f, pos.y - 20f),
                    size = Size(40f, 40f),
                    cornerRadius = CornerRadius(8f, 8f),
                    style = Stroke(width = 2.5f)
                )
                if (active) {
                    drawCircle(color = nodeColor, radius = 6f, center = pos)
                }
            }

            // Walk target indicator
            val tx = worldState.walkTargetX
            val ty = worldState.walkTargetY
            if (tx != null && ty != null) {
                val targetScreen = Offset(tx - camX, ty - camY)
                drawCircle(
                    color = Color(0xFF00E5FF).copy(alpha = 0.65f),
                    radius = 14f,
                    center = targetScreen,
                    style = Stroke(width = 2.5f)
                )
            }

            // NPC Buyers
            worldState.npcs.forEach { npc ->
                val npcPos = Offset(npc.x - camX, npc.y - camY)
                val npcColor = Color(npc.colorHex)
                drawCircle(color = npcColor.copy(alpha = 0.22f), radius = 28f, center = npcPos)
                drawCircle(color = npcColor, radius = 16f, center = npcPos)
                drawCircle(color = Color.White, radius = 5f, center = Offset(npcPos.x, npcPos.y - 4f))
            }

            // Stylized Cartoon Player Character (Walking or Driving Vehicle)
            val playerScreen = Offset(worldState.playerX - camX, worldState.playerY - camY)
            drawCartoonAvatar(
                center = playerScreen,
                scale = 1.15f,
                appearance = avatarAppearance,
                walkPhase = worldState.walkPhase,
                isMoving = worldState.isMoving,
                facingAngleRad = worldState.facingAngle,
                activeVehicle = activeVehicle
            )
        }

        // Screen-projected District Labels
        WorldDefaults.zones.forEach { zone ->
            val sx = zone.centerX - camX
            val sy = zone.centerY - camY
            if (sx in -120f..(viewW + 120f) && sy in -120f..(viewH + 120f)) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .offset { IntOffset((sx - 55.dp.toPx()).roundToInt(), (sy - 72.dp.toPx()).roundToInt()) }
                ) {
                    Text(
                        text = zoneTitle(zone.type),
                        style = MaterialTheme.typography.labelMedium,
                        color = zoneColors[zone.type] ?: MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Screen-projected Owned Property Labels
        ownedProperties.forEach { prop ->
            val sx = prop.worldX - camX
            val sy = prop.worldY - camY
            if (sx in -120f..(viewW + 120f) && sy in -120f..(viewH + 120f)) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .offset { IntOffset((sx - 52.dp.toPx()).roundToInt(), (sy - 68.dp.toPx()).roundToInt()) }
                ) {
                    Text(
                        text = prop.localizedName(lang),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(prop.accentHex),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // Screen-projected Secret Beacon Badges
        uncompletedSecrets.forEach { mission ->
            val sx = mission.beaconX - camX
            val sy = mission.beaconY - camY
            if (sx in -100f..(viewW + 100f) && sy in -100f..(viewH + 100f)) {
                Surface(
                    color = Color(0xFF831843).copy(alpha = 0.92f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .offset { IntOffset((sx - 18.dp.toPx()).roundToInt(), (sy - 46.dp.toPx()).roundToInt()) }
                ) {
                    Text(
                        text = "?",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFFDE047),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // NPC Buyer Labels
        worldState.npcs.forEach { npc ->
            val sx = npc.x - camX
            val sy = npc.y - camY
            if (sx in -100f..(viewW + 100f) && sy in -100f..(viewH + 100f)) {
                val wantedItem = GameCatalog.byId[npc.wantedItemId]
                val hasStock = (inventory[npc.wantedItemId] ?: 0) >= npc.wantedQty
                Surface(
                    color = if (hasStock) MaterialTheme.colorScheme.tertiaryContainer
                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .offset { IntOffset((sx - 52.dp.toPx()).roundToInt(), (sy - 48.dp.toPx()).roundToInt()) }
                ) {
                    Text(
                        text = "${wantedItem?.localizedName(lang) ?: npc.wantedItemId} +${npc.bonusPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasStock) MaterialTheme.colorScheme.onTertiaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // Top District Quick-Jump Bar + Walk Tip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WorldDefaults.zones.forEach { zone ->
                    val active = worldState.nearbyZone?.type == zone.type
                    FilterChip(
                        selected = active,
                        onClick = { onJumpToZone(zone.type) },
                        modifier = Modifier.testTag("zone_chip_${zone.type.name.lowercase()}"),
                        label = { Text(zoneTitle(zone.type), maxLines = 1) }
                    )
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .padding(horizontal = 14.dp, vertical = 4.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = copy.walkTip,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        // Bottom-left Virtual Thumbstick
        VirtualThumbstick(
            onMove = onJoystickMove,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 16.dp)
        )

        // Bottom-right Context Interaction Card
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = 16.dp)
                .width(220.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.End
        ) {
            worldState.nearbySecretMission?.let { mission ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.5.dp, Color(0xFFF472B6), RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Psychology,
                                contentDescription = null,
                                tint = Color(0xFFF472B6),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = copy.secretDiscovered,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFF472B6)
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${mission.localizedTitle(lang)} (+${mission.rewardCoins})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { onClaimSecretMission(mission) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("claim_secret_mission_button")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(copy.secretClaimBtn, maxLines = 1)
                        }
                    }
                }
            }

            worldState.nearbyNpc?.let { npc ->
                val wanted = GameCatalog.byId[npc.wantedItemId]
                val have = inventory[npc.wantedItemId] ?: 0
                val canSell = have >= npc.wantedQty
                val offerCoins = if (wanted != null) {
                    ((wanted.baseSellPrice * npc.wantedQty) * (1f + npc.bonusPercent / 100f)).toInt()
                } else 0

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "${npc.localizedName(lang)} • +${npc.bonusPercent}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${npc.wantedQty}x ${wanted?.localizedName(lang) ?: npc.wantedItemId} → $offerCoins",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { onSellToNpc(npc) },
                            enabled = canSell,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("npc_sell_button")
                        ) {
                            Icon(Icons.Default.Sell, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (canSell) copy.sellNowBtn else copy.missingStock, maxLines = 1)
                        }
                    }
                }
            }

            worldState.nearbyScrap?.let { node ->
                val reward = GameCatalog.byId[node.rewardItemId]
                Button(
                    onClick = { onScavenge(node) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("scavenge_button")
                ) {
                    Icon(Icons.Default.Recycling, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${copy.scavengeBtn} (+${node.rewardQty} ${reward?.localizedName(lang).orEmpty()})", maxLines = 1)
                }
            }

            worldState.nearbyZone?.let { zone ->
                if (zone.type != ZoneType.SCRAPYARD) {
                    val zoneIcon = when (zone.type) {
                        ZoneType.WORKSHOP -> Icons.Default.Build
                        ZoneType.SUPPLY_DEPOT -> Icons.Default.Inventory2
                        ZoneType.TECH_BAZAAR -> Icons.Default.Storefront
                        ZoneType.AI_LAB -> Icons.Default.AutoAwesome
                        ZoneType.SCRAPYARD -> Icons.Default.Recycling
                    }
                    Button(
                        onClick = { onEnterZone(zone.type) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("enter_zone_button")
                    ) {
                        Icon(zoneIcon, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("${zoneTitle(zone.type)} • ${copy.interactBtn}", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun VirtualThumbstick(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val outerRadiusPx = 110f
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .size(116.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
            .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knobOffset + dragAmount
                        val dist = hypot(next.x, next.y)
                        val clamped = if (dist > outerRadiusPx) {
                            Offset(next.x / dist * outerRadiusPx, next.y / dist * outerRadiusPx)
                        } else next
                        knobOffset = clamped
                        onMove(clamped.x / outerRadiusPx, clamped.y / outerRadiusPx)
                    }
                )
            }
            .testTag("virtual_thumbstick"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.85f))
        )
    }
}
