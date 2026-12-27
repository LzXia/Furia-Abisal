package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.isFirebaseInitialized
import com.example.auth.performSignOut
import com.example.data.GameRepository
import com.example.data.UiState
import com.example.game.CustomMapConverter
import com.example.game.MapCatalog
import com.example.game.MusicMood
import com.example.game.OnlineGameMode
import com.example.game.SharkCatalog
import com.example.game.SoundEffects
import com.example.game.VoiceChatManager
import com.example.ui.AuthScreen
import com.example.ui.CodesAndCreatorDialog
import com.example.ui.CreateMapDialog
import com.example.ui.DailyRewardsDialog
import com.example.ui.GameScreen
import com.example.ui.HubScreen
import com.example.ui.LeaderboardScreen
import com.example.ui.ModerationPanelDialog
import com.example.ui.PlayerProfileDialog
import com.example.ui.SharkShopScreen
import com.example.ui.theme.AbyssDeep
import com.example.ui.theme.BioCyan
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.FuriaAbisalTheme
import com.example.ui.theme.OceanCard
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.GameViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppScreen {
    HUB,
    PLAY,
    SHOP,
    RANKING
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FuriaAbisalTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    val context = LocalContext.current
    val firebaseReady = remember(context) { isFirebaseInitialized(context) }

    if (!firebaseReady) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AbyssDeep)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = OceanCard,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.5.dp, BioCyan.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth(0.78f)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudOff,
                        contentDescription = "Falta configuración de Firebase",
                        tint = BioCyan,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = "FALTA CONFIGURACIÓN ONLINE",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Este APK se compiló sin el archivo app/google-services.json, por eso no puede iniciar sesión con Google ni conectarse al servidor online.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Solución: genera y descarga el APK desde el menú de Configuración de AI Studio, o agrega google-services.json como secreto GOOGLE_SERVICES_JSON en GitHub y vuelve a compilar en Actions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BioCyan,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
        return
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedGameRoot(
                currentUserId = user.uid,
                userDisplayName = user.displayName,
                userEmail = user.email,
                isEmailVerified = user.isEmailVerified
            )
        }
    }
}

