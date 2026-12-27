package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FriendRequestRecord
import com.example.data.LeaderboardEntry
import com.example.data.OnlineHunter
import com.example.data.OnlineRoomRecord
import com.example.data.UiState
import com.example.game.OceanMapSpec
import com.example.game.OnlineGameMode
import com.example.game.RankCatalog
import com.example.game.SharkCatalog
import com.example.game.SharkRarity
import com.example.ui.theme.AbyssDeep
import com.example.ui.theme.BioCyan
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.OceanCard
import com.example.ui.theme.OceanSurface
import com.example.ui.theme.SunGold
import com.example.ui.theme.TextSecondary

@Composable
fun LeaderboardScreen(
    currentUserId: String,
    currentUserName: String,
    isCreator: Boolean,
    canCloseRooms: Boolean = false,
    activeRoomId: String,
    onlineRooms: List<OnlineRoomRecord>,
    availableMaps: List<OceanMapSpec>,
    selectedMapId: String,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    onlineHuntersState: UiState<List<OnlineHunter>>,
    friends: List<FriendRequestRecord>,
    onCreateRoom: (String, OnlineGameMode, Int, String) -> Unit,
    onJoinRoom: (OnlineRoomRecord) -> Unit,
    onLeaveCustomRoom: () -> Unit,
    onDeleteRoom: (String) -> Unit,
    onSendFriendInvite: (String, String?) -> Unit,
    onAcceptFriend: (FriendRequestRecord) -> Unit,
    onRemoveFriend: (FriendRequestRecord) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    val pendingIncomingCount = remember(friends, currentUserId) {
        friends.count { it.status == "PENDING" && it.toUserId == currentUserId }
    }
    val friendStatusMap = remember(friends, currentUserId) {
        friends.associate { req ->
            val otherUid = if (req.fromUserId == currentUserId) req.toUserId else req.fromUserId
            otherUid to req
        }
    }
    val onlineHuntersList = (onlineHuntersState as? UiState.Success)?.data ?: emptyList()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(OceanSurface, AbyssDeep)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("ranking_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.nav_back),
                        tint = Color.White
                    )
                }
                Text(
                    text = "ONLINE & AMIGOS",
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                    color = Color.White
                )
            }
            val onlineCount = onlineHuntersList.size.coerceAtLeast(1)
            OnlineDotBadge(count = onlineCount, modifier = Modifier.padding(end = 12.dp))
        }

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = OceanSurface.copy(alpha = 0.65f),
            contentColor = BioCyan
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Ranking", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp)) },
                icon = { Icon(Icons.Filled.EmojiEvents, contentDescription = null, modifier = Modifier.size(17.dp)) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("En la Arena (${onlineHuntersList.size})", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp)) },
                icon = { Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(17.dp)) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Salas (${onlineRooms.size})", style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp)) },
                icon = { Icon(Icons.Filled.MeetingRoom, contentDescription = null, modifier = Modifier.size(17.dp)) }
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = {
                    val label = if (pendingIncomingCount > 0) "Amigos ($pendingIncomingCount!)" else "Amigos"
                    Text(label, style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp))
                },
                icon = { Icon(Icons.Filled.Group, contentDescription = null, modifier = Modifier.size(17.dp)) }
            )
        }

        when (selectedTab) {
            0 -> LeaderboardTab(currentUserId, leaderboardState, friendStatusMap, onSendFriendInvite)
            1 -> OnlineHuntersTab(currentUserId, onlineHuntersState, friendStatusMap, onSendFriendInvite)
            2 -> OnlineRoomsTab(
                currentUserId = currentUserId,
                isCreator = isCreator,
                canCloseRooms = canCloseRooms,
                activeRoomId = activeRoomId,
                onlineRooms = onlineRooms,
                availableMaps = availableMaps,
                defaultMapId = selectedMapId,
                onCreateRoom = onCreateRoom,
                onJoinRoom = onJoinRoom,
                onLeaveCustomRoom = onLeaveCustomRoom,
                onDeleteRoom = onDeleteRoom
            )
            else -> FriendsTab(
                currentUserId = currentUserId,
                currentUserName = currentUserName,
                friends = friends,
                onlineHunters = onlineHuntersList,
                onSendFriendInvite = onSendFriendInvite,
                onAcceptFriend = onAcceptFriend,
                onRemoveFriend = onRemoveFriend
            )
        }
    }
}

