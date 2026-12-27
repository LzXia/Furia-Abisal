package com.example.data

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
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para sincronizar.")
    }

    private fun sanitizeName(raw: String?): String {
        val cleaned = (raw ?: "Cazador").trim().ifEmpty { "Cazador" }
        return cleaned.take(30)
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeLeaderboard(currentUserId: String): Flow<List<LeaderboardEntry>> = flow {
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereEqualTo("seasonId", "s1")
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.highScore }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == currentUserId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeOnlineHunters(currentUserId: String, roomId: String = "reef_global"): Flow<List<OnlineHunter>> = flow {
        val path = "online_hunters"
        emitAll(
            db.collection("online_hunters")
                .whereEqualTo("roomId", roomId)
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        OnlineHunter::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == currentUserId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCustomMaps(currentUserId: String): Flow<List<CustomMapRecord>> = flow {
        val path = "custom_maps"
        emitAll(
            db.collection("custom_maps")
                .limit(40)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomMapRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == currentUserId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeOnlineRooms(currentUserId: String): Flow<List<OnlineRoomRecord>> = flow {
        val path = "online_rooms"
        emitAll(
            db.collection("online_rooms")
                .limit(30)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        OnlineRoomRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == currentUserId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createCustomMap(
        name: String,
        themePreset: String,
        cityDensity: String,
        goldMultiplier: Double,
        dangerBoost: Double,
        creatorName: String
    ): Result<String> {
        val ref = db.collection("custom_maps").document()
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(32).ifBlank { "Mi Mapa" }
            ref.set(
                mapOf(
                    "name" to cleanName,
                    "themePreset" to themePreset,
                    "cityDensity" to cityDensity,
                    "goldMultiplier" to goldMultiplier.coerceIn(1.0, 3.5),
                    "dangerBoost" to dangerBoost.coerceIn(0.8, 1.9),
                    "creatorUid" to uid,
                    "creatorName" to sanitizeName(creatorName),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomMap(mapId: String): Result<Unit> {
        val path = "custom_maps/$mapId"
        return try {
            requireUserId()
            db.collection("custom_maps").document(mapId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createOnlineRoom(
        roomName: String,
        gameMode: String,
        maxPlayers: Long,
        mapId: String,
        hostName: String
    ): Result<String> {
        val ref = db.collection("online_rooms").document()
        return try {
            val uid = requireUserId()
            val cleanName = roomName.trim().take(36).ifBlank { "Sala de ${sanitizeName(hostName)}" }
            ref.set(
                mapOf(
                    "roomName" to cleanName,
                    "gameMode" to gameMode,
                    "maxPlayers" to maxPlayers.coerceIn(2L, 20L),
                    "mapId" to mapId.take(80).ifBlank { "coral_reef" },
                    "hostUserId" to uid,
                    "hostName" to sanitizeName(hostName),
                    "roomStatus" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteOnlineRoom(roomId: String): Result<Unit> {
        val path = "online_rooms/$roomId"
        return try {
            requireUserId()
            db.collection("online_rooms").document(roomId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeMyModeratorRole(userId: String): Flow<ModeratorRecord?> = flow {
        val path = "moderators/$userId"
        emitAll(
            db.collection("moderators").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        ModeratorRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(null)
                }
        )
    }

    fun observeAllModerators(currentUserId: String): Flow<List<ModeratorRecord>> = flow {
        val path = "moderators"
        emitAll(
            db.collection("moderators")
                .limit(40)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ModeratorRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == currentUserId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeModerationActions(currentUserId: String): Flow<List<ModerationActionRecord>> = flow {
        val path = "moderation_actions"
        emitAll(
            db.collection("moderation_actions")
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ModerationActionRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == currentUserId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyModerationActions(userId: String): Flow<List<ModerationActionRecord>> = flow {
        val path = "moderation_actions"
        emitAll(
            db.collection("moderation_actions")
                .whereEqualTo("targetUserId", userId)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ModerationActionRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertModerator(
        modUserId: String,
        playerName: String,
        canBan: Boolean,
        canKick: Boolean,
        canMute: Boolean,
        canWarn: Boolean,
        canCloseRooms: Boolean,
        canManageMaps: Boolean,
        active: Boolean = true
    ): Result<Unit> {
        val path = "moderators/$modUserId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("moderators").document(modUserId.trim())
            val snap = ref.get().await()
            val cleanName = sanitizeName(playerName)
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "playerName" to cleanName,
                        "canBan" to canBan,
                        "canKick" to canKick,
                        "canMute" to canMute,
                        "canWarn" to canWarn,
                        "canCloseRooms" to canCloseRooms,
                        "canManageMaps" to canManageMaps,
                        "active" to active,
                        "grantedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to modUserId.trim(),
                        "playerName" to cleanName,
                        "canBan" to canBan,
                        "canKick" to canKick,
                        "canMute" to canMute,
                        "canWarn" to canWarn,
                        "canCloseRooms" to canCloseRooms,
                        "canManageMaps" to canManageMaps,
                        "active" to active,
                        "grantedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeModerator(modUserId: String): Result<Unit> {
        val path = "moderators/$modUserId"
        return try {
            requireUserId()
            db.collection("moderators").document(modUserId.trim()).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun issueModerationAction(
        actionType: String,
        targetUserId: String,
        targetName: String,
        reason: String,
        actorName: String
    ): Result<Unit> {
        val ref = db.collection("moderation_actions").document()
        return try {
            val uid = requireUserId()
            val cleanReason = reason.trim().take(140).ifBlank { "Reglas del océano" }
            ref.set(
                mapOf(
                    "actionType" to actionType,
                    "targetUserId" to targetUserId.trim().take(128),
                    "targetName" to sanitizeName(targetName),
                    "reason" to cleanReason,
                    "actorUserId" to uid,
                    "actorName" to sanitizeName(actorName),
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun liftModerationAction(actionId: String): Result<Unit> {
        val path = "moderation_actions/$actionId"
        return try {
            requireUserId()
            db.collection("moderation_actions").document(actionId).update(
                mapOf(
                    "status" to "LIFTED",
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

    suspend fun acknowledgeModerationAction(actionId: String): Result<Unit> {
        val path = "moderation_actions/$actionId"
        return try {
            requireUserId()
            db.collection("moderation_actions").document(actionId).update(
                mapOf(
                    "status" to "ACKNOWLEDGED",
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

    fun observeCreatorCodes(creatorUid: String): Flow<List<PromoCodeRecord>> = flow {
        val path = "promo_codes"
        emitAll(
            db.collection("promo_codes")
                .whereEqualTo("creatorUid", creatorUid)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PromoCodeRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == creatorUid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePendingGrants(userId: String): Flow<List<AdminGrant>> = flow {
        val path = "admin_grants"
        emitAll(
            db.collection("admin_grants")
                .whereEqualTo("targetUserId", userId)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AdminGrant::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).filter { it.claimStatus == "PENDING" }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeFriends(userId: String): Flow<List<FriendRequestRecord>> = flow {
        val path = "friend_requests"
        emitAll(
            db.collection("friend_requests")
                .whereArrayContains("users", userId)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FriendRequestRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendFriendRequest(
        fromUserId: String,
        fromName: String,
        toUserId: String,
        toName: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanTarget = toUserId.trim()
        if (cleanTarget.isBlank() || cleanTarget == uid) {
            return Result.failure(IllegalArgumentException("No puedes agregarte a ti mismo."))
        }
        val pair = listOf(uid, cleanTarget).sorted()
        val docId = "${pair[0]}_${pair[1]}"
        val path = "friend_requests/$docId"
        return try {
            check(uid == fromUserId) { "La sesión activa cambió." }
            val ref = db.collection("friend_requests").document(docId)
            val existing = ref.get().await()
            if (existing.exists()) {
                val st = existing.getString("status") ?: "PENDING"
                return if (st == "ACCEPTED") {
                    Result.failure(IllegalStateException("Ya son amigos."))
                } else {
                    Result.failure(IllegalStateException("Ya existe una solicitud pendiente."))
                }
            }
            ref.set(
                mapOf(
                    "users" to pair,
                    "fromUserId" to uid,
                    "fromName" to sanitizeName(fromName),
                    "toUserId" to cleanTarget,
                    "toName" to sanitizeName(toName),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptFriendRequest(requestId: String): Result<Unit> {
        val path = "friend_requests/$requestId"
        return try {
            requireUserId()
            db.collection("friend_requests").document(requestId).update(
                mapOf(
                    "status" to "ACCEPTED",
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

    suspend fun removeFriendRequest(requestId: String): Result<Unit> {
        val path = "friend_requests/$requestId"
        return try {
            requireUserId()
            db.collection("friend_requests").document(requestId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun ensureUserProfile(userId: String, displayNameRaw: String?): Result<UserProfile> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "La sesión activa cambió." }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserProfile(userId = uid, displayName = sanitizeName(displayNameRaw))
                return Result.success(existing)
            }
            val safeName = sanitizeName(displayNameRaw)
            val defaultLevels = mapOf(
                "reef_hunter_bite" to 1L,
                "reef_hunter_speed" to 1L,
                "reef_hunter_boost" to 1L
            )
            val defaultMaps = listOf("coral_reef", "volcanic_bay")
            val payload = mapOf(
                "userId" to uid,
                "displayName" to safeName,
                "coins" to 500L,
                "gems" to 15L,
                "highScore" to 0L,
                "totalKills" to 0L,
                "selectedSharkId" to "reef_hunter",
                "unlockedSharkIds" to listOf("reef_hunter"),
                "sharkLevels" to defaultLevels,
                "selectedMapId" to "coral_reef",
                "unlockedMapIds" to defaultMaps,
                "streakDays" to 0L,
                "lastRewardDay" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(
                UserProfile(
                    docId = uid,
                    userId = uid,
                    displayName = safeName,
                    coins = 500L,
                    gems = 15L,
                    highScore = 0L,
                    totalKills = 0L,
                    selectedSharkId = "reef_hunter",
                    unlockedSharkIds = listOf("reef_hunter"),
                    sharkLevels = defaultLevels,
                    selectedMapId = "coral_reef",
                    unlockedMapIds = defaultMaps,
                    streakDays = 0L,
                    lastRewardDay = 0L
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveUserProgress(
        userId: String,
        displayName: String,
        coins: Long,
        gems: Long,
        highScore: Long,
        totalKills: Long,
        selectedSharkId: String,
        unlockedSharkIds: List<String>,
        sharkLevels: Map<String, Long>,
        selectedMapId: String,
        unlockedMapIds: List<String>,
        streakDays: Long? = null,
        lastRewardDay: Long? = null,
        nameChangesUsed: Long? = null,
        playerTag: String? = null,
        playerRank: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "La sesión activa cambió." }
            val safeUnlocked = unlockedSharkIds.distinct().take(20).ifEmpty { listOf("reef_hunter") }
            val safeMaps = unlockedMapIds.distinct().take(15).ifEmpty { listOf("coral_reef", "volcanic_bay") }
            val safeLevels = sharkLevels.entries.take(35).associate { (k, v) ->
                k.take(40) to v.coerceIn(1L, 10L)
            }
            val payload = mutableMapOf<String, Any>(
                "displayName" to sanitizeName(displayName),
                "coins" to coins.coerceIn(0L, 999_999_999L),
                "gems" to gems.coerceIn(0L, 99_999_999L),
                "highScore" to highScore.coerceIn(0L, 999_999_999L),
                "totalKills" to totalKills.coerceIn(0L, 99_999_999L),
                "selectedSharkId" to selectedSharkId.take(40).ifBlank { "reef_hunter" },
                "unlockedSharkIds" to safeUnlocked,
                "sharkLevels" to safeLevels,
                "selectedMapId" to selectedMapId.take(40).ifBlank { "coral_reef" },
                "unlockedMapIds" to safeMaps,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (streakDays != null) payload["streakDays"] = streakDays.coerceIn(0L, 7L)
            if (lastRewardDay != null) payload["lastRewardDay"] = lastRewardDay.coerceIn(0L, 100_000L)
            if (nameChangesUsed != null) payload["nameChangesUsed"] = nameChangesUsed.coerceIn(0L, 10_000L)
            if (playerTag != null) payload["playerTag"] = playerTag.take(40)
            if (playerRank != null) payload["playerRank"] = playerRank.take(30)
            db.collection("users").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createPromoCode(parsed: ParsedPromoCode, maxUses: Long = 1000L): Result<Unit> {
        val path = "promo_codes/${parsed.codeKey}"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "displayCode" to parsed.displayCode,
                "rewardType" to parsed.rewardType,
                "amount" to parsed.amount,
                "creatorUid" to uid,
                "maxUses" to maxUses.coerceIn(1L, 1_000_000L),
                "activeStatus" to "ACTIVE",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("promo_codes").document(parsed.codeKey).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun redeemPromoCode(userId: String, rawCode: String): Result<Pair<String, Long>> {
        val codeKey = CodeParser.toCodeKey(rawCode)
        val path = "promo_codes/$codeKey"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "La sesión activa cambió." }
            require(codeKey.isNotBlank()) { "Escribe un código válido." }

            val redeemedRef = db.collection("users").document(uid)
                .collection("redeemed_codes").document(codeKey)
            val already = redeemedRef.get().await()
            if (already.exists()) {
                return Result.failure(IllegalStateException("Ya canjeaste este código."))
            }

            val codeDoc = db.collection("promo_codes").document(codeKey).get().await()
            if (!codeDoc.exists()) {
                return Result.failure(IllegalStateException("Código no encontrado o no creado aún."))
            }
            val active = codeDoc.getString("activeStatus") ?: "DISABLED"
            if (active != "ACTIVE") {
                return Result.failure(IllegalStateException("Este código está desactivado."))
            }
            val rewardType = codeDoc.getString("rewardType") ?: "COINS"
            val amount = (codeDoc.getLong("amount") ?: 0L).coerceIn(1L, 50_000_000L)

            // Mark redeemed
            redeemedRef.set(
                mapOf(
                    "codeKey" to codeKey,
                    "rewardType" to rewardType,
                    "amount" to amount,
                    "redeemedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(rewardType to amount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendAdminGrant(
        targetUserId: String,
        targetName: String,
        coins: Long,
        gems: Long
    ): Result<Unit> {
        val docRef = db.collection("admin_grants").document()
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "targetUserId" to targetUserId.trim().take(128),
                "targetName" to targetName.trim().take(40).ifBlank { "Cazador" },
                "coins" to coins.coerceIn(0L, 50_000_000L),
                "gems" to gems.coerceIn(0L, 50_000_000L),
                "creatorUid" to uid,
                "claimStatus" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun markGrantClaimed(grantId: String): Result<Unit> {
        val path = "admin_grants/$grantId"
        return try {
            requireUserId()
            db.collection("admin_grants").document(grantId).update(
                mapOf(
                    "claimStatus" to "CLAIMED",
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

    suspend fun upsertLeaderboardEntry(
        userId: String,
        playerName: String,
        highScore: Long,
        bestKills: Long,
        sharkId: String,
        sharkRarity: String,
        playerTag: String = "",
        playerRank: String = "NOVATO"
    ): Result<Unit> {
        val path = "leaderboard/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "La sesión activa cambió." }
            val docRef = db.collection("leaderboard").document(uid)
            val snap = docRef.get().await()
            val safeName = sanitizeName(playerName)
            val safeScore = highScore.coerceIn(0L, 999_999_999L)
            val safeKills = bestKills.coerceIn(0L, 99_999_999L)
            val safeRarity = if (sharkRarity in VALID_RARITIES) sharkRarity else "COMUN"
            val safeTag = playerTag.take(40)
            val safeRank = playerRank.take(30)
            if (snap.exists()) {
                val prevScore = snap.getLong("highScore") ?: 0L
                val prevKills = snap.getLong("bestKills") ?: 0L
                docRef.update(
                    mapOf(
                        "playerName" to safeName,
                        "highScore" to maxOf(prevScore, safeScore),
                        "bestKills" to maxOf(prevKills, safeKills),
                        "sharkId" to sharkId.take(40).ifBlank { "reef_hunter" },
                        "sharkRarity" to safeRarity,
                        "playerTag" to safeTag,
                        "playerRank" to safeRank,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "seasonId" to "s1",
                        "playerName" to safeName,
                        "highScore" to safeScore,
                        "bestKills" to safeKills,
                        "sharkId" to sharkId.take(40).ifBlank { "reef_hunter" },
                        "sharkRarity" to safeRarity,
                        "playerTag" to safeTag,
                        "playerRank" to safeRank,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertOnlineHunter(
        userId: String,
        playerName: String,
        sharkId: String,
        sharkRarity: String,
        worldX: Double,
        worldY: Double,
        heading: Double,
        score: Long,
        activeState: String,
        roomId: String = "reef_global"
    ): Result<Unit> {
        val path = "online_hunters/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "La sesión activa cambió." }
            val docRef = db.collection("online_hunters").document(uid)
            val snap = docRef.get().await()
            val safeName = sanitizeName(playerName)
            val safeRarity = if (sharkRarity in VALID_RARITIES) sharkRarity else "COMUN"
            val safeState = if (activeState in VALID_STATES) activeState else "LOBBY"
            val safeRoom = roomId.take(64).ifBlank { "reef_global" }
            val safeX = worldX.coerceIn(-1_000_000.0, 1_000_000.0)
            val safeY = worldY.coerceIn(-800.0, 5_000.0)
            val safeHeading = heading.coerceIn(-10.0, 10.0)
            val safeScore = score.coerceIn(0L, 999_999_999L)
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "roomId" to safeRoom,
                        "playerName" to safeName,
                        "sharkId" to sharkId.take(40).ifBlank { "reef_hunter" },
                        "sharkRarity" to safeRarity,
                        "worldX" to safeX,
                        "worldY" to safeY,
                        "heading" to safeHeading,
                        "score" to safeScore,
                        "activeState" to safeState,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "roomId" to safeRoom,
                        "playerName" to safeName,
                        "sharkId" to sharkId.take(40).ifBlank { "reef_hunter" },
                        "sharkRarity" to safeRarity,
                        "worldX" to safeX,
                        "worldY" to safeY,
                        "heading" to safeHeading,
                        "score" to safeScore,
                        "activeState" to safeState,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeOnlineHunter(userId: String): Result<Unit> {
        val path = "online_hunters/$userId"
        return try {
            val uid = auth.currentUser?.uid ?: return Result.success(Unit)
            if (uid != userId) return Result.success(Unit)
            db.collection("online_hunters").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeVoiceStreams(currentUserId: String, roomId: String = "reef_global"): Flow<List<VoiceStreamRecord>> = flow {
        val path = "voice_streams"
        emitAll(
            db.collection("voice_streams")
                .whereEqualTo("roomId", roomId)
                .limit(25)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VoiceStreamRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == currentUserId) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertVoiceStream(
        userId: String,
        roomId: String,
        playerName: String,
        seq: Long,
        audioB64: String,
        micEnabled: Boolean,
        talking: Boolean
    ): Result<Unit> {
        val path = "voice_streams/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "La sesión activa cambió." }
            val safeRoom = roomId.take(64).ifBlank { "reef_global" }
            val safeName = sanitizeName(playerName)
            val safeSeq = seq.coerceIn(0L, 2_000_000_000L)
            val safeAudio = if (audioB64.length <= 16_000) audioB64 else ""
            val docRef = db.collection("voice_streams").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "roomId" to safeRoom,
                        "playerName" to safeName,
                        "seq" to safeSeq,
                        "audioB64" to safeAudio,
                        "micEnabled" to micEnabled,
                        "talking" to talking,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "roomId" to safeRoom,
                        "playerName" to safeName,
                        "seq" to safeSeq,
                        "audioB64" to safeAudio,
                        "micEnabled" to micEnabled,
                        "talking" to talking,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeVoiceStream(userId: String): Result<Unit> {
        val path = "voice_streams/$userId"
        return try {
            val uid = auth.currentUser?.uid ?: return Result.success(Unit)
            if (uid != userId) return Result.success(Unit)
            db.collection("voice_streams").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private companion object {
        val VALID_RARITIES = setOf("COMUN", "RARO", "EPICO", "LEGENDARIO", "MITICO")
        val VALID_STATES = setOf("HUNTING", "LOBBY", "OFFLINE")
    }
}