@Composable
private fun AuthenticatedGameRoot(
    currentUserId: String,
    userDisplayName: String?,
    userEmail: String?,
    isEmailVerified: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val soundEffects = remember { SoundEffects() }
    var isMuted by remember { mutableStateOf(false) }
    var activeScreen by remember { mutableStateOf(AppScreen.HUB) }
    var showCodesDialog by remember { mutableStateOf(false) }
    var showDailyRewardsDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showCreateMapDialog by remember { mutableStateOf(false) }
    var showModPanelDialog by remember { mutableStateOf(false) }
    var autoPromptedDaily by remember { mutableStateOf(false) }

    // Manage background music mood & clean disposal
    LaunchedEffect(activeScreen, isMuted) {
        if (!isMuted) {
            soundEffects.setMusicPaused(false)
            soundEffects.startMusic(if (activeScreen == AppScreen.PLAY) MusicMood.HUNT else MusicMood.LOBBY)
        }
    }
    DisposableEffect(Unit) {
        onDispose { soundEffects.stopMusic() }
    }

    val vm: GameViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                GameViewModel(
                    repository = GameRepository(db),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                    userEmail = userEmail,
                    isEmailVerified = isEmailVerified
                )
            }
        }
    )

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val leaderboardState by vm.leaderboardState.collectAsStateWithLifecycle()
    val onlineHuntersState by vm.onlineHuntersState.collectAsStateWithLifecycle()
    val customMapRecords by vm.customMapsState.collectAsStateWithLifecycle()
    val onlineRooms by vm.onlineRoomsState.collectAsStateWithLifecycle()
    val activeRoomId by vm.activeRoomId.collectAsStateWithLifecycle()
    val activeRoom by vm.activeRoom.collectAsStateWithLifecycle()
    val creatorCodes by vm.creatorCodesState.collectAsStateWithLifecycle()
    val friends by vm.friendsState.collectAsStateWithLifecycle()
    val myModeratorRole by vm.myModeratorRole.collectAsStateWithLifecycle()
    val isModerator by vm.isModerator.collectAsStateWithLifecycle()
    val allModerators by vm.allModeratorsState.collectAsStateWithLifecycle()
    val moderationActions by vm.moderationActionsState.collectAsStateWithLifecycle()
    val myModerationActions by vm.myModerationActionsState.collectAsStateWithLifecycle()
    val voiceStreams by vm.voiceStreamsState.collectAsStateWithLifecycle()
    val statusMessage by vm.statusMessage.collectAsStateWithLifecycle()

    val voiceManager = remember { VoiceChatManager() }
    var micEnabled by remember { mutableStateOf(false) }
    var voiceLevel by remember { mutableFloatStateOf(0f) }
    val voiceSeq = remember { java.util.concurrent.atomic.AtomicLong(1L) }
    var pendingProfileForMic by remember { mutableStateOf<com.example.data.UserProfile?>(null) }
    val lastPlayedSeqBySpeaker = remember(activeRoomId) { mutableMapOf<String, Long>() }
    val seededSpeakers = remember(activeRoomId) { mutableSetOf<String>() }

    DisposableEffect(Unit) {
        onDispose { voiceManager.releaseAll() }
    }

    LaunchedEffect(isMuted) {
        voiceManager.isSpeakerMuted = isMuted
    }

    fun startMicStream(profile: com.example.data.UserProfile) {
        val started = voiceManager.startCapture(
            onPacket = { b64, talking ->
                val nextSeq = voiceSeq.getAndIncrement()
                if (!talking) voiceLevel = 0f
                vm.publishVoicePacket(
                    profile = profile,
                    seq = nextSeq,
                    audioB64 = b64,
                    micEnabled = true,
                    talking = talking
                )
            },
            onLocalLevel = { level -> voiceLevel = level },
            onError = { err ->
                micEnabled = false
                voiceLevel = 0f
                vm.postStatusMessage(err)
            }
        )
        micEnabled = started
        if (started) {
            val nextSeq = voiceSeq.getAndIncrement()
            vm.publishVoicePacket(profile, nextSeq, "", micEnabled = true, talking = false)
            vm.postStatusMessage("Micrófono encendido.")
        }
    }

    fun stopMicStream(profile: com.example.data.UserProfile?) {
        voiceManager.stopCapture()
        micEnabled = false
        voiceLevel = 0f
        if (profile != null) {
            val nextSeq = voiceSeq.getAndIncrement()
            vm.publishVoicePacket(profile, nextSeq, "", micEnabled = false, talking = false)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val profileForMic = pendingProfileForMic
        pendingProfileForMic = null
        if (granted && profileForMic != null) {
            startMicStream(profileForMic)
        } else if (!granted) {
            vm.postStatusMessage("Permiso de micrófono denegado. No puedes hablar sin activarlo.")
        }
    }

    LaunchedEffect(voiceStreams, currentUserId, activeRoomId) {
        val nowMs = System.currentTimeMillis()
        for (stream in voiceStreams) {
            if (stream.userId == currentUserId) continue
            if (stream.roomId != activeRoomId) continue
            if (stream.userId !in seededSpeakers) {
                seededSpeakers.add(stream.userId)
                val tsMs = stream.updatedAt?.toDate()?.time ?: 0L
                if (nowMs - tsMs > 5_000L) {
                    lastPlayedSeqBySpeaker[stream.userId] = stream.seq
                    continue
                }
            }
            val prevSeq = lastPlayedSeqBySpeaker[stream.userId] ?: -1L
            if (stream.micEnabled && stream.talking && stream.audioB64.isNotBlank() && stream.seq > prevSeq) {
                lastPlayedSeqBySpeaker[stream.userId] = stream.seq
                voiceManager.playRemoteChunk(stream.userId, stream.audioB64)
            }
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearStatusMessage()
        }
    }

    val onlineHunters = (onlineHuntersState as? UiState.Success)?.data ?: emptyList()
    val leaderboardPlayers = (leaderboardState as? UiState.Success)?.data ?: emptyList()

    Scaffold(
        containerColor = AbyssDeep,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        when (val state = profileState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize().background(AbyssDeep),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = BioCyan)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Conectando al océano online...",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize().background(AbyssDeep).padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.titleMedium,
                            color = CoralDanger
                        )
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = {
                            performSignOut(
                                credentialManager = credentialManager,
                                scope = scope,
                                onBeforeSignOut = { vm.cleanupBeforeSignOut() }
                            )
                        }) {
                            Text("Cambiar de cuenta")
                        }
                    }
                }
            }
            is UiState.Success -> {
                val profile = state.data
                val canClaimDaily = vm.canClaimDailyReward(profile)
                val targetDay = vm.nextStreakDay(profile)
                val pendingFriendCount = friends.count { it.status == "PENDING" && it.toUserId == currentUserId }
                val friendUserIds = friends
                    .filter { it.status == "ACCEPTED" }
                    .map { if (it.fromUserId == currentUserId) it.toUserId else it.fromUserId }
                    .toSet()

                val customMapSpecs = remember(customMapRecords) {
                    customMapRecords.map { CustomMapConverter.toOceanMapSpec(it) }
                }
                val selectedMapSpec = remember(profile.selectedMapId, customMapSpecs) {
                    customMapSpecs.firstOrNull { it.id == profile.selectedMapId }
                        ?: MapCatalog.byId(profile.selectedMapId)
                }
                val selectedCityDensity = remember(profile.selectedMapId, customMapRecords) {
                    customMapRecords.firstOrNull { "custom_${it.docId}" == profile.selectedMapId }?.cityDensity
                        ?: "MEDIA"
                }
                val activeGameMode = remember(activeRoom) {
                    OnlineGameMode.fromKey(activeRoom?.gameMode ?: "CLASICO")
                }
                val activeRoomLabel = activeRoom?.let { room ->
                    "${room.roomName} (${activeGameMode.label} • Máx ${room.maxPlayers})"
                }
                val activeTagKey = vm.resolvedTagKey(profile)

                val activeBan = if (!vm.isCreator) {
                    myModerationActions.firstOrNull { it.actionType == "BAN" && it.status == "ACTIVE" }
                } else null
                val activeKick = if (!vm.isCreator) {
                    myModerationActions.firstOrNull { it.actionType == "KICK" && it.status == "ACTIVE" }
                } else null
                val activeWarn = if (!vm.isCreator) {
                    myModerationActions.firstOrNull { it.actionType == "WARN" && it.status == "ACTIVE" }
                } else null
                val activeMute = if (!vm.isCreator) {
                    myModerationActions.firstOrNull { it.actionType == "MUTE" && it.status == "ACTIVE" }
                } else null

                val activeSpeakers = remember(voiceStreams, currentUserId, activeRoomId, micEnabled, voiceLevel) {
                    val others = voiceStreams
                        .filter { it.userId != currentUserId && it.roomId == activeRoomId && it.micEnabled && it.talking }
                        .map { it.playerName }
                    if (micEnabled && voiceLevel > 0.14f) listOf("Tú") + others else others
                }

                LaunchedEffect(activeMute?.docId) {
                    if (activeMute != null && micEnabled) {
                        stopMicStream(profile)
                        snackbarHostState.showSnackbar("Micrófono silenciado por moderación: ${activeMute.reason}")
                    }
                }

                val handleToggleMic = {
                    if (activeMute != null) {
                        stopMicStream(profile)
                        vm.postStatusMessage("Estás silenciado por moderación: ${activeMute.reason}")
                    } else if (micEnabled) {
                        stopMicStream(profile)
                        vm.postStatusMessage("Micrófono apagado.")
                    } else {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            startMicStream(profile)
                        } else {
                            pendingProfileForMic = profile
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                }

                LaunchedEffect(activeKick?.docId) {
                    activeKick?.let { act ->
                        activeScreen = AppScreen.HUB
                        vm.leaveCustomRoom(profile)
                        snackbarHostState.showSnackbar("Expulsado por moderación: ${act.reason}")
                        vm.acknowledgeModAction(act.docId)
                    }
                }

                LaunchedEffect(activeWarn?.docId) {
                    activeWarn?.let { act ->
                        snackbarHostState.showSnackbar("Advertencia (${act.actorName}): ${act.reason}")
                        vm.acknowledgeModAction(act.docId)
                    }
                }

                LaunchedEffect(canClaimDaily, activeBan?.docId) {
                    if (activeBan == null && canClaimDaily && !autoPromptedDaily && activeScreen == AppScreen.HUB) {
                        autoPromptedDaily = true
                        showDailyRewardsDialog = true
                    }
                }

                if (activeBan != null) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(AbyssDeep).padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            color = OceanCard,
                            shape = RoundedCornerShape(22.dp),
                            border = BorderStroke(1.8.dp, CoralDanger),
                            modifier = Modifier.fillMaxWidth(0.75f)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Block,
                                    contentDescription = "Cuenta suspendida",
                                    tint = CoralDanger,
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = "CUENTA BANEADA",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = CoralDanger
                                )
                                Text(
                                    text = "Motivo: ${activeBan.reason}\nPor: ${activeBan.actorName}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = Color.White,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Solo el creador o un moderador autorizado puede levantar esta sanción.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = {
                                        soundEffects.stopMusic()
                                        performSignOut(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onBeforeSignOut = { vm.cleanupBeforeSignOut() }
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CoralDanger, contentColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Cerrar sesión")
                                }
                            }
                        }
                    }
                    return@Box
                }

                when (activeScreen) {
                    AppScreen.HUB -> HubScreen(
                        profile = profile,
                        selectedMap = selectedMapSpec,
                        customMaps = customMapSpecs,
                        activeTagKey = activeTagKey,
                        activeRoomLabel = activeRoomLabel,
                        onlineCount = onlineHunters.size.coerceAtLeast(1),
                        pendingFriendCount = pendingFriendCount,
                        canClaimDailyReward = canClaimDaily,
                        isCreator = vm.isCreator,
                        isModerator = isModerator,
                        isMuted = isMuted,
                        onToggleMute = {
                            isMuted = !isMuted
                            soundEffects.isMuted = isMuted
                        },
                        micEnabled = micEnabled,
                        isModMuted = activeMute != null,
                        voiceLevel = voiceLevel,
                        activeSpeakers = activeSpeakers,
                        onToggleMic = handleToggleMic,
                        onSelectMap = { map -> vm.selectOrBuyMap(profile, map) },
                        onCreateMapClick = { showCreateMapDialog = true },
                        onProfileClick = { showProfileDialog = true },
                        onSharkTap = { soundEffects.playSharkCall(SharkCatalog.byId(profile.selectedSharkId)) },
                        onPlayClick = { activeScreen = AppScreen.PLAY },
                        onShopClick = { activeScreen = AppScreen.SHOP },
                        onLeaderboardClick = { activeScreen = AppScreen.RANKING },
                        onDailyRewardsClick = { showDailyRewardsDialog = true },
                        onCodesClick = { showCodesDialog = true },
                        onModPanelClick = { showModPanelDialog = true },
                        onSignOutClick = {
                            voiceManager.releaseAll()
                            soundEffects.stopMusic()
                            performSignOut(
                                credentialManager = credentialManager,
                                scope = scope,
                                onBeforeSignOut = { vm.cleanupBeforeSignOut() }
                            )
                        }
                    )
                    AppScreen.SHOP -> SharkShopScreen(
                        profile = profile,
                        onBack = { activeScreen = AppScreen.HUB },
                        onBuyOrEquip = { shark ->
                            val wasUnlocked = shark.id in profile.unlockedSharkIds
                            vm.buyShark(profile, shark)
                            if (wasUnlocked) soundEffects.playSharkCall(shark) else soundEffects.playRewardFanfare()
                        },
                        onUpgrade = { shark, stat ->
                            vm.upgradeShark(profile, shark, stat)
                            soundEffects.playCoin()
                        }
                    )
                    AppScreen.RANKING -> LeaderboardScreen(
                        currentUserId = currentUserId,
                        currentUserName = profile.displayName,
                        isCreator = vm.isCreator,
                        canCloseRooms = vm.isCreator || myModeratorRole?.canCloseRooms == true,
                        activeRoomId = activeRoomId,
                        onlineRooms = onlineRooms,
                        availableMaps = MapCatalog.allMaps + customMapSpecs,
                        selectedMapId = profile.selectedMapId,
                        leaderboardState = leaderboardState,
                        onlineHuntersState = onlineHuntersState,
                        friends = friends,
                        onCreateRoom = { name, mode, maxP, mapId ->
                            vm.createAndJoinOnlineRoom(profile, name, mode, maxP, mapId)
                        },
                        onJoinRoom = { room -> vm.joinOnlineRoom(profile, room) },
                        onLeaveCustomRoom = { vm.leaveCustomRoom(profile) },
                        onDeleteRoom = { roomId -> vm.deleteOnlineRoom(profile, roomId) },
                        onSendFriendInvite = { target, fallback ->
                            vm.sendFriendInvite(profile, target, fallback)
                        },
                        onAcceptFriend = { req ->
                            vm.acceptFriendInvite(req)
                            soundEffects.playRewardFanfare()
                        },
                        onRemoveFriend = { req -> vm.removeFriend(req) },
                        onBack = { activeScreen = AppScreen.HUB }
                    )
                    AppScreen.PLAY -> GameScreen(
                        profile = profile,
                        activeTagKey = activeTagKey,
                        isCreator = vm.isCreator,
                        selectedMap = selectedMapSpec,
                        cityDensity = selectedCityDensity,
                        gameMode = activeGameMode,
                        activeRoomName = activeRoom?.roomName,
                        currentUserId = currentUserId,
                        onlineHunters = onlineHunters,
                        friendUserIds = friendUserIds,
                        soundEffects = soundEffects,
                        micEnabled = micEnabled,
                        isModMuted = activeMute != null,
                        voiceLevel = voiceLevel,
                        activeSpeakers = activeSpeakers,
                        onToggleMic = handleToggleMic,
                        onRunFinished = { shark, score, coins, gems, kills ->
                            vm.saveRunResult(profile, shark, score, coins, gems, kills)
                        },
                        onSyncPresence = { shark, x, y, h, score, activeState ->
                            vm.syncHunterPresence(profile, shark, x, y, h, score, activeState)
                        },
                        onExitToHub = { activeScreen = AppScreen.HUB },
                        onOpenShop = { activeScreen = AppScreen.SHOP }
                    )
                }

                if (showProfileDialog) {
                    PlayerProfileDialog(
                        profile = profile,
                        isCreator = vm.isCreator,
                        isModerator = isModerator,
                        activeTagKey = activeTagKey,
                        onUpdateName = { newName ->
                            vm.updatePlayerName(profile, newName) {
                                soundEffects.playRewardFanfare()
                            }
                        },
                        onSelectTag = { tagKey ->
                            vm.updatePlayerTag(profile, tagKey)
                            soundEffects.playCoin()
                        },
                        onDismiss = { showProfileDialog = false }
                    )
                }

                if (showCreateMapDialog) {
                    CreateMapDialog(
                        onCreateMap = { name, theme, density, gold, danger, equip ->
                            vm.createCustomMap(profile, name, theme, density, gold, danger, equip) {
                                soundEffects.playRewardFanfare()
                                showCreateMapDialog = false
                            }
                        },
                        onDismiss = { showCreateMapDialog = false }
                    )
                }

                if (showDailyRewardsDialog) {
                    DailyRewardsDialog(
                        profile = profile,
                        canClaimToday = canClaimDaily,
                        targetDay = targetDay,
                        onClaim = {
                            vm.claimDailyReward(profile) {
                                soundEffects.playRewardFanfare()
                            }
                        },
                        onDismiss = { showDailyRewardsDialog = false }
                    )
                }

                if (showCodesDialog) {
                    CodesAndCreatorDialog(
                        isCreator = vm.isCreator,
                        creatorCodes = creatorCodes,
                        leaderboardPlayers = leaderboardPlayers,
                        onRedeemCode = { raw -> vm.redeemCode(profile, raw) },
                        onCreateCode = { raw -> vm.createCreatorCode(raw) },
                        onSendDarId = { cmd -> vm.sendDarIdGrant(cmd) },
                        onDismiss = { showCodesDialog = false }
                    )
                }

                if (showModPanelDialog && (vm.isCreator || isModerator)) {
                    ModerationPanelDialog(
                        isCreator = vm.isCreator,
                        myRole = myModeratorRole,
                        moderators = allModerators,
                        moderationActions = moderationActions,
                        leaderboardPlayers = leaderboardPlayers,
                        onUpsertModerator = { target, fallback, ban, kick, mute, warn, closeRooms, manageMaps ->
                            vm.assignOrUpdateModerator(target, fallback, ban, kick, mute, warn, closeRooms, manageMaps)
                        },
                        onRemoveModerator = { uid, name ->
                            vm.revokeModerator(uid, name)
                        },
                        onIssueAction = { actionType, target, reason ->
                            vm.issueModAction(profile, actionType, target, reason)
                        },
                        onLiftAction = { actionId ->
                            vm.liftModAction(actionId)
                        },
                        onDismiss = { showModPanelDialog = false }
                    )
                }
            }
        }
        }
    }
}
