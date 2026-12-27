package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.LeaderboardEntry
import com.example.data.ModerationActionRecord
import com.example.data.ModeratorRecord
import com.example.ui.theme.AbyssDeep
import com.example.ui.theme.BioCyan
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.OceanCard
import com.example.ui.theme.OceanSurface
import com.example.ui.theme.PlasmaOrange
import com.example.ui.theme.SunGold
import com.example.ui.theme.TextSecondary

@Composable
fun ModerationPanelDialog(
    isCreator: Boolean,
    myRole: ModeratorRecord?,
    moderators: List<ModeratorRecord>,
    moderationActions: List<ModerationActionRecord>,
    leaderboardPlayers: List<LeaderboardEntry>,
    onUpsertModerator: (
        targetQuery: String,
        fallbackName: String?,
        canBan: Boolean,
        canKick: Boolean,
        canMute: Boolean,
        canWarn: Boolean,
        canCloseRooms: Boolean,
        canManageMaps: Boolean
    ) -> Unit,
    onRemoveModerator: (String, String) -> Unit,
    onIssueAction: (actionType: String, targetQuery: String, reason: String) -> Unit,
    onLiftAction: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = OceanCard,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.6.dp, CoralDanger.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(0.92f).fillMaxHeight(0.88f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.AdminPanelSettings, null, tint = CoralDanger, modifier = Modifier.size(22.dp))
                        Text(
                            text = if (isCreator) "PANEL DE CREADOR & MODERADORES" else "MENÚ DE MODERADOR",
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 17.sp),
                            color = Color.White
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_mod_panel")) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = Color.White)
                    }
                }

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = OceanSurface.copy(alpha = 0.7f),
                    contentColor = CoralDanger
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Moderar Jugadores", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp)) },
                        icon = { Icon(Icons.Filled.Gavel, null, modifier = Modifier.size(16.dp)) }
                    )
                    if (isCreator) {
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("Gestionar Moderadores (${moderators.size})", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp)) },
                            icon = { Icon(Icons.Filled.Shield, null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }

                when (selectedTab) {
                    1 -> if (isCreator) {
                        ManageModeratorsTab(
                            moderators = moderators,
                            leaderboardPlayers = leaderboardPlayers,
                            onUpsertModerator = onUpsertModerator,
                            onRemoveModerator = onRemoveModerator
                        )
                    }
                    else -> ModeratePlayersTab(
                        isCreator = isCreator,
                        myRole = myRole,
                        actions = moderationActions,
                        leaderboardPlayers = leaderboardPlayers,
                        onIssueAction = onIssueAction,
                        onLiftAction = onLiftAction
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeratePlayersTab(
    isCreator: Boolean,
    myRole: ModeratorRecord?,
    actions: List<ModerationActionRecord>,
    leaderboardPlayers: List<LeaderboardEntry>,
    onIssueAction: (String, String, String) -> Unit,
    onLiftAction: (String) -> Unit
) {
    var targetInput by remember { mutableStateOf("") }
    var reasonInput by remember { mutableStateOf("") }

    val canBan = isCreator || myRole?.canBan == true
    val canKick = isCreator || myRole?.canKick == true
    val canMute = isCreator || myRole?.canMute == true
    val canWarn = isCreator || myRole?.canWarn == true

    Row(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1.05f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = SunGold.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, SunGold.copy(alpha = 0.55f))
            ) {
                Text(
                    text = "Sin permiso para generar dinero, gemas ni códigos (solo creador).",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = SunGold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            if (leaderboardPlayers.isNotEmpty()) {
                Text("SELECCIÓN RÁPIDA", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = TextSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(leaderboardPlayers.take(15), key = { it.userId }) { p ->
                        Surface(
                            color = AbyssDeep.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, if (targetInput == p.playerName) BioCyan else Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier.height(36.dp).clickable { targetInput = p.playerName }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text(p.playerName, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Color.White, maxLines = 1)
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = targetInput,
                onValueChange = { targetInput = it },
                label = { Text("Jugador (Nombre o ID)") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CoralDanger,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth().testTag("mod_target_input")
            )

            OutlinedTextField(
                value = reasonInput,
                onValueChange = { if (it.length <= 120) reasonInput = it },
                label = { Text("Motivo") },
                placeholder = { Text("Ej: Spam o trampas", fontSize = 12.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BioCyan,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth().testTag("mod_reason_input")
            )

            Text("ACCIONES PERMITIDAS", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (canBan) {
                    Button(
                        onClick = { onIssueAction("BAN", targetInput, reasonInput); reasonInput = "" },
                        enabled = targetInput.trim().length >= 2,
                        colors = ButtonDefaults.buttonColors(containerColor = CoralDanger, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(46.dp).testTag("mod_ban_button")
                    ) {
                        Icon(Icons.Filled.Block, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Banear", style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (canKick) {
                    Button(
                        onClick = { onIssueAction("KICK", targetInput, reasonInput); reasonInput = "" },
                        enabled = targetInput.trim().length >= 2,
                        colors = ButtonDefaults.buttonColors(containerColor = PlasmaOrange, contentColor = AbyssDeep),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(46.dp).testTag("mod_kick_button")
                    ) {
                        Icon(Icons.Filled.ExitToApp, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Sacar", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (canMute) {
                    Button(
                        onClick = { onIssueAction("MUTE", targetInput, reasonInput); reasonInput = "" },
                        enabled = targetInput.trim().length >= 2,
                        colors = ButtonDefaults.buttonColors(containerColor = BioCyan, contentColor = AbyssDeep),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Filled.VolumeOff, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Silenciar", style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (canWarn) {
                    Button(
                        onClick = { onIssueAction("WARN", targetInput, reasonInput); reasonInput = "" },
                        enabled = targetInput.trim().length >= 2,
                        colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = AbyssDeep),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Filled.Warning, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Advertir", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            if (!canBan && !canKick && !canMute && !canWarn) {
                Text(
                    text = "El creador aún no te ha activado permisos de sanción.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                    color = TextSecondary
                )
            }
        }

        // Right: Active & Recent Moderation Actions
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                Text("HISTORIAL DE SANCIONES (${actions.size})", style = MaterialTheme.typography.labelSmall, color = BioCyan)
            }
            if (actions.isEmpty()) {
                item {
                    Text("Sin sanciones registradas.", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = TextSecondary)
                }
            } else {
                items(actions, key = { it.docId }) { act ->
                    val badgeColor = when (act.actionType) {
                        "BAN" -> CoralDanger
                        "KICK" -> PlasmaOrange
                        "MUTE" -> BioCyan
                        else -> SunGold
                    }
                    Surface(
                        color = AbyssDeep.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = if (act.status == "ACTIVE") 0.65f else 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${act.actionType} • ${act.targetName} (${act.status})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.5.sp),
                                    color = badgeColor
                                )
                                Text(
                                    text = "${act.reason} • por ${act.actorName}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.sp),
                                    color = TextSecondary,
                                    maxLines = 2
                                )
                            }
                            if (act.status == "ACTIVE" && (isCreator || (act.actionType == "BAN" && canBan) || (act.actionType == "MUTE" && canMute))) {
                                OutlinedButton(
                                    onClick = { onLiftAction(act.docId) },
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text("Levantar", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = EmeraldHealth)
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
private fun ManageModeratorsTab(
    moderators: List<ModeratorRecord>,
    leaderboardPlayers: List<LeaderboardEntry>,
    onUpsertModerator: (String, String?, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onRemoveModerator: (String, String) -> Unit
) {
    var targetInput by remember { mutableStateOf("") }
    var canBan by remember { mutableStateOf(true) }
    var canKick by remember { mutableStateOf(true) }
    var canMute by remember { mutableStateOf(true) }
    var canWarn by remember { mutableStateOf(true) }
    var canCloseRooms by remember { mutableStateOf(true) }
    var canManageMaps by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1.08f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("ASIGNAR / EDITAR MODERADOR", style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp), color = SunGold)

            if (leaderboardPlayers.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(leaderboardPlayers.take(15), key = { it.userId }) { p ->
                        Surface(
                            color = AbyssDeep.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, if (targetInput == p.playerName) SunGold else Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier.height(36.dp).clickable { targetInput = p.playerName }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text(p.playerName, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = Color.White, maxLines = 1)
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = targetInput,
                onValueChange = { targetInput = it },
                label = { Text("Nombre o ID del jugador") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SunGold,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth().testTag("assign_mod_input")
            )

            Row(modifier = Modifier.fillMaxWidth()) {
                PermToggle("Banear", canBan, Modifier.weight(1f)) { canBan = it }
                PermToggle("Sacar", canKick, Modifier.weight(1f)) { canKick = it }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                PermToggle("Silenciar", canMute, Modifier.weight(1f)) { canMute = it }
                PermToggle("Advertir", canWarn, Modifier.weight(1f)) { canWarn = it }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                PermToggle("Cerrar salas", canCloseRooms, Modifier.weight(1f)) { canCloseRooms = it }
                PermToggle("Borrar mapas", canManageMaps, Modifier.weight(1f)) { canManageMaps = it }
            }

            Text(
                text = "Nota: Los moderadores nunca pueden generar monedas, gemas ni códigos.",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = EmeraldHealth
            )

            Button(
                onClick = {
                    onUpsertModerator(targetInput, targetInput, canBan, canKick, canMute, canWarn, canCloseRooms, canManageMaps)
                    targetInput = ""
                },
                enabled = targetInput.trim().length >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = AbyssDeep),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_mod_button")
            ) {
                Text("GUARDAR MODERADOR / ADMIN", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp))
            }
        }

        // Right: Active Moderators List
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text("MODERADORES ACTIVOS (${moderators.size})", style = MaterialTheme.typography.labelSmall, color = BioCyan)
            }
            if (moderators.isEmpty()) {
                item {
                    Text("Aún no has agregado moderadores.", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp), color = TextSecondary)
                }
            } else {
                items(moderators, key = { it.userId }) { m ->
                    val perms = buildList {
                        if (m.canBan) add("Ban")
                        if (m.canKick) add("Sacar")
                        if (m.canMute) add("Silenciar")
                        if (m.canWarn) add("Advertir")
                        if (m.canCloseRooms) add("Salas")
                        if (m.canManageMaps) add("Mapas")
                    }.joinToString(" • ").ifBlank { "Sin permisos" }

                    Surface(
                        color = AbyssDeep.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CoralDanger.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Admin:@${m.playerName}", style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp), color = CoralDanger)
                                Text(perms, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = Color.White.copy(alpha = 0.8f))
                            }
                            IconButton(onClick = { onRemoveModerator(m.userId, m.playerName) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Quitar moderador", tint = CoralDanger)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermToggle(
    label: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.clickable { onCheckedChange(!checked) }
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(checkedColor = BioCyan, checkmarkColor = AbyssDeep)
        )
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp), color = Color.White)
    }
}
