package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.GameRepository
import com.example.model.AvatarAppearance
import com.example.model.CatalogItem
import com.example.model.CraftingJob
import com.example.model.CustomerOrder
import com.example.model.GameCatalog
import com.example.model.ItemCategory
import com.example.model.LifeAndMissionsCatalog
import com.example.model.MarketListing
import com.example.model.NpcBuyer
import com.example.model.PlayerProfile
import com.example.model.PropertySpec
import com.example.model.ScrapNode
import com.example.model.SecretMissionSpec
import com.example.model.WORLD_HEIGHT
import com.example.model.WORLD_WIDTH
import com.example.model.VehicleSpec
import com.example.model.WorldDefaults
import com.example.model.WorldZone
import com.example.model.ZoneType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class WorldUiState(
    val playerX: Float = 800f,
    val playerY: Float = 660f,
    val facingAngle: Float = 0f,
    val isMoving: Boolean = false,
    val walkPhase: Float = 0f,
    val walkTargetX: Float? = null,
    val walkTargetY: Float? = null,
    val npcs: List<NpcBuyer> = WorldDefaults.createBuyers(1),
    val scrapNodes: List<ScrapNode> = WorldDefaults.initialScrapNodes,
    val nearbyZone: WorldZone? = null,
    val nearbyNpc: NpcBuyer? = null,
    val nearbyScrap: ScrapNode? = null,
    val nearbySecretMission: SecretMissionSpec? = null
)

