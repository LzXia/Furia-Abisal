package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminGrant
import com.example.data.CREATOR_EMAIL
import com.example.data.CodeParser
import com.example.data.CustomMapRecord
import com.example.data.FriendRequestRecord
import com.example.data.GameRepository
import com.example.data.LeaderboardEntry
import com.example.data.ModerationActionRecord
import com.example.data.ModeratorRecord
import com.example.data.OnlineHunter
import com.example.data.OnlineRoomRecord
import com.example.data.PromoCodeRecord
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VoiceStreamRecord
import com.example.game.OceanMapSpec
import com.example.game.OnlineGameMode
import com.example.game.RankCatalog
import com.example.game.SharkCatalog
import com.example.game.SharkSpec
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModel(
    private val repository: GameRepository,
    val currentUserId: String,
    private val userDisplayName: String?,
    private val userEmail: String?,
    private val isEmailVerified: Boolean
) : ViewModel() {

    val isCreator: Boolean =
        isEmailVerified && userEmail?.equals(CREATOR_EMAIL, ignoreCase = true) == true

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _activeRoomId = MutableStateFlow(GLOBAL_ROOM_ID)
    val activeRoomId: StateFlow<String> = _activeRoomId.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            if (profile != null) UiState.Success(profile) else UiState.Loading
        }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Profile observe error", root)
            emit(UiState.Error(root.message ?: "Error al cargar perfil online"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = repository.observeLeaderboard(currentUserId)
        .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Leaderboard observe error", root)
            emit(UiState.Error(root.message ?: "Error al cargar el ranking"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val onlineHuntersState: StateFlow<UiState<List<OnlineHunter>>> = _activeRoomId
        .flatMapLatest { roomId ->
            repository.observeOnlineHunters(currentUserId, roomId)
                .map<List<OnlineHunter>, UiState<List<OnlineHunter>>> { UiState.Success(it) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val root = fsError ?: error
                    Log.w(TAG, "Online hunters observe error", root)
                    emit(UiState.Error(root.message ?: "Error de conexión online"))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val voiceStreamsState: StateFlow<List<VoiceStreamRecord>> = _activeRoomId
        .flatMapLatest { roomId ->
            repository.observeVoiceStreams(currentUserId, roomId)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val customMapsState: StateFlow<List<CustomMapRecord>> = repository.observeCustomMaps(currentUserId)
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val onlineRoomsState: StateFlow<List<OnlineRoomRecord>> = repository.observeOnlineRooms(currentUserId)
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    val activeRoom: StateFlow<OnlineRoomRecord?> = combine(_activeRoomId, onlineRoomsState) { roomId, rooms ->
        if (roomId == GLOBAL_ROOM_ID) null else rooms.firstOrNull { it.docId == roomId }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = null
    )

    val creatorCodesState: StateFlow<List<PromoCodeRecord>> =
        (if (isCreator) repository.observeCreatorCodes(currentUserId) else flowOf(emptyList()))
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )

    val friendsState: StateFlow<List<FriendRequestRecord>> =
        repository.observeFriends(currentUserId)
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )

    val myModeratorRole: StateFlow<ModeratorRecord?> =
        repository.observeMyModeratorRole(currentUserId)
            .catch { emit(null) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = null
            )

    val isModerator: StateFlow<Boolean> = myModeratorRole
        .map { it?.active == true }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = false
        )

    val allModeratorsState: StateFlow<List<ModeratorRecord>> =
        (if (isCreator) repository.observeAllModerators(currentUserId) else flowOf(emptyList()))
            .catch { emit(emptyList()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )

    val moderationActionsState: StateFlow<List<ModerationActionRecord>> =
        myModeratorRole.flatMapLatest { role ->
            if (isCreator || role?.active == true) repository.observeModerationActions(currentUserId)
            else flowOf(emptyList())
        }
            .catch { emit(emptyList()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )

    val myModerationActionsState: StateFlow<List<ModerationActionRecord>> =
        repository.observeMyModerationActions(currentUserId)
            .catch { emit(emptyList()) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )

    private val pendingGrantsFlow: StateFlow<List<AdminGrant>> =
        repository.observePendingGrants(currentUserId)
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = emptyList()
            )

    private val claimedGrantIds = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            val res = repository.ensureUserProfile(currentUserId, userDisplayName)
            res.onSuccess { prof ->
                val shark = SharkCatalog.byId(prof.selectedSharkId)
                val effectiveTag = resolvedTagKey(prof)
                val rankKey = RankCatalog.currentRank(prof.totalKills).key
                repository.upsertLeaderboardEntry(
                    userId = currentUserId,
                    playerName = prof.displayName,
                    highScore = prof.highScore,
                    bestKills = prof.totalKills,
                    sharkId = shark.id,
                    sharkRarity = shark.rarity.key,
                    playerTag = effectiveTag,
                    playerRank = rankKey
                )
                repository.upsertOnlineHunter(
                    userId = currentUserId,
                    playerName = prof.displayName,
                    sharkId = shark.id,
                    sharkRarity = shark.rarity.key,
                    worldX = 1600.0,
                    worldY = 620.0,
                    heading = 0.0,
                    score = 0L,
                    activeState = "LOBBY",
                    roomId = _activeRoomId.value
                )
            }.onFailure {
                _statusMessage.value = "Sin conexión a la nube: revisa tu red."
            }
        }

        // Automatically claim pending DAR_ID gifts sent by the creator!
        viewModelScope.launch {
            pendingGrantsFlow.collect { grants ->
                val prof = (profileState.value as? UiState.Success)?.data ?: return@collect
                val fresh = grants.filter { it.docId.isNotBlank() && it.docId !in claimedGrantIds }
                if (fresh.isEmpty()) return@collect
                var bonusCoins = 0L
                var bonusGems = 0L
                for (g in fresh) {
                    claimedGrantIds.add(g.docId)
                    val mark = repository.markGrantClaimed(g.docId)
                    if (mark.isSuccess) {
                        bonusCoins += g.coins
                        bonusGems += g.gems
                    }
                }
                if (bonusCoins > 0L || bonusGems > 0L) {
                    repository.saveUserProgress(
                        userId = currentUserId,
                        displayName = prof.displayName,
                        coins = prof.coins + bonusCoins,
                        gems = prof.gems + bonusGems,
                        highScore = prof.highScore,
                        totalKills = prof.totalKills,
                        selectedSharkId = prof.selectedSharkId,
                        unlockedSharkIds = prof.unlockedSharkIds,
                        sharkLevels = prof.sharkLevels,
                        selectedMapId = prof.selectedMapId,
                        unlockedMapIds = prof.unlockedMapIds
                    )
                    _statusMessage.value = "¡Regalo del creador: +$bonusCoins monedas y +$bonusGems gemas!"
                }
            }
        }
    }

    fun resolvedTagKey(profile: UserProfile): String {
        val raw = profile.playerTag.trim().uppercase()
        val activeMod = myModeratorRole.value?.active == true
        if (raw.isBlank()) return if (isCreator) "CREADOR" else "FAN"
        if (raw == "CREADOR" && !isCreator) return if (activeMod) "ADMIN" else "FAN"
        if (raw == "ADMIN" && !isCreator && !activeMod) return "FAN"
        return raw
    }

    fun assignOrUpdateModerator(
        targetQuery: String,
        fallbackName: String?,
        canBan: Boolean,
        canKick: Boolean,
        canMute: Boolean,
        canWarn: Boolean,
        canCloseRooms: Boolean,
        canManageMaps: Boolean
    ) {
        if (!isCreator) {
            _statusMessage.value = "Solo el creador puede asignar moderadores."
            return
        }
        val query = targetQuery.trim()
        if (query.isBlank()) {
            _statusMessage.value = "Selecciona o escribe el nombre o ID del jugador."
            return
        }
        val entries = (leaderboardState.value as? UiState.Success)?.data ?: emptyList()
        val matched = entries.firstOrNull {
            it.userId == query || it.playerName.equals(query, ignoreCase = true)
        }
        val modUid = matched?.userId ?: query
        val modName = matched?.playerName ?: (fallbackName?.takeIf { it.isNotBlank() } ?: query)
        if (modUid == currentUserId) {
            _statusMessage.value = "Ya eres el creador supremo."
            return
        }
        viewModelScope.launch {
            repository.upsertModerator(
                modUserId = modUid,
                playerName = modName,
                canBan = canBan,
                canKick = canKick,
                canMute = canMute,
                canWarn = canWarn,
                canCloseRooms = canCloseRooms,
                canManageMaps = canManageMaps,
                active = true
            ).onSuccess {
                _statusMessage.value = "¡Permisos de moderador guardados para $modName!"
            }.onFailure {
                _statusMessage.value = "No se pudo guardar el moderador."
            }
        }
    }

    fun revokeModerator(modUserId: String, name: String) {
        if (!isCreator) return
        viewModelScope.launch {
            repository.removeModerator(modUserId)
                .onSuccess { _statusMessage.value = "$name ya no es moderador." }
                .onFailure { _statusMessage.value = "No se pudo quitar el moderador." }
        }
    }

    fun issueModAction(
        actorProfile: UserProfile,
        actionType: String,
        targetQuery: String,
        reason: String
    ) {
        val role = myModeratorRole.value
        val allowed = isCreator || (role?.active == true && when (actionType) {
            "BAN" -> role.canBan
            "KICK" -> role.canKick
            "MUTE" -> role.canMute
            "WARN" -> role.canWarn
            else -> false
        })
        if (!allowed) {
            _statusMessage.value = "No tienes permiso para usar $actionType."
            return
        }
        val query = targetQuery.trim()
        if (query.isBlank()) {
            _statusMessage.value = "Escribe el nombre o ID del jugador."
            return
        }
        val entries = (leaderboardState.value as? UiState.Success)?.data ?: emptyList()
        val matched = entries.firstOrNull {
            it.userId == query || it.playerName.equals(query, ignoreCase = true)
        }
        val targetUid = matched?.userId ?: query
        val targetName = matched?.playerName ?: query
        if (targetUid == currentUserId) {
            _statusMessage.value = "No puedes sancionarte a ti mismo."
            return
        }
        viewModelScope.launch {
            repository.issueModerationAction(
                actionType = actionType,
                targetUserId = targetUid,
                targetName = targetName,
                reason = reason.ifBlank { "Reglas de Furia Abisal" },
                actorName = actorProfile.displayName
            ).onSuccess {
                _statusMessage.value = "Acción $actionType aplicada a $targetName."
            }.onFailure {
                _statusMessage.value = "No se pudo aplicar la acción."
            }
        }
    }

    fun liftModAction(actionId: String) {
        viewModelScope.launch {
            repository.liftModerationAction(actionId)
                .onSuccess { _statusMessage.value = "Sanción levantada." }
                .onFailure { _statusMessage.value = "No tienes permiso para levantar esta sanción." }
        }
    }

    fun acknowledgeModAction(actionId: String) {
        viewModelScope.launch {
            repository.acknowledgeModerationAction(actionId)
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun todayEpochDay(): Long = System.currentTimeMillis() / 86_400_000L

    fun canClaimDailyReward(profile: UserProfile): Boolean =
        todayEpochDay() > profile.lastRewardDay

    fun nextStreakDay(profile: UserProfile): Int {
        val today = todayEpochDay()
        return when {
            profile.lastRewardDay <= 0L -> 1
            today == profile.lastRewardDay -> profile.streakDays.toInt().coerceIn(1, 7)
            today == profile.lastRewardDay + 1L -> {
                val next = profile.streakDays.toInt() + 1
                if (next > 7) 1 else next
            }
            else -> 1
        }
    }

    fun claimDailyReward(profile: UserProfile, onClaimed: () -> Unit = {}) {
        val today = todayEpochDay()
        if (today <= profile.lastRewardDay) {
            _statusMessage.value = "Ya reclamaste la recompensa de hoy. ¡Vuelve mañana!"
            return
        }
        val day = nextStreakDay(profile)
        val reward = DAILY_REWARDS[(day - 1).coerceIn(0, 6)]
        viewModelScope.launch {
            repository.saveUserProgress(
                userId = currentUserId,
                displayName = profile.displayName,
                coins = profile.coins + reward.coins,
                gems = profile.gems + reward.gems,
                highScore = profile.highScore,
                totalKills = profile.totalKills,
                selectedSharkId = profile.selectedSharkId,
                unlockedSharkIds = profile.unlockedSharkIds,
                sharkLevels = profile.sharkLevels,
                selectedMapId = profile.selectedMapId,
                unlockedMapIds = profile.unlockedMapIds,
                streakDays = day.toLong(),
                lastRewardDay = today
            ).onSuccess {
                val gemText = if (reward.gems > 0L) " y +${reward.gems} gemas" else ""
                _statusMessage.value = "¡Día $day reclamado! +${reward.coins} monedas$gemText"
                onClaimed()
            }.onFailure {
                _statusMessage.value = "No se pudo reclamar la recompensa."
            }
        }
    }

    fun updatePlayerName(profile: UserProfile, rawNewName: String, onSuccess: () -> Unit = {}) {
        val cleanName = rawNewName.trim().take(24)
        if (cleanName.length < 2) {
            _statusMessage.value = "El nombre debe tener al menos 2 caracteres."
            return
        }
        if (cleanName == profile.displayName) {
            _statusMessage.value = "Escribe un nombre diferente al actual."
            return
        }
        val cost = if (profile.nameChangesUsed == 0L) 0L else NAME_CHANGE_GEM_COST
        if (profile.gems < cost) {
            _statusMessage.value = "Necesitas $cost gemas para cambiar tu nombre."
            return
        }
        val nextChanges = profile.nameChangesUsed + 1L
        val tagKey = resolvedTagKey(profile)
        val rankKey = RankCatalog.currentRank(profile.totalKills).key
        val shark = SharkCatalog.byId(profile.selectedSharkId)

        viewModelScope.launch {
            repository.saveUserProgress(
                userId = currentUserId,
                displayName = cleanName,
                coins = profile.coins,
                gems = profile.gems - cost,
                highScore = profile.highScore,
                totalKills = profile.totalKills,
                selectedSharkId = profile.selectedSharkId,
                unlockedSharkIds = profile.unlockedSharkIds,
                sharkLevels = profile.sharkLevels,
                selectedMapId = profile.selectedMapId,
                unlockedMapIds = profile.unlockedMapIds,
                nameChangesUsed = nextChanges,
                playerTag = tagKey,
                playerRank = rankKey
            ).onSuccess {
                repository.upsertLeaderboardEntry(
                    userId = currentUserId,
                    playerName = cleanName,
                    highScore = profile.highScore,
                    bestKills = profile.totalKills,
                    sharkId = shark.id,
                    sharkRarity = shark.rarity.key,
                    playerTag = tagKey,
                    playerRank = rankKey
                )
                repository.upsertOnlineHunter(
                    userId = currentUserId,
                    playerName = cleanName,
                    sharkId = shark.id,
                    sharkRarity = shark.rarity.key,
                    worldX = 1600.0,
                    worldY = 620.0,
                    heading = 0.0,
                    score = 0L,
                    activeState = "LOBBY",
                    roomId = _activeRoomId.value
                )
                val label = if (cost == 0L) "¡Nombre actualizado gratis!" else "¡Nombre actualizado (-$cost gemas)!"
                _statusMessage.value = label
                onSuccess()
            }.onFailure {
                _statusMessage.value = "No se pudo cambiar el nombre."
            }
        }
    }

    fun updatePlayerTag(profile: UserProfile, tagKey: String) {
        val cleanTag = tagKey.trim().uppercase()
        val activeMod = myModeratorRole.value?.active == true
        val allowed = RankCatalog.allowedTags(isCreator, activeMod)
        if (cleanTag !in allowed) {
            _statusMessage.value = if (cleanTag == "CREADOR") {
                "El tag Creador es exclusivo del creador verificado."
            } else {
                "Solo el creador o un moderador autorizado puede usar Admin."
            }
            return
        }
        val rankKey = RankCatalog.currentRank(profile.totalKills).key
        val shark = SharkCatalog.byId(profile.selectedSharkId)
        viewModelScope.launch {
            repository.saveUserProgress(
                userId = currentUserId,
                displayName = profile.displayName,
                coins = profile.coins,
                gems = profile.gems,
                highScore = profile.highScore,
                totalKills = profile.totalKills,
                selectedSharkId = profile.selectedSharkId,
                unlockedSharkIds = profile.unlockedSharkIds,
                sharkLevels = profile.sharkLevels,
                selectedMapId = profile.selectedMapId,
                unlockedMapIds = profile.unlockedMapIds,
                playerTag = cleanTag,
                playerRank = rankKey
            ).onSuccess {
                repository.upsertLeaderboardEntry(
                    userId = currentUserId,
                    playerName = profile.displayName,
                    highScore = profile.highScore,
                    bestKills = profile.totalKills,
                    sharkId = shark.id,
                    sharkRarity = shark.rarity.key,
                    playerTag = cleanTag,
                    playerRank = rankKey
                )
                val formatted = RankCatalog.formatTag(cleanTag, profile.displayName, isCreator)
                _statusMessage.value = "TAG equipado: $formatted"
            }.onFailure {
                _statusMessage.value = "No se pudo guardar el TAG."
            }
        }
    }

    fun createCustomMap(
        profile: UserProfile,
        name: String,
        themePreset: String,
        cityDensity: String,
        goldMultiplier: Double,
        dangerBoost: Double,
        selectImmediately: Boolean,
        onCreated: () -> Unit = {}
    ) {
        val cleanName = name.trim().take(32)
        if (cleanName.length < 2) {
            _statusMessage.value = "Ponle un nombre de al menos 2 letras a tu mapa."
            return
        }
        viewModelScope.launch {
            repository.createCustomMap(
                name = cleanName,
                themePreset = themePreset,
                cityDensity = cityDensity,
                goldMultiplier = goldMultiplier,
                dangerBoost = dangerBoost,
                creatorName = profile.displayName
            ).onSuccess { docId ->
                if (selectImmediately) {
                    repository.saveUserProgress(
                        userId = currentUserId,
                        displayName = profile.displayName,
                        coins = profile.coins,
                        gems = profile.gems,
                        highScore = profile.highScore,
                        totalKills = profile.totalKills,
                        selectedSharkId = profile.selectedSharkId,
                        unlockedSharkIds = profile.unlockedSharkIds,
                        sharkLevels = profile.sharkLevels,
                        selectedMapId = "custom_$docId",
                        unlockedMapIds = profile.unlockedMapIds
                    )
                }
                _statusMessage.value = "¡Mapa '$cleanName' creado!"
                onCreated()
            }.onFailure {
                _statusMessage.value = "No se pudo crear el mapa."
            }
        }
    }

    fun deleteCustomMap(profile: UserProfile, mapId: String) {
        viewModelScope.launch {
            repository.deleteCustomMap(mapId).onSuccess {
                if (profile.selectedMapId == "custom_$mapId") {
                    repository.saveUserProgress(
                        userId = currentUserId,
                        displayName = profile.displayName,
                        coins = profile.coins,
                        gems = profile.gems,
                        highScore = profile.highScore,
                        totalKills = profile.totalKills,
                        selectedSharkId = profile.selectedSharkId,
                        unlockedSharkIds = profile.unlockedSharkIds,
                        sharkLevels = profile.sharkLevels,
                        selectedMapId = "coral_reef",
                        unlockedMapIds = profile.unlockedMapIds
                    )
                }
                _statusMessage.value = "Mapa eliminado."
            }.onFailure {
                _statusMessage.value = "No tienes permiso para eliminar este mapa."
            }
        }
    }

    fun createAndJoinOnlineRoom(
        profile: UserProfile,
        roomName: String,
        gameMode: OnlineGameMode,
        maxPlayers: Int,
        mapId: String,
        onJoined: () -> Unit = {}
    ) {
        val cleanName = roomName.trim().take(36)
        if (cleanName.length < 2) {
            _statusMessage.value = "Escribe un nombre válido para la sala."
            return
        }
        val shark = SharkCatalog.byId(profile.selectedSharkId)
        viewModelScope.launch {
            repository.createOnlineRoom(
                roomName = cleanName,
                gameMode = gameMode.key,
                maxPlayers = maxPlayers.toLong().coerceIn(2L, 20L),
                mapId = mapId,
                hostName = profile.displayName
            ).onSuccess { roomId ->
                _activeRoomId.value = roomId
                repository.upsertOnlineHunter(
                    userId = currentUserId,
                    playerName = profile.displayName,
                    sharkId = shark.id,
                    sharkRarity = shark.rarity.key,
                    worldX = 1600.0,
                    worldY = 620.0,
                    heading = 0.0,
                    score = 0L,
                    activeState = "LOBBY",
                    roomId = roomId
                )
                repository.saveUserProgress(
                    userId = currentUserId,
                    displayName = profile.displayName,
                    coins = profile.coins,
                    gems = profile.gems,
                    highScore = profile.highScore,
                    totalKills = profile.totalKills,
                    selectedSharkId = profile.selectedSharkId,
                    unlockedSharkIds = profile.unlockedSharkIds,
                    sharkLevels = profile.sharkLevels,
                    selectedMapId = mapId,
                    unlockedMapIds = profile.unlockedMapIds
                )
                _statusMessage.value = "¡Sala '$cleanName' (${gameMode.label}, máx $maxPlayers) creada!"
                onJoined()
            }.onFailure {
                _statusMessage.value = "No se pudo crear la sala online."
            }
        }
    }

    fun joinOnlineRoom(profile: UserProfile, room: OnlineRoomRecord) {
        val shark = SharkCatalog.byId(profile.selectedSharkId)
        _activeRoomId.value = room.docId
        val mode = OnlineGameMode.fromKey(room.gameMode)
        viewModelScope.launch {
            repository.upsertOnlineHunter(
                userId = currentUserId,
                playerName = profile.displayName,
                sharkId = shark.id,
                sharkRarity = shark.rarity.key,
                worldX = 1600.0,
                worldY = 620.0,
                heading = 0.0,
                score = 0L,
                activeState = "LOBBY",
                roomId = room.docId
            )
            repository.saveUserProgress(
                userId = currentUserId,
                displayName = profile.displayName,
                coins = profile.coins,
                gems = profile.gems,
                highScore = profile.highScore,
                totalKills = profile.totalKills,
                selectedSharkId = profile.selectedSharkId,
                unlockedSharkIds = profile.unlockedSharkIds,
                sharkLevels = profile.sharkLevels,
                selectedMapId = room.mapId.ifBlank { profile.selectedMapId },
                unlockedMapIds = profile.unlockedMapIds
            )
            _statusMessage.value = "Unido a '${room.roomName}' (${mode.label})"
        }
    }

    fun leaveCustomRoom(profile: UserProfile) {
        val shark = SharkCatalog.byId(profile.selectedSharkId)
        _activeRoomId.value = GLOBAL_ROOM_ID
        viewModelScope.launch {
            repository.upsertOnlineHunter(
                userId = currentUserId,
                playerName = profile.displayName,
                sharkId = shark.id,
                sharkRarity = shark.rarity.key,
                worldX = 1600.0,
                worldY = 620.0,
                heading = 0.0,
                score = 0L,
                activeState = "LOBBY",
                roomId = GLOBAL_ROOM_ID
            )
            _statusMessage.value = "Volviste al Océano Global."
        }
    }

    fun deleteOnlineRoom(profile: UserProfile, roomId: String) {
        viewModelScope.launch {
            repository.deleteOnlineRoom(roomId).onSuccess {
                if (_activeRoomId.value == roomId) leaveCustomRoom(profile)
                _statusMessage.value = "Sala cerrada."
            }.onFailure {
                _statusMessage.value = "Solo el anfitrión, creador o moderador autorizado puede cerrar la sala."
            }
        }
    }

    fun sendFriendInvite(profile: UserProfile, targetQuery: String, fallbackName: String? = null) {
        val query = targetQuery.trim()
        if (query.isBlank()) {
            _statusMessage.value = "Escribe el nombre o ID del jugador."
            return
        }
        val entries = (leaderboardState.value as? UiState.Success)?.data ?: emptyList()
        val matched = entries.firstOrNull {
            it.userId == query || it.playerName.equals(query, ignoreCase = true)
        }
        val targetUid = matched?.userId ?: query
        val targetName = matched?.playerName ?: (fallbackName ?: query)
        if (targetUid == currentUserId) {
            _statusMessage.value = "No puedes agregarte a ti mismo."
            return
        }
        viewModelScope.launch {
            repository.sendFriendRequest(currentUserId, profile.displayName, targetUid, targetName)
                .onSuccess { _statusMessage.value = "¡Solicitud enviada a $targetName!" }
                .onFailure { _statusMessage.value = it.message ?: "No se pudo enviar la solicitud." }
        }
    }

    fun acceptFriendInvite(request: FriendRequestRecord) {
        viewModelScope.launch {
            repository.acceptFriendRequest(request.docId)
                .onSuccess { _statusMessage.value = "¡Ahora eres amigo de ${request.fromName}!" }
                .onFailure { _statusMessage.value = "No se pudo aceptar la solicitud." }
        }
    }

    fun removeFriend(request: FriendRequestRecord) {
        viewModelScope.launch {
            repository.removeFriendRequest(request.docId)
                .onSuccess { _statusMessage.value = "Amigo o solicitud eliminada." }
        }
    }

    fun getSharkLevel(profile: UserProfile, sharkId: String, stat: String): Int =
        (profile.sharkLevels["${sharkId}_$stat"] ?: 1L).toInt().coerceIn(1, 10)

    fun selectOrBuyMap(profile: UserProfile, map: OceanMapSpec) {
        val isCustom = map.id.startsWith("custom_")
        val unlocked = isCustom || map.id in profile.unlockedMapIds || map.coinCost == 0L
        if (!unlocked && profile.coins < map.coinCost) {
            _statusMessage.value = "Necesitas ${map.coinCost} monedas para desbloquear ${map.name}."
            return
        }
        val newCoins = if (unlocked) profile.coins else profile.coins - map.coinCost
        val newMaps = if (isCustom) profile.unlockedMapIds else (profile.unlockedMapIds + map.id).distinct()
        viewModelScope.launch {
            repository.saveUserProgress(
                userId = currentUserId,
                displayName = profile.displayName,
                coins = newCoins,
                gems = profile.gems,
                highScore = profile.highScore,
                totalKills = profile.totalKills,
                selectedSharkId = profile.selectedSharkId,
                unlockedSharkIds = profile.unlockedSharkIds,
                sharkLevels = profile.sharkLevels,
                selectedMapId = map.id,
                unlockedMapIds = newMaps
            ).onSuccess {
                _statusMessage.value = if (unlocked) "Mapa: ${map.name}" else "¡Desbloqueaste ${map.name}!"
            }
        }
    }

    fun selectShark(profile: UserProfile, shark: SharkSpec) {
        if (shark.id !in profile.unlockedSharkIds) return
        viewModelScope.launch {
            repository.saveUserProgress(
                userId = currentUserId,
                displayName = profile.displayName,
                coins = profile.coins,
                gems = profile.gems,
                highScore = profile.highScore,
                totalKills = profile.totalKills,
                selectedSharkId = shark.id,
                unlockedSharkIds = profile.unlockedSharkIds,
                sharkLevels = profile.sharkLevels,
                selectedMapId = profile.selectedMapId,
                unlockedMapIds = profile.unlockedMapIds
            ).onSuccess {
                _statusMessage.value = "¡${shark.name} equipado!"
                repository.upsertOnlineHunter(
                    userId = currentUserId,
                    playerName = profile.displayName,
                    sharkId = shark.id,
                    sharkRarity = shark.rarity.key,
                    worldX = 1600.0,
                    worldY = 620.0,
                    heading = 0.0,
                    score = 0L,
                    activeState = "LOBBY",
                    roomId = _activeRoomId.value
                )
            }
        }
    }

    fun buyShark(profile: UserProfile, shark: SharkSpec) {
        if (shark.id in profile.unlockedSharkIds) {
            selectShark(profile, shark)
            return
        }
        if (profile.coins < shark.coinCost || profile.gems < shark.gemCost) {
            _statusMessage.value = "Necesitas más monedas o gemas."
            return
        }
        val newUnlocked = (profile.unlockedSharkIds + shark.id).distinct()
        val newLevels = profile.sharkLevels.toMutableMap().apply {
            putIfAbsent("${shark.id}_bite", 1L)
            putIfAbsent("${shark.id}_speed", 1L)
            putIfAbsent("${shark.id}_boost", 1L)
        }
        viewModelScope.launch {
            repository.saveUserProgress(
                userId = currentUserId,
                displayName = profile.displayName,
                coins = profile.coins - shark.coinCost,
                gems = profile.gems - shark.gemCost,
                highScore = profile.highScore,
                totalKills = profile.totalKills,
                selectedSharkId = shark.id,
                unlockedSharkIds = newUnlocked,
                sharkLevels = newLevels,
                selectedMapId = profile.selectedMapId,
                unlockedMapIds = profile.unlockedMapIds
            ).onSuccess {
                _statusMessage.value = "¡Desbloqueaste ${shark.name}!"
            }
        }
    }

    fun upgradeShark(profile: UserProfile, shark: SharkSpec, stat: String) {
        if (shark.id !in profile.unlockedSharkIds) return
        val lvl = getSharkLevel(profile, shark.id, stat)
        if (lvl >= 10) return
        val cost = shark.upgradeCost(lvl)
        if (profile.coins < cost) {
            _statusMessage.value = "Faltan monedas para mejorar."
            return
        }
        val newLevels = profile.sharkLevels.toMutableMap().apply {
            put("${shark.id}_$stat", (lvl + 1).toLong())
        }
        viewModelScope.launch {
            repository.saveUserProgress(
                userId = currentUserId,
                displayName = profile.displayName,
                coins = profile.coins - cost,
                gems = profile.gems,
                highScore = profile.highScore,
                totalKills = profile.totalKills,
                selectedSharkId = profile.selectedSharkId,
                unlockedSharkIds = profile.unlockedSharkIds,
                sharkLevels = newLevels,
                selectedMapId = profile.selectedMapId,
                unlockedMapIds = profile.unlockedMapIds
            ).onSuccess {
                _statusMessage.value = "¡Mejora nivel ${lvl + 1} completada!"
            }
        }
    }

    fun createCreatorCode(rawCode: String) {
        if (!isCreator) {
            _statusMessage.value = "Solo el creador autorizado puede crear códigos."
            return
        }
        val parsed = CodeParser.parsePromoCode(rawCode)
        if (parsed == null) {
            _statusMessage.value = "Formato inválido. Usa ej: Lz23-345-xay=500000coins o gemas"
            return
        }
        viewModelScope.launch {
            repository.createPromoCode(parsed).onSuccess {
                val unit = if (parsed.rewardType == "GEMS") "gemas" else "monedas"
                _statusMessage.value = "Código creado: ${parsed.displayCode} (+${parsed.amount} $unit)"
            }.onFailure {
                _statusMessage.value = "No se pudo crear el código."
            }
        }
    }

    fun redeemCode(profile: UserProfile, rawCode: String) {
        viewModelScope.launch {
            val res = repository.redeemPromoCode(currentUserId, rawCode)
            res.onSuccess { (rewardType, amount) ->
                val newCoins = if (rewardType == "COINS") profile.coins + amount else profile.coins
                val newGems = if (rewardType == "GEMS") profile.gems + amount else profile.gems
                repository.saveUserProgress(
                    userId = currentUserId,
                    displayName = profile.displayName,
                    coins = newCoins,
                    gems = newGems,
                    highScore = profile.highScore,
                    totalKills = profile.totalKills,
                    selectedSharkId = profile.selectedSharkId,
                    unlockedSharkIds = profile.unlockedSharkIds,
                    sharkLevels = profile.sharkLevels,
                    selectedMapId = profile.selectedMapId,
                    unlockedMapIds = profile.unlockedMapIds
                )
                val label = if (rewardType == "GEMS") "gemas" else "monedas"
                _statusMessage.value = "¡Código canjeado! +$amount $label"
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "Código inválido."
            }
        }
    }

    fun sendDarIdGrant(commandOrId: String, coinsOverride: Long = 0L, gemsOverride: Long = 0L) {
        if (!isCreator) {
            _statusMessage.value = "Solo el creador autorizado puede usar DAR_ID."
            return
        }
        val parsed = CodeParser.parseDarIdCommand(commandOrId)
        val targetQuery = parsed?.targetIdentifier ?: commandOrId.trim()
        val coins = parsed?.coins ?: coinsOverride
        val gems = parsed?.gems ?: gemsOverride
        if (targetQuery.isBlank() || (coins <= 0L && gems <= 0L)) {
            _statusMessage.value = "Usa: DAR_ID:yoserNOOB cantidad: 2000coins, 200gemas"
            return
        }

        val entries = (leaderboardState.value as? UiState.Success)?.data ?: emptyList()
        val matched = entries.firstOrNull {
            it.playerName.equals(targetQuery, ignoreCase = true) || it.userId == targetQuery
        }
        val targetUid = matched?.userId ?: targetQuery
        val targetName = matched?.playerName ?: targetQuery

        viewModelScope.launch {
            repository.sendAdminGrant(targetUid, targetName, coins, gems).onSuccess {
                _statusMessage.value = "Enviado a $targetName: +$coins monedas, +$gems gemas"
            }.onFailure {
                _statusMessage.value = "Error al enviar DAR_ID."
            }
        }
    }

    fun saveRunResult(
        profile: UserProfile,
        shark: SharkSpec,
        score: Long,
        coinsEarned: Long,
        gemsEarned: Long,
        kills: Int
    ) {
        val newHigh = maxOf(profile.highScore, score)
        val newTotalKills = profile.totalKills + kills.toLong()
        val newRank = RankCatalog.currentRank(newTotalKills).key
        val tagKey = resolvedTagKey(profile)
        viewModelScope.launch {
            repository.saveUserProgress(
                userId = currentUserId,
                displayName = profile.displayName,
                coins = profile.coins + coinsEarned,
                gems = profile.gems + gemsEarned,
                highScore = newHigh,
                totalKills = newTotalKills,
                selectedSharkId = profile.selectedSharkId,
                unlockedSharkIds = profile.unlockedSharkIds,
                sharkLevels = profile.sharkLevels,
                selectedMapId = profile.selectedMapId,
                unlockedMapIds = profile.unlockedMapIds,
                playerTag = tagKey,
                playerRank = newRank
            )
            repository.upsertLeaderboardEntry(
                userId = currentUserId,
                playerName = profile.displayName,
                highScore = newHigh,
                bestKills = newTotalKills,
                sharkId = shark.id,
                sharkRarity = shark.rarity.key,
                playerTag = tagKey,
                playerRank = newRank
            )
        }
    }

    fun syncHunterPresence(
        profile: UserProfile,
        shark: SharkSpec,
        worldX: Float,
        worldY: Float,
        heading: Float,
        score: Long,
        activeState: String
    ) {
        viewModelScope.launch {
            repository.upsertOnlineHunter(
                userId = currentUserId,
                playerName = profile.displayName,
                sharkId = shark.id,
                sharkRarity = shark.rarity.key,
                worldX = worldX.toDouble(),
                worldY = worldY.toDouble(),
                heading = heading.toDouble(),
                score = score,
                activeState = activeState,
                roomId = _activeRoomId.value
            )
        }
    }

    fun publishVoicePacket(
        profile: UserProfile,
        seq: Long,
        audioB64: String,
        micEnabled: Boolean,
        talking: Boolean
    ) {
        viewModelScope.launch {
            repository.upsertVoiceStream(
                userId = currentUserId,
                roomId = _activeRoomId.value,
                playerName = profile.displayName,
                seq = seq,
                audioB64 = audioB64,
                micEnabled = micEnabled,
                talking = talking
            )
        }
    }

    fun clearVoiceStream() {
        viewModelScope.launch {
            repository.removeVoiceStream(currentUserId)
        }
    }

    fun postStatusMessage(msg: String) {
        _statusMessage.value = msg
    }

    suspend fun cleanupBeforeSignOut() {
        repository.removeVoiceStream(currentUserId)
        repository.removeOnlineHunter(currentUserId)
    }

    data class DailyRewardSpec(val day: Int, val coins: Long, val gems: Long = 0L)

    companion object {
        private const val TAG = "GameViewModel"
        const val GLOBAL_ROOM_ID = "reef_global"
        const val NAME_CHANGE_GEM_COST = 300L
        val DAILY_REWARDS: List<DailyRewardSpec> = listOf(
            DailyRewardSpec(1, 25L, 0L),
            DailyRewardSpec(2, 40L, 0L),
            DailyRewardSpec(3, 60L, 0L),
            DailyRewardSpec(4, 85L, 0L),
            DailyRewardSpec(5, 110L, 0L),
            DailyRewardSpec(6, 140L, 0L),
            DailyRewardSpec(7, 200L, 2L)
        )
    }
}
