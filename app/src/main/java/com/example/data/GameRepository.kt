package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AvatarAppearance
import com.example.model.CatalogItem
import com.example.model.GameCatalog
import com.example.model.InventoryEntry
import com.example.model.ListingStatus
import com.example.model.MarketListing
import com.example.model.PlayerProfile
import com.example.model.PropertySpec
import com.example.model.SecretMissionSpec
import com.example.model.WORLD_HEIGHT
import com.example.model.WORLD_WIDTH
import com.example.model.VehicleSpec
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observePlayerProfile(userId: String): Flow<PlayerProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            PlayerProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeInventory(userId: String): Flow<Map<String, Int>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$userId/inventory"
        emitAll(
            db.collection("users").document(userId).collection("inventory")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        InventoryEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).associate { entry ->
                        val key = entry.itemId.ifBlank { entry.id }
                        key to entry.quantity.toInt().coerceAtLeast(0)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeOpenMarketListings(): Flow<List<MarketListing>> = flow {
        val uid = requireUserId()
        val path = "market_listings"
        emitAll(
            db.collection("market_listings")
                .whereEqualTo("status", ListingStatus.OPEN.name)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        MarketListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyMarketListings(userId: String): Flow<List<MarketListing>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "market_listings"
        emitAll(
            db.collection("market_listings")
                .whereEqualTo("sellerId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        MarketListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensurePlayerInitialized(userId: String, rawDisplayName: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val userDoc = db.collection("users").document(uid)
            val snap = userDoc.get().await()
            if (!snap.exists()) {
                val safeName = rawDisplayName.trim().ifBlank { "Builder" }.take(40)
                val batch = db.batch()
                batch.set(
                    userDoc,
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "coins" to 550L,
                        "xp" to 0L,
                        "level" to 1L,
                        "workshopTier" to 1L,
                        "totalSold" to 0L,
                        "totalEarned" to 0L,
                        "playerX" to 800.0,
                        "playerY" to 660.0,
                        "ownedVehicles" to emptyList<String>(),
                        "activeVehicle" to "",
                        "ownedProperties" to emptyList<String>(),
                        "homeProperty" to "",
                        "completedMissions" to emptyList<String>(),
                        "avatarSkin" to 1L,
                        "avatarHair" to 0L,
                        "avatarHairColor" to 0L,
                        "avatarOutfit" to 0L,
                        "avatarOutfitColor" to 0L,
                        "avatarAccessory" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val starterParts = mapOf(
                    "copper_coil" to 4L,
                    "capacitor_pack" to 4L,
                    "silicon_wafer" to 2L,
                    "aluminum_shell" to 2L
                )
                starterParts.forEach { (itemId, qty) ->
                    val invRef = userDoc.collection("inventory").document(itemId)
                    batch.set(
                        invRef,
                        mapOf(
                            "itemId" to itemId,
                            "quantity" to qty,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveWorldPosition(userId: String, x: Float, y: Float): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val clampedX = x.toDouble().coerceIn(0.0, WORLD_WIDTH.toDouble())
            val clampedY = y.toDouble().coerceIn(0.0, WORLD_HEIGHT.toDouble())
            db.collection("users").document(uid).update(
                mapOf(
                    "playerX" to clampedX,
                    "playerY" to clampedY,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAvatarAppearance(userId: String, appearance: AvatarAppearance): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "avatarSkin" to appearance.skinIndex.toLong().coerceIn(0L, 10L),
                    "avatarHair" to appearance.hairIndex.toLong().coerceIn(0L, 10L),
                    "avatarHairColor" to appearance.hairColorIndex.toLong().coerceIn(0L, 10L),
                    "avatarOutfit" to appearance.outfitIndex.toLong().coerceIn(0L, 10L),
                    "avatarOutfitColor" to appearance.outfitColorIndex.toLong().coerceIn(0L, 10L),
                    "avatarAccessory" to appearance.accessoryIndex.toLong().coerceIn(0L, 10L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun buyVehicle(userId: String, vehicle: VehicleSpec): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val userRef = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val coins = snap.getLong("coins") ?: 0L
                @Suppress("UNCHECKED_CAST")
                val owned = (snap.get("ownedVehicles") as? List<String>) ?: emptyList()
                if (vehicle.id in owned) throw IllegalStateException("Already owned")
                if (coins < vehicle.price) throw IllegalStateException("Not enough coins")
                val updatedOwned = (owned + vehicle.id).take(12)
                tx.update(
                    userRef,
                    mapOf(
                        "coins" to (coins - vehicle.price),
                        "ownedVehicles" to updatedOwned,
                        "activeVehicle" to vehicle.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setActiveVehicle(userId: String, vehicleId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "activeVehicle" to vehicleId.take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun buyProperty(userId: String, property: PropertySpec): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val userRef = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val coins = snap.getLong("coins") ?: 0L
                @Suppress("UNCHECKED_CAST")
                val owned = (snap.get("ownedProperties") as? List<String>) ?: emptyList()
                if (property.id in owned) throw IllegalStateException("Property already owned")
                if (coins < property.price) throw IllegalStateException("Not enough coins")
                val updatedOwned = (owned + property.id).take(12)
                tx.update(
                    userRef,
                    mapOf(
                        "coins" to (coins - property.price),
                        "ownedProperties" to updatedOwned,
                        "homeProperty" to property.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setHomeProperty(userId: String, propertyId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).update(
                mapOf(
                    "homeProperty" to propertyId.take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addBonusCoinsAndXp(
        userId: String,
        coinsGain: Long,
        xpGain: Long
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val userRef = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val coins = snap.getLong("coins") ?: 0L
                val xp = snap.getLong("xp") ?: 0L
                val newXp = xp + xpGain
                tx.update(
                    userRef,
                    mapOf(
                        "coins" to (coins + coinsGain),
                        "xp" to newXp,
                        "level" to GameCatalog.levelForXp(newXp),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeSecretMission(
        userId: String,
        mission: SecretMissionSpec
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val userRef = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                @Suppress("UNCHECKED_CAST")
                val completed = (snap.get("completedMissions") as? List<String>) ?: emptyList()
                if (mission.id in completed) return@runTransaction
                val coins = snap.getLong("coins") ?: 0L
                val xp = snap.getLong("xp") ?: 0L
                val newXp = xp + mission.rewardXp
                tx.update(
                    userRef,
                    mapOf(
                        "coins" to (coins + mission.rewardCoins),
                        "xp" to newXp,
                        "level" to GameCatalog.levelForXp(newXp),
                        "completedMissions" to (completed + mission.id).take(20),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun buyRawMaterial(
        userId: String,
        itemId: String,
        quantity: Int,
        totalCost: Long
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(quantity in 1..999) { "Invalid quantity" }
            require(totalCost >= 0L) { "Invalid cost" }

            val userRef = db.collection("users").document(uid)
            val invRef = userRef.collection("inventory").document(itemId)

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val currentCoins = userSnap.getLong("coins") ?: 0L
                if (currentCoins < totalCost) {
                    throw IllegalStateException("Insufficient coins")
                }
                val invSnap = tx.get(invRef)
                val currentQty = invSnap.getLong("quantity") ?: 0L

                tx.update(
                    userRef,
                    mapOf(
                        "coins" to (currentCoins - totalCost),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (invSnap.exists()) {
                    tx.update(
                        invRef,
                        mapOf(
                            "quantity" to (currentQty + quantity).coerceAtMost(99999L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        invRef,
                        mapOf(
                            "itemId" to itemId,
                            "quantity" to quantity.toLong(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun grantScavengeReward(
        userId: String,
        itemId: String,
        quantity: Int,
        xpGain: Long
    ): Result<Unit> {
        val path = "users/$userId/inventory/$itemId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(quantity in 1..10) { "Invalid salvage quantity" }

            val userRef = db.collection("users").document(uid)
            val invRef = userRef.collection("inventory").document(itemId)

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val currentXp = userSnap.getLong("xp") ?: 0L
                val newXp = currentXp + xpGain
                val newLevel = GameCatalog.levelForXp(newXp)
                val invSnap = tx.get(invRef)
                val currentQty = invSnap.getLong("quantity") ?: 0L

                tx.update(
                    userRef,
                    mapOf(
                        "xp" to newXp,
                        "level" to newLevel,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (invSnap.exists()) {
                    tx.update(
                        invRef,
                        mapOf(
                            "quantity" to (currentQty + quantity).coerceAtMost(99999L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        invRef,
                        mapOf(
                            "itemId" to itemId,
                            "quantity" to quantity.toLong(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun craftItem(userId: String, item: CatalogItem): Result<Unit> {
        val path = "users/$userId/inventory/${item.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(item.recipe.isNotEmpty()) { "Item has no crafting recipe" }

            val userRef = db.collection("users").document(uid)
            val outputRef = userRef.collection("inventory").document(item.id)

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val currentTier = (userSnap.getLong("workshopTier") ?: 1L).toInt()
                if (currentTier < item.requiredTier) {
                    throw IllegalStateException("Workshop Tier ${item.requiredTier} required")
                }

                val ingredientSnaps = item.recipe.map { cost ->
                    cost to tx.get(userRef.collection("inventory").document(cost.itemId))
                }
                val outputSnap = tx.get(outputRef)

                for ((cost, snap) in ingredientSnaps) {
                    val have = snap.getLong("quantity") ?: 0L
                    if (have < cost.quantity) {
                        throw IllegalStateException("Missing ${cost.itemId}")
                    }
                }

                for ((cost, snap) in ingredientSnaps) {
                    val have = snap.getLong("quantity") ?: 0L
                    tx.update(
                        snap.reference,
                        mapOf(
                            "quantity" to (have - cost.quantity).coerceAtLeast(0L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val currentOut = outputSnap.getLong("quantity") ?: 0L
                if (outputSnap.exists()) {
                    tx.update(
                        outputRef,
                        mapOf(
                            "quantity" to (currentOut + 1L).coerceAtMost(99999L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        outputRef,
                        mapOf(
                            "itemId" to item.id,
                            "quantity" to 1L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val currentXp = userSnap.getLong("xp") ?: 0L
                val newXp = currentXp + item.xpReward.toLong()
                tx.update(
                    userRef,
                    mapOf(
                        "xp" to newXp,
                        "level" to GameCatalog.levelForXp(newXp),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sellToCustomer(
        userId: String,
        itemId: String,
        quantity: Int,
        payoutCoins: Long,
        xpGain: Long
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(quantity in 1..999)
            require(payoutCoins >= 1L)

            val userRef = db.collection("users").document(uid)
            val invRef = userRef.collection("inventory").document(itemId)

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val invSnap = tx.get(invRef)
                val have = invSnap.getLong("quantity") ?: 0L
                if (have < quantity) {
                    throw IllegalStateException("Not enough stock to sell")
                }

                val coins = userSnap.getLong("coins") ?: 0L
                val xp = userSnap.getLong("xp") ?: 0L
                val sold = userSnap.getLong("totalSold") ?: 0L
                val earned = userSnap.getLong("totalEarned") ?: 0L
                val newXp = xp + xpGain

                tx.update(
                    invRef,
                    mapOf(
                        "quantity" to (have - quantity).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "coins" to (coins + payoutCoins),
                        "xp" to newXp,
                        "level" to GameCatalog.levelForXp(newXp),
                        "totalSold" to (sold + quantity.toLong()),
                        "totalEarned" to (earned + payoutCoins),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upgradeWorkshop(userId: String, nextTier: Int, cost: Long): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(nextTier in 2..5)
            val userRef = db.collection("users").document(uid)
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val coins = snap.getLong("coins") ?: 0L
                val currentTier = (snap.getLong("workshopTier") ?: 1L).toInt()
                if (currentTier >= nextTier) return@runTransaction
                if (coins < cost) throw IllegalStateException("Not enough coins")
                tx.update(
                    userRef,
                    mapOf(
                        "coins" to (coins - cost),
                        "workshopTier" to nextTier.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createMarketListing(
        userId: String,
        sellerName: String,
        item: CatalogItem,
        quantity: Int,
        askingPrice: Long
    ): Result<Unit> {
        var path = "market_listings"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(quantity in 1..999)
            require(askingPrice in 1L..10_000_000L)

            val userRef = db.collection("users").document(uid)
            val invRef = userRef.collection("inventory").document(item.id)
            val listingRef = db.collection("market_listings").document()
            path = listingRef.path
            val safeSellerName = sellerName.trim().ifBlank { "Builder" }.take(50)

            db.runTransaction { tx ->
                val invSnap = tx.get(invRef)
                val have = invSnap.getLong("quantity") ?: 0L
                if (have < quantity) throw IllegalStateException("Insufficient stock")

                tx.update(
                    invRef,
                    mapOf(
                        "quantity" to (have - quantity),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    listingRef,
                    mapOf(
                        "sellerId" to uid,
                        "sellerName" to safeSellerName,
                        "itemId" to item.id,
                        "itemName" to item.nameEn.take(80),
                        "quantity" to quantity.toLong(),
                        "price" to askingPrice,
                        "status" to ListingStatus.OPEN.name,
                        "payoutClaimed" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun buyMarketListing(userId: String, listing: MarketListing): Result<Unit> {
        val path = "market_listings/${listing.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(listing.id.isNotBlank())
            require(listing.sellerId != uid) { "Cannot buy your own listing" }

            val userRef = db.collection("users").document(uid)
            val invRef = userRef.collection("inventory").document(listing.itemId)
            val listingRef = db.collection("market_listings").document(listing.id)

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val listingSnap = tx.get(listingRef)
                val invSnap = tx.get(invRef)

                val status = listingSnap.getString("status")
                if (status != ListingStatus.OPEN.name) {
                    throw IllegalStateException("Listing is no longer available")
                }
                val price = listingSnap.getLong("price") ?: listing.price
                val qty = listingSnap.getLong("quantity") ?: listing.quantity
                val coins = userSnap.getLong("coins") ?: 0L
                if (coins < price) {
                    throw IllegalStateException("Not enough coins")
                }

                tx.update(
                    listingRef,
                    mapOf(
                        "status" to ListingStatus.SOLD.name,
                        "buyerId" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "coins" to (coins - price),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val currentQty = invSnap.getLong("quantity") ?: 0L
                if (invSnap.exists()) {
                    tx.update(
                        invRef,
                        mapOf(
                            "quantity" to (currentQty + qty).coerceAtMost(99999L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        invRef,
                        mapOf(
                            "itemId" to listing.itemId,
                            "quantity" to qty,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun claimSoldListingPayout(userId: String, listing: MarketListing): Result<Unit> {
        val path = "market_listings/${listing.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(listing.id.isNotBlank())

            val userRef = db.collection("users").document(uid)
            val listingRef = db.collection("market_listings").document(listing.id)

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val listingSnap = tx.get(listingRef)
                if (listingSnap.getString("status") != ListingStatus.SOLD.name ||
                    listingSnap.getBoolean("payoutClaimed") == true
                ) {
                    throw IllegalStateException("Payout already claimed or not sold")
                }
                val coins = userSnap.getLong("coins") ?: 0L
                val sold = userSnap.getLong("totalSold") ?: 0L
                val earned = userSnap.getLong("totalEarned") ?: 0L
                val price = listingSnap.getLong("price") ?: listing.price
                val qty = listingSnap.getLong("quantity") ?: listing.quantity

                tx.update(
                    listingRef,
                    mapOf(
                        "payoutClaimed" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "coins" to (coins + price),
                        "totalSold" to (sold + qty),
                        "totalEarned" to (earned + price),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelMarketListing(userId: String, listing: MarketListing): Result<Unit> {
        val path = "market_listings/${listing.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(listing.id.isNotBlank())

            val userRef = db.collection("users").document(uid)
            val invRef = userRef.collection("inventory").document(listing.itemId)
            val listingRef = db.collection("market_listings").document(listing.id)

            db.runTransaction { tx ->
                val listingSnap = tx.get(listingRef)
                if (listingSnap.getString("status") != ListingStatus.OPEN.name) {
                    throw IllegalStateException("Only open listings can be cancelled")
                }
                val invSnap = tx.get(invRef)
                val qty = listingSnap.getLong("quantity") ?: listing.quantity
                val currentQty = invSnap.getLong("quantity") ?: 0L

                tx.delete(listingRef)
                if (invSnap.exists()) {
                    tx.update(
                        invRef,
                        mapOf(
                            "quantity" to (currentQty + qty).coerceAtMost(99999L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        invRef,
                        mapOf(
                            "itemId" to listing.itemId,
                            "quantity" to qty,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