class GameViewModel(
    private val repository: GameRepository,
    private val currentUserId: String,
    private val defaultDisplayName: String
) : ViewModel() {

    val profileState: StateFlow<UiState<PlayerProfile>> =
        repository.observePlayerProfile(currentUserId)
            .map<PlayerProfile?, UiState<PlayerProfile>> { profile ->
                if (profile != null) {
                    UiState.Success(profile)
                } else {
                    UiState.Loading
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing profile", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load workshop profile"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val inventory: StateFlow<Map<String, Int>> =
        repository.observeInventory(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing inventory", firestoreError ?: error)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyMap()
            )

    val openMarketListings: StateFlow<List<MarketListing>> =
        repository.observeOpenMarketListings()
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing open market", firestoreError ?: error)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )

    val myMarketListings: StateFlow<List<MarketListing>> =
        repository.observeMyMarketListings(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing my listings", firestoreError ?: error)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )

    private val _worldState = MutableStateFlow(WorldUiState())
    val worldState: StateFlow<WorldUiState> = _worldState.asStateFlow()

    private val _marketMultipliers = MutableStateFlow(
        GameCatalog.rawMaterials.associate { it.id to 1.0f }
    )
    val marketMultipliers: StateFlow<Map<String, Float>> = _marketMultipliers.asStateFlow()

    private val _customerOrders = MutableStateFlow<List<CustomerOrder>>(emptyList())
    val customerOrders: StateFlow<List<CustomerOrder>> = _customerOrders.asStateFlow()

    private val _craftingJob = MutableStateFlow<CraftingJob?>(null)
    val craftingJob: StateFlow<CraftingJob?> = _craftingJob.asStateFlow()

    private val _craftingProgress = MutableStateFlow(0f)
    val craftingProgress: StateFlow<Float> = _craftingProgress.asStateFlow()

    private val _accruedRent = MutableStateFlow(0L)
    val accruedRent: StateFlow<Long> = _accruedRent.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var joystickX = 0f
    private var joystickY = 0f
    private var lastSyncedTier = 1
    private var restoredSavedPosition = false
    private var lastSavedX = 800f
    private var lastSavedY = 660f
    private var activeSpeedMultiplier = 1.0f
    private var completedMissionIds: Set<String> = emptySet()

    init {
        viewModelScope.launch {
            val result = repository.ensurePlayerInitialized(currentUserId, defaultDisplayName)
            if (result.isFailure) {
                _events.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Init failed")
            }
        }

        refreshCustomerOrders(tier = 1)
        watchProfileUpdates()
        startWorldLoop()
        startEconomyAndRentLoop()
    }

    private fun watchProfileUpdates() {
        viewModelScope.launch {
            profileState.collect { state ->
                if (state is UiState.Success) {
                    val profile = state.data
                    // Resume from saved world coordinates on initial load!
                    if (!restoredSavedPosition) {
                        restoredSavedPosition = true
                        val savedX = profile.playerX.toFloat().coerceIn(70f, WORLD_WIDTH - 70f)
                        val savedY = profile.playerY.toFloat().coerceIn(70f, WORLD_HEIGHT - 70f)
                        lastSavedX = savedX
                        lastSavedY = savedY
                        _worldState.value = _worldState.value.copy(
                            playerX = savedX,
                            playerY = savedY
                        )
                    }

                    val vehicle = LifeAndMissionsCatalog.vehicles
                        .firstOrNull { it.id == profile.activeVehicle }
                    activeSpeedMultiplier = vehicle?.speedMultiplier ?: 1.0f
                    completedMissionIds = profile.completedMissions.toSet()

                    val tier = profile.workshopTier.toInt().coerceIn(1, 5)
                    if (tier != lastSyncedTier) {
                        lastSyncedTier = tier
                        _worldState.value = _worldState.value.copy(
                            npcs = WorldDefaults.createBuyers(tier)
                        )
                        refreshCustomerOrders(tier)
                    }
                }
            }
        }
    }

    private fun startWorldLoop() {
        viewModelScope.launch {
            var tickCount = 0L
            while (isActive) {
                delay(33L)
                tickCount++
                val current = _worldState.value
                var px = current.playerX
                var py = current.playerY
                var angle = current.facingAngle
                var moving = false
                var targetX = current.walkTargetX
                var targetY = current.walkTargetY

                val speed = 7.2f * activeSpeedMultiplier
                if (hypot(joystickX, joystickY) > 0.12f) {
                    targetX = null
                    targetY = null
                    px = (px + joystickX * speed).coerceIn(70f, WORLD_WIDTH - 70f)
                    py = (py + joystickY * speed).coerceIn(70f, WORLD_HEIGHT - 70f)
                    angle = atan2(joystickY, joystickX)
                    moving = true
                } else if (targetX != null && targetY != null) {
                    val dx = targetX - px
                    val dy = targetY - py
                    val dist = hypot(dx, dy)
                    if (dist <= speed + 2f) {
                        px = targetX
                        py = targetY
                        targetX = null
                        targetY = null
                    } else {
                        px = (px + (dx / dist) * speed).coerceIn(70f, WORLD_WIDTH - 70f)
                        py = (py + (dy / dist) * speed).coerceIn(70f, WORLD_HEIGHT - 70f)
                        angle = atan2(dy, dx)
                        moving = true
                    }
                }

                // Auto-save world coordinates every ~4 seconds if player moved noticeably
                if (tickCount % 120L == 0L && hypot(px - lastSavedX, py - lastSavedY) > 25f) {
                    lastSavedX = px
                    lastSavedY = py
                    launch {
                        repository.saveWorldPosition(currentUserId, px, py)
                    }
                }

                val updatedNpcs = current.npcs.mapIndexed { idx, npc ->
                    val phase = tickCount * 0.03f + idx * 1.4f
                    npc.copy(
                        x = npc.homeX + cos(phase) * 28f,
                        y = npc.homeY + sin(phase * 0.8f) * 22f
                    )
                }

                val nowMs = System.currentTimeMillis()
                val nearbyZone = WorldDefaults.zones.firstOrNull { zone ->
                    hypot(px - zone.centerX, py - zone.centerY) <= zone.radius
                }
                val nearbyNpc = updatedNpcs.minByOrNull { npc ->
                    hypot(px - npc.x, py - npc.y)
                }?.takeIf { hypot(px - it.x, py - it.y) <= 95f }

                val nearbyScrap = current.scrapNodes
                    .filter { it.cooldownUntilMs <= nowMs }
                    .minByOrNull { node -> hypot(px - node.x, py - node.y) }
                    ?.takeIf { hypot(px - it.x, py - it.y) <= 85f }

                val nearbySecret = LifeAndMissionsCatalog.secretMissions
                    .filter { it.id !in completedMissionIds }
                    .minByOrNull { m -> hypot(px - m.beaconX, py - m.beaconY) }
                    ?.takeIf { hypot(px - it.beaconX, py - it.beaconY) <= 90f }

                _worldState.value = current.copy(
                    playerX = px,
                    playerY = py,
                    facingAngle = angle,
                    isMoving = moving,
                    walkPhase = if (moving) (current.walkPhase + 0.35f) else 0f,
                    walkTargetX = targetX,
                    walkTargetY = targetY,
                    npcs = updatedNpcs,
                    nearbyZone = nearbyZone,
                    nearbyNpc = nearbyNpc,
                    nearbyScrap = nearbyScrap,
                    nearbySecretMission = nearbySecret
                )
            }
        }
    }

    private fun startEconomyAndRentLoop() {
        viewModelScope.launch {
            while (isActive) {
                delay(20_000L)
                // Fluctuate raw supply prices
                val next = GameCatalog.rawMaterials.associate { item ->
                    val factor = 0.82f + Random.nextFloat() * 0.36f
                    item.id to factor
                }
                _marketMultipliers.value = next

                // Accrue passive property rent from owned houses/properties
                val profile = (profileState.value as? UiState.Success)?.data
                if (profile != null && profile.ownedProperties.isNotEmpty()) {
                    val rentPerTick = LifeAndMissionsCatalog.properties
                        .filter { it.id in profile.ownedProperties }
                        .sumOf { it.passiveCoinsPerTick.toLong() }
                    if (rentPerTick > 0L) {
                        _accruedRent.value = (_accruedRent.value + rentPerTick).coerceAtMost(100_000L)
                    }
                }
            }
        }
    }

    fun updateJoystick(dx: Float, dy: Float) {
        joystickX = dx.coerceIn(-1f, 1f)
        joystickY = dy.coerceIn(-1f, 1f)
    }

    fun walkToPoint(worldX: Float, worldY: Float) {
        _worldState.value = _worldState.value.copy(
            walkTargetX = worldX.coerceIn(70f, WORLD_WIDTH - 70f),
            walkTargetY = worldY.coerceIn(70f, WORLD_HEIGHT - 70f)
        )
    }

    fun jumpToZone(zoneType: ZoneType) {
        val zone = WorldDefaults.zones.firstOrNull { it.type == zoneType } ?: return
        walkToPoint(zone.centerX, zone.centerY)
    }

    fun walkToCoordinates(x: Float, y: Float) {
        walkToPoint(x, y)
    }

    fun saveGameNow() {
        val current = _worldState.value
        viewModelScope.launch {
            val res = repository.saveWorldPosition(currentUserId, current.playerX, current.playerY)
            if (res.isSuccess) {
                lastSavedX = current.playerX
                lastSavedY = current.playerY
                _events.tryEmit("Game saved! You will resume from here.")
            } else {
                _events.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Save failed")
            }
        }
    }

    fun saveAvatarAppearance(appearance: AvatarAppearance) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveAvatarAppearance(currentUserId, appearance)
            _isBusy.value = false
            if (res.isSuccess) {
                _events.tryEmit("Cartoon character style saved!")
            } else {
                _events.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to save look")
            }
        }
    }

    fun buyVehicle(vehicle: VehicleSpec) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.buyVehicle(currentUserId, vehicle)
            _isBusy.value = false
            if (res.isSuccess) {
                _events.tryEmit("Bought ${vehicle.nameEn}! Now driving.")
            } else {
                _events.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Purchase failed")
            }
        }
    }

    fun setActiveVehicle(vehicleId: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.setActiveVehicle(currentUserId, vehicleId)
            _isBusy.value = false
            if (res.isSuccess) {
                _events.tryEmit(if (vehicleId.isBlank()) "Parked vehicle (walking)" else "Equipped vehicle!")
            } else {
                _events.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Failed to equip")
            }
        }
    }

    fun buyProperty(property: PropertySpec) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.buyProperty(currentUserId, property)
            _isBusy.value = false
            if (res.isSuccess) {
                _events.tryEmit("Purchased ${property.nameEn}!")
            } else {
                _events.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Purchase failed")
            }
        }
    }

    fun setHomeProperty(propertyId: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.setHomeProperty(currentUserId, propertyId)
            _isBusy.value = false
            if (res.isSuccess) {
                _events.tryEmit("Home updated!")
            }
        }
    }

    fun collectPropertyRent() {
        val rent = _accruedRent.value
        if (rent <= 0L || _isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addBonusCoinsAndXp(currentUserId, rent, xpGain = 15L)
            _isBusy.value = false
            if (res.isSuccess) {
                _accruedRent.value = 0L
                _events.tryEmit("Collected +$rent coins in property rent!")
            } else {
                _events.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Rent collection failed")
            }
        }
    }

    fun canClaimSecretMission(mission: SecretMissionSpec): Boolean {
        val profile = (profileState.value as? UiState.Success)?.data ?: return false
        if (mission.id in profile.completedMissions) return false
        val inv = inventory.value
        return when (mission.id) {
            "secret_scrap_vault" -> true
            "secret_ghost_relay" -> (inv["logic_pcb"] ?: 0) >= 1
            "secret_highway_deal" -> profile.ownedVehicles.isNotEmpty()
            "secret_mogul_key" -> profile.ownedProperties.isNotEmpty() &&
                ((inv["smart_inverter"] ?: 0) >= 1 || (inv["gaming_pc"] ?: 0) >= 1)
            else -> true
        }
    }

    fun claimSecretMission(mission: SecretMissionSpec) {
        if (_isBusy.value) return
        if (!canClaimSecretMission(mission)) {
            _events.tryEmit("Requirement not met yet — check the clue!")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.completeSecretMission(currentUserId, mission)
            _isBusy.value = false
            if (res.isSuccess) {
                _events.tryEmit("Secret Mission Complete! +${mission.rewardCoins} coins, +${mission.rewardXp} XP")
            } else {
                _events.tryEmit(res.exceptionOrNull()?.localizedMessage ?: "Mission claim failed")
            }
        }
    }

    fun refreshCustomerOrders(tier: Int = lastSyncedTier) {
        val eligible = GameCatalog.craftables.filter { it.requiredTier <= tier }
        val clients = listOf(
            "Lahore Cyber Cafe" to "لاہور سائبر کیفے",
            "Karachi Studio Hub" to "کراچی اسٹوڈیو ہب",
            "Islamabad AI Lab" to "اسلام آباد AI لیب",
            "Pixel Esports Team" to "پکسل ای اسپورٹس",
            "Solar Grid Co." to "سولر گرڈ کمپنی",
            "Apex Render Farm" to "ایپکس رینڈر فارم"
        )
        val generated = (0 until 4).map { index ->
            val item = eligible.random()
            val qty = if (item.category == ItemCategory.COMPONENT) Random.nextInt(1, 4) else 1
            val bonus = Random.nextInt(15, 39)
            val client = clients[(index + Random.nextInt(clients.size)) % clients.size]
            CustomerOrder(
                id = "order_${System.currentTimeMillis()}_$index",
                clientEn = client.first,
                clientUr = client.second,
                itemId = item.id,
                quantity = qty,
                bonusPercent = bonus
            )
        }
        _customerOrders.value = generated
    }

    fun scavengeNode(node: ScrapNode) {
        val now = System.currentTimeMillis()
        if (node.cooldownUntilMs > now || _isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.grantScavengeReward(
                userId = currentUserId,
                itemId = node.rewardItemId,
                quantity = node.rewardQty,
                xpGain = 12L
            )
            _isBusy.value = false
            if (result.isSuccess) {
                val updatedNodes = _worldState.value.scrapNodes.map {
                    if (it.id == node.id) it.copy(cooldownUntilMs = System.currentTimeMillis() + 20_000L)
                    else it
                }
                _worldState.value = _worldState.value.copy(scrapNodes = updatedNodes)
                val itemName = GameCatalog.byId[node.rewardItemId]?.nameEn ?: node.rewardItemId
                _events.tryEmit("+${node.rewardQty} $itemName salvaged!")
            } else {
                _events.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Salvage failed")
            }
        }
    }

    fun buyRawMaterial(item: CatalogItem, quantity: Int) {
        if (_isBusy.value || quantity <= 0) return
        val mult = _marketMultipliers.value[item.id] ?: 1.0f
        val unitPrice = (item.baseBuyPrice * mult).toInt().coerceAtLeast(8)
        val totalCost = unitPrice.toLong() * quantity.toLong()
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.buyRawMaterial(currentUserId, item.id, quantity, totalCost)
            _isBusy.value = false
            if (result.isSuccess) {
                _events.tryEmit("Bought ${quantity}x ${item.nameEn} for $totalCost")
            } else {
                _events.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Purchase failed")
            }
        }
    }

    fun startCrafting(item: CatalogItem) {
        if (_craftingJob.value != null || _isBusy.value) return
        val inv = inventory.value
        val canCraft = item.recipe.all { (inv[it.itemId] ?: 0) >= it.quantity }
        if (!canCraft) {
            _events.tryEmit("Missing required ingredients")
            return
        }

        val now = System.currentTimeMillis()
        val tierBonusFactor = (1.0f - (lastSyncedTier - 1) * 0.1f).coerceAtLeast(0.55f)
        val duration = (item.craftDurationMs * tierBonusFactor).toLong().coerceAtLeast(900L)
        val job = CraftingJob(item = item, startedAtMs = now, endsAtMs = now + duration)
        _craftingJob.value = job
        _craftingProgress.value = 0f

        viewModelScope.launch {
            while (isActive) {
                val elapsed = System.currentTimeMillis() - job.startedAtMs
                val progress = (elapsed.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                _craftingProgress.value = progress
                if (progress >= 1f) break
                delay(50L)
            }
            val result = repository.craftItem(currentUserId, item)
            _craftingJob.value = null
            _craftingProgress.value = 0f
            if (result.isSuccess) {
                _events.tryEmit("Crafted 1x ${item.nameEn} (+${item.xpReward} XP)")
            } else {
                _events.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Crafting failed")
            }
        }
    }

    fun sellToNpc(npc: NpcBuyer) {
        if (_isBusy.value) return
        val item = GameCatalog.byId[npc.wantedItemId] ?: return
        val payout = ((item.baseSellPrice * npc.wantedQty) * (1f + npc.bonusPercent / 100f)).toLong()
        val xpGain = (item.xpReward * npc.wantedQty).toLong()

        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.sellToCustomer(
                userId = currentUserId,
                itemId = item.id,
                quantity = npc.wantedQty,
                payoutCoins = payout,
                xpGain = xpGain
            )
            _isBusy.value = false
            if (result.isSuccess) {
                val eligible = GameCatalog.craftables.filter { it.requiredTier <= lastSyncedTier }
                val nextWanted = eligible.random()
                val updatedNpcs = _worldState.value.npcs.map {
                    if (it.id == npc.id) {
                        it.copy(
                            wantedItemId = nextWanted.id,
                            wantedQty = 1,
                            bonusPercent = Random.nextInt(18, 36)
                        )
                    } else it
                }
                _worldState.value = _worldState.value.copy(npcs = updatedNpcs)
                _events.tryEmit("Sold to ${npc.nameEn} for +$payout coins!")
            } else {
                _events.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Sale failed")
            }
        }
    }

    fun fulfillCustomerOrder(order: CustomerOrder) {
        if (_isBusy.value) return
        val item = GameCatalog.byId[order.itemId] ?: return
        val payout = ((item.baseSellPrice * order.quantity) * (1f + order.bonusPercent / 100f)).toLong()
        val xpGain = (item.xpReward * order.quantity).toLong()

        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.sellToCustomer(
                userId = currentUserId,
                itemId = item.id,
                quantity = order.quantity,
                payoutCoins = payout,
                xpGain = xpGain
            )
            _isBusy.value = false
            if (result.isSuccess) {
                _customerOrders.value = _customerOrders.value.filterNot { it.id == order.id }
                if (_customerOrders.value.size < 2) {
                    refreshCustomerOrders()
                }
                _events.tryEmit("Delivered ${order.quantity}x ${item.nameEn} (+$payout coins)")
            } else {
                _events.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Delivery failed")
            }
        }
    }

    fun quickSellFromInventory(item: CatalogItem) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.sellToCustomer(
                userId = currentUserId,
                itemId = item.id,
                quantity = 1,
                payoutCoins = item.baseSellPrice.toLong(),
                xpGain = (item.xpReward / 2).coerceAtLeast(5).toLong()
            )
            _isBusy.value = false
            if (result.isSuccess) {
                _events.tryEmit("Sold 1x ${item.nameEn} for +${item.baseSellPrice} coins")
            } else {
                _events.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Sale failed")
            }
        }
    }

    fun upgradeWorkshop() {
        val currentState = profileState.value as? UiState.Success ?: return
        val currentTier = currentState.data.workshopTier.toInt()
        if (currentTier >= 5 || _isBusy.value) return
        val cost = GameCatalog.tierUpgradeCost(currentTier).toLong()

        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.upgradeWorkshop(currentUserId, currentTier + 1, cost)
            _isBusy.value = false
            if (result.isSuccess) {
                _events.tryEmit("Workshop upgraded to Tier ${currentTier + 1}!")
            } else {
                _events.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Upgrade failed")
            }
        }
    }

    fun listOnGlobalMarket(item: CatalogItem, quantity: Int, askingPrice: Long) {
        if (_isBusy.value) return
        val profile = (profileState.value as? UiState.Success)?.data
        val sellerName = profile?.displayName ?: defaultDisplayName

        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createMarketListing(
                userId = currentUserId,
                sellerName = sellerName,
                item = item,
                quantity = quantity,
                askingPrice = askingPrice
            )
            _isBusy.value = false
            if (result.isSuccess) {
                _events.tryEmit("Listed ${quantity}x ${item.nameEn} on Global Exchange")
            } else {
                _events.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Listing failed")
            }
        }
    }

    fun buyGlobalListing(listing: MarketListing) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.buyMarketListing(currentUserId, listing)
            _isBusy.value = false
            if (result.isSuccess) {
                _events.tryEmit("Purchased ${listing.quantity}x ${listing.itemName}")
            } else {
                _events.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Purchase failed")
            }
        }
    }

    fun claimListingPayout(listing: MarketListing) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.claimSoldListingPayout(currentUserId, listing)
            _isBusy.value = false
            if (result.isSuccess) {
                _events.tryEmit("Claimed +${listing.price} coins!")
            } else {
                _events.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Claim failed")
            }
        }
    }

    fun cancelListing(listing: MarketListing) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.cancelMarketListing(currentUserId, listing)
            _isBusy.value = false
            if (result.isSuccess) {
                _events.tryEmit("Listing cancelled & stock restored")
            } else {
                _events.tryEmit(result.exceptionOrNull()?.localizedMessage ?: "Cancel failed")
            }
        }
    }

    companion object {
        private const val TAG = "GameViewModel"

        fun provideFactory(
            repository: GameRepository,
            currentUserId: String,
            defaultDisplayName: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                GameViewModel(repository, currentUserId, defaultDisplayName)
            }
        }
    }
}