@Composable
private fun FriendActionChip(
    relation: FriendRequestRecord?,
    onAddClick: () -> Unit
) {
    when {
        relation == null -> {
            OutlinedButton(
                onClick = onAddClick,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                border = BorderStroke(1.dp, BioCyan.copy(alpha = 0.7f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Icon(Icons.Filled.PersonAdd, null, tint = BioCyan, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("Agregar", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Color.White)
            }
        }
        relation.status == "ACCEPTED" -> {
            Surface(
                color = EmeraldHealth.copy(alpha = 0.18f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, EmeraldHealth.copy(alpha = 0.6f))
            ) {
                Text(
                    text = "★ Amigo",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = EmeraldHealth,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
        else -> {
            Surface(
                color = SunGold.copy(alpha = 0.16f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, SunGold.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "Pendiente",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = SunGold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun LeaderboardTab(
    currentUserId: String,
    state: UiState<List<LeaderboardEntry>>,
    friendMap: Map<String, FriendRequestRecord>,
    onSendFriendInvite: (String, String?) -> Unit
) {
    when (state) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = BioCyan)
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(state.message, color = CoralDanger, style = MaterialTheme.typography.bodyLarge)
        }
        is UiState.Success -> {
            val entries = state.data
            if (entries.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("¡Juega una partida para entrar al ranking global!", color = TextSecondary)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(entries, key = { _, e -> e.userId }) { index, entry ->
                        val isMe = entry.userId == currentUserId
                        val rarity = SharkRarity.fromKey(entry.sharkRarity)
                        val shark = SharkCatalog.byId(entry.sharkId)
                        val medalColor = when (index) {
                            0 -> SunGold
                            1 -> Color(0xFFE0E0E0)
                            2 -> Color(0xFFFFAB40)
                            else -> TextSecondary
                        }
                        Surface(
                            color = if (isMe) BioCyan.copy(alpha = 0.16f) else OceanCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(if (isMe) 1.6.dp else 1.dp, if (isMe) BioCyan else rarity.color.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(medalColor.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("#${index + 1}", style = MaterialTheme.typography.labelLarge, color = medalColor)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (entry.playerTag.isNotBlank()) {
                                            PlayerTagPill(
                                                tagKey = entry.playerTag,
                                                displayName = entry.playerName,
                                                isCreator = entry.playerTag == "CREADOR"
                                            )
                                        }
                                        val includesName = entry.playerTag.isNotBlank() &&
                                            RankCatalog.tagIncludesName(entry.playerTag, entry.playerTag == "CREADOR")
                                        if (!includesName) {
                                            Text(
                                                text = entry.playerName + if (isMe) " (Tú)" else "",
                                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp),
                                                color = Color.White,
                                                maxLines = 1
                                            )
                                        } else if (isMe) {
                                            Text(
                                                text = "(Tú)",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = BioCyan,
                                                maxLines = 1
                                            )
                                        }
                                        RarityBadge(rarity = rarity)
                                    }
                                    val rankTier = RankCatalog.tiers.firstOrNull { it.key == entry.playerRank }
                                        ?: RankCatalog.currentRank(entry.bestKills)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        RankPill(rank = rankTier)
                                        Text(
                                            text = "${shark.name} • ${entry.bestKills} bajas",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.5.sp),
                                            color = TextSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (!isMe) {
                                    FriendActionChip(
                                        relation = friendMap[entry.userId],
                                        onAddClick = { onSendFriendInvite(entry.userId, entry.playerName) }
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End, modifier = Modifier.width(68.dp)) {
                                    Text(
                                        text = formatCompactNumber(entry.highScore),
                                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 16.sp),
                                        color = SunGold
                                    )
                                    Text("PTS", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextSecondary)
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
private fun OnlineHuntersTab(
    currentUserId: String,
    state: UiState<List<OnlineHunter>>,
    friendMap: Map<String, FriendRequestRecord>,
    onSendFriendInvite: (String, String?) -> Unit
) {
    when (state) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = BioCyan)
        }
        is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(state.message, color = CoralDanger, style = MaterialTheme.typography.bodyLarge)
        }
        is UiState.Success -> {
            val hunters = state.data
            if (hunters.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("No hay otros cazadores visibles aún.", color = TextSecondary)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(hunters, key = { it.userId }) { hunter ->
                        val isMe = hunter.userId == currentUserId
                        val shark = SharkCatalog.byId(hunter.sharkId)
                        val rarity = SharkRarity.fromKey(hunter.sharkRarity)
                        val statusColor = if (hunter.activeState == "HUNTING") EmeraldHealth else BioCyan
                        Surface(
                            color = OceanCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (isMe) BioCyan else rarity.color.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(80.dp)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AbyssDeep.copy(alpha = 0.8f))
                                ) {
                                    SharkLivePreview(
                                        spec = shark,
                                        scaleMultiplier = 0.9f,
                                        animateJaw = false,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = hunter.playerName + if (isMe) " (Tú)" else "",
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${shark.name} • ${if (hunter.activeState == "HUNTING") "Cazando (${hunter.score} pts)" else "En el lobby"}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium, fontSize = 10.sp),
                                        color = statusColor
                                    )
                                }
                                if (!isMe) {
                                    FriendActionChip(
                                        relation = friendMap[hunter.userId],
                                        onAddClick = { onSendFriendInvite(hunter.userId, hunter.playerName) }
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(statusColor)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FriendsTab(
    currentUserId: String,
    currentUserName: String,
    friends: List<FriendRequestRecord>,
    onlineHunters: List<OnlineHunter>,
    onSendFriendInvite: (String, String?) -> Unit,
    onAcceptFriend: (FriendRequestRecord) -> Unit,
    onRemoveFriend: (FriendRequestRecord) -> Unit
) {
    var addInput by remember { mutableStateOf("") }
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var copiedId by remember { mutableStateOf(false) }

    val incoming = friends.filter { it.status == "PENDING" && it.toUserId == currentUserId }
    val outgoing = friends.filter { it.status == "PENDING" && it.fromUserId == currentUserId }
    val accepted = friends.filter { it.status == "ACCEPTED" }
    val onlineMap = remember(onlineHunters) { onlineHunters.associateBy { it.userId } }

    Row(
        modifier = Modifier.fillMaxSize().padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Left: Add Friend Form + My Friend ID
        Surface(
            color = OceanCard,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BioCyan.copy(alpha = 0.45f)),
            modifier = Modifier.weight(0.9f)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("AGREGAR AMIGOS", style = MaterialTheme.typography.titleMedium, color = BioCyan)
                OutlinedTextField(
                    value = addInput,
                    onValueChange = { addInput = it },
                    placeholder = { Text("Nombre o ID del jugador", fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BioCyan,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("friend_add_input")
                )
                Button(
                    onClick = {
                        onSendFriendInvite(addInput.trim(), null)
                        addInput = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BioCyan, contentColor = AbyssDeep),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp).testTag("friend_add_button")
                ) {
                    Icon(Icons.Filled.PersonAdd, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("ENVIAR SOLICITUD", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp))
                }

                Spacer(Modifier.height(4.dp))
                Surface(
                    color = AbyssDeep.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SunGold.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tu ID ($currentUserName):", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextSecondary)
                            Text(currentUserId.take(18) + "...", style = MaterialTheme.typography.labelSmall, color = SunGold, maxLines = 1)
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(currentUserId))
                            copiedId = true
                        }) {
                            Icon(
                                if (copiedId) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                contentDescription = "Copiar ID",
                                tint = if (copiedId) EmeraldHealth else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Right: Incoming requests, Accepted friends, Outgoing
        LazyColumn(
            modifier = Modifier.weight(1.25f).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (incoming.isNotEmpty()) {
                item {
                    Text("SOLICITUDES RECIBIDAS (${incoming.size})", style = MaterialTheme.typography.labelSmall, color = SunGold)
                }
                items(incoming, key = { "in_${it.docId}" }) { req ->
                    Surface(
                        color = SunGold.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SunGold.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(req.fromName, style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), color = Color.White)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                IconButton(onClick = { onAcceptFriend(req) }) {
                                    Icon(Icons.Filled.Check, contentDescription = "Aceptar", tint = EmeraldHealth)
                                }
                                IconButton(onClick = { onRemoveFriend(req) }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Rechazar", tint = CoralDanger)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Text("MIS AMIGOS (${accepted.size})", style = MaterialTheme.typography.labelSmall, color = EmeraldHealth)
            }
            if (accepted.isEmpty()) {
                item {
                    Text(
                        "Aún no tienes amigos. ¡Agrega jugadores desde el Ranking o En la Arena!",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = TextSecondary
                    )
                }
            } else {
                items(accepted, key = { "ok_${it.docId}" }) { req ->
                    val otherUid = if (req.fromUserId == currentUserId) req.toUserId else req.fromUserId
                    val otherName = if (req.fromUserId == currentUserId) req.toName else req.fromName
                    val live = onlineMap[otherUid]
                    val statusColor = when (live?.activeState) {
                        "HUNTING" -> EmeraldHealth
                        "LOBBY" -> BioCyan
                        else -> TextSecondary
                    }
                    Surface(
                        color = OceanCard,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(Modifier.size(10.dp).clip(CircleShape).background(statusColor))
                                Column {
                                    Text("★ $otherName", style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp), color = Color.White)
                                    Text(
                                        text = when (live?.activeState) {
                                            "HUNTING" -> "Cazando ahora (${live.score} pts)"
                                            "LOBBY" -> "Conectado en el menú"
                                            else -> "Desconectado"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = statusColor
                                    )
                                }
                            }
                            IconButton(onClick = { onRemoveFriend(req) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Eliminar amigo", tint = CoralDanger.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            if (outgoing.isNotEmpty()) {
                item {
                    Text("ENVIADAS (${outgoing.size})", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
                items(outgoing, key = { "out_${it.docId}" }) { req ->
                    Surface(
                        color = AbyssDeep.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Esperando a ${req.toName}...", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = TextSecondary)
                            IconButton(onClick = { onRemoveFriend(req) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Cancelar", tint = TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineRoomsTab(
    currentUserId: String,
    isCreator: Boolean,
    canCloseRooms: Boolean = false,
    activeRoomId: String,
    onlineRooms: List<OnlineRoomRecord>,
    availableMaps: List<OceanMapSpec>,
    defaultMapId: String,
    onCreateRoom: (String, OnlineGameMode, Int, String) -> Unit,
    onJoinRoom: (OnlineRoomRecord) -> Unit,
    onLeaveCustomRoom: () -> Unit,
    onDeleteRoom: (String) -> Unit
) {
    var roomName by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf(OnlineGameMode.CLASSIC) }
    var maxPlayers by remember { mutableIntStateOf(8) }
    var chosenMapId by remember(defaultMapId) { mutableStateOf(defaultMapId) }

    Row(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Left: Room Builder Form (mode + max players + map)
        Surface(
            color = OceanCard,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, selectedMode.accent.copy(alpha = 0.55f)),
            modifier = Modifier.weight(1.05f)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("CREAR SALA ONLINE", style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp), color = selectedMode.accent)
                OutlinedTextField(
                    value = roomName,
                    onValueChange = { if (it.length <= 32) roomName = it },
                    placeholder = { Text("Ej: Fiebre con amigos", fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = selectedMode.accent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("room_name_input")
                )

                Text("MODO DE JUEGO", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(OnlineGameMode.entries) { mode ->
                        val active = mode == selectedMode
                        Surface(
                            color = if (active) mode.accent.copy(alpha = 0.24f) else AbyssDeep.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, if (active) mode.accent else Color.White.copy(alpha = 0.18f)),
                            modifier = Modifier.height(40.dp).clickable { selectedMode = mode }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text(mode.label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = if (active) mode.accent else Color.White)
                            }
                        }
                    }
                }

                Text("MÁXIMO DE JUGADORES: $maxPlayers", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(2, 4, 8, 12, 20).forEach { count ->
                        val active = count == maxPlayers
                        Surface(
                            color = if (active) SunGold.copy(alpha = 0.28f) else AbyssDeep.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.2.dp, if (active) SunGold else Color.White.copy(alpha = 0.18f)),
                            modifier = Modifier.weight(1f).height(40.dp).clickable { maxPlayers = count }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("$count", style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), color = if (active) SunGold else Color.White)
                            }
                        }
                    }
                }

                Text("MAPA", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(availableMaps, key = { it.id }) { m ->
                        val active = m.id == chosenMapId
                        Surface(
                            color = if (active) m.accentColor.copy(alpha = 0.24f) else AbyssDeep.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (active) m.accentColor else Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier.height(36.dp).clickable { chosenMapId = m.id }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(m.name, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = Color.White, maxLines = 1)
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        onCreateRoom(roomName.ifBlank { "Sala de ${selectedMode.label}" }, selectedMode, maxPlayers, chosenMapId)
                        roomName = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = selectedMode.accent, contentColor = AbyssDeep),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("create_room_button")
                ) {
                    Icon(Icons.Filled.AddCircle, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("CREAR Y UNIRME", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp))
                }
            }
        }

        // Right: Global Room + Active Custom Rooms
        LazyColumn(
            modifier = Modifier.weight(1.15f).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                val isGlobalActive = activeRoomId == "reef_global"
                Surface(
                    color = if (isGlobalActive) BioCyan.copy(alpha = 0.18f) else OceanCard,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(if (isGlobalActive) 1.6.dp else 1.dp, BioCyan.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("OCÉANO GLOBAL (∞)", style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp), color = Color.White)
                            Text("Clásico • Sin límite de exploración", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = BioCyan)
                        }
                        if (isGlobalActive) {
                            Text("ACTIVA", style = MaterialTheme.typography.labelSmall, color = EmeraldHealth)
                        } else {
                            OutlinedButton(
                                onClick = onLeaveCustomRoom,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text("Entrar", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                }
            }

            if (onlineRooms.isEmpty()) {
                item {
                    Text(
                        "Aún no hay salas creadas. ¡Configura la primera a la izquierda!",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = TextSecondary,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            } else {
                items(onlineRooms, key = { it.docId }) { room ->
                    val mode = OnlineGameMode.fromKey(room.gameMode)
                    val isCurrent = activeRoomId == room.docId
                    val mapLabel = availableMaps.firstOrNull { it.id == room.mapId }?.name ?: "Océano"
                    Surface(
                        color = if (isCurrent) mode.accent.copy(alpha = 0.16f) else OceanCard,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(if (isCurrent) 1.6.dp else 1.dp, mode.accent.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(room.roomName, style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp), color = Color.White, maxLines = 1)
                                Text(
                                    text = "${mode.label} • Máx ${room.maxPlayers} • $mapLabel",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = mode.accent,
                                    maxLines = 1
                                )
                                Text(
                                    text = "Host: ${room.hostName}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 9.5.sp),
                                    color = TextSecondary
                                )
                            }
                            if (room.hostUserId == currentUserId || isCreator || canCloseRooms) {
                                IconButton(onClick = { onDeleteRoom(room.docId) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Cerrar sala", tint = CoralDanger.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                                }
                            }
                            if (isCurrent) {
                                OutlinedButton(
                                    onClick = onLeaveCustomRoom,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    border = BorderStroke(1.dp, EmeraldHealth),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text("Salir", style = MaterialTheme.typography.labelSmall, color = EmeraldHealth)
                                }
                            } else {
                                Button(
                                    onClick = { onJoinRoom(room) },
                                    colors = ButtonDefaults.buttonColors(containerColor = mode.accent, contentColor = AbyssDeep),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text("Unirse", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

