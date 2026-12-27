package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CodeParser
import com.example.data.LeaderboardEntry
import com.example.data.PromoCodeRecord
import com.example.ui.theme.AbyssDeep
import com.example.ui.theme.BioCyan
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.GemAmethyst
import com.example.ui.theme.OceanCard
import com.example.ui.theme.OceanSurface
import com.example.ui.theme.SunGold
import com.example.ui.theme.TextSecondary

@Composable
fun CodesAndCreatorDialog(
    isCreator: Boolean,
    creatorCodes: List<PromoCodeRecord>,
    leaderboardPlayers: List<LeaderboardEntry>,
    onRedeemCode: (String) -> Unit,
    onCreateCode: (String) -> Unit,
    onSendDarId: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var selectedTab by remember { mutableIntStateOf(0) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = OceanCard,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, if (isCreator) SunGold.copy(alpha = 0.7f) else BioCyan.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .heightIn(max = 360.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (isCreator) Icons.Filled.VerifiedUser else Icons.Filled.Redeem,
                            contentDescription = null,
                            tint = if (isCreator) SunGold else BioCyan,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = if (isCreator) "CÓDIGOS Y PANEL CREADOR" else "CANJEAR CÓDIGOS",
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 18.sp),
                            color = Color.White
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = Color.White)
                    }
                }

                if (isCreator) {
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = OceanSurface.copy(alpha = 0.7f),
                        contentColor = SunGold,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("Canjear", style = MaterialTheme.typography.labelSmall) }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("Generador Códigos", style = MaterialTheme.typography.labelSmall) }
                        )
                        Tab(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            text = { Text("DAR_ID", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                when {
                    selectedTab == 0 || !isCreator -> RedeemCodeTab(onRedeemCode)
                    selectedTab == 1 -> CreatorCodeGeneratorTab(
                        creatorCodes = creatorCodes,
                        onCreateCode = onCreateCode,
                        onCopy = { text -> clipboard.setText(AnnotatedString(text)) }
                    )
                    else -> CreatorDarIdTab(
                        leaderboardPlayers = leaderboardPlayers,
                        onSendDarId = onSendDarId
                    )
                }
            }
        }
    }
}

@Composable
private fun RedeemCodeTab(onRedeemCode: (String) -> Unit) {
    var codeInput by remember { mutableStateOf("") }
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Ingresa un código del creador (ej: Lz23-345-xay=500000coins o ...=500000gemas):",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        OutlinedTextField(
            value = codeInput,
            onValueChange = { codeInput = it },
            singleLine = true,
            label = { Text("Código") },
            placeholder = { Text("Lz23-345-xay=500000coins") },
            modifier = Modifier.fillMaxWidth().testTag("redeem_code_input")
        )
        Button(
            onClick = {
                if (codeInput.isNotBlank()) {
                    onRedeemCode(codeInput)
                    codeInput = ""
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = BioCyan, contentColor = AbyssDeep),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("redeem_code_button")
        ) {
            Icon(Icons.Filled.Redeem, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("CANJEAR RECOMPENSA", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun CreatorCodeGeneratorTab(
    creatorCodes: List<PromoCodeRecord>,
    onCreateCode: (String) -> Unit,
    onCopy: (String) -> Unit
) {
    var rawCode by remember { mutableStateOf("Lz23-345-xay=500000coins") }
    var rewardType by remember { mutableStateOf("COINS") }
    var amountText by remember { mutableStateOf("500000") }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1.25f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = rewardType == "COINS",
                    onClick = {
                        rewardType = "COINS"
                        val amt = amountText.toLongOrNull() ?: 500000L
                        rawCode = CodeParser.generateRandomCode("COINS", amt)
                    },
                    label = { Text("Coins", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = { Icon(Icons.Filled.MonetizationOn, null, tint = SunGold, modifier = Modifier.size(14.dp)) }
                )
                FilterChip(
                    selected = rewardType == "GEMS",
                    onClick = {
                        rewardType = "GEMS"
                        val amt = amountText.toLongOrNull() ?: 50000L
                        rawCode = CodeParser.generateRandomCode("GEMS", amt)
                    },
                    label = { Text("Gemas", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = { Icon(Icons.Filled.Diamond, null, tint = GemAmethyst, modifier = Modifier.size(14.dp)) }
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() }.take(8) },
                    singleLine = true,
                    label = { Text("Cant.") },
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = rawCode,
                onValueChange = { rawCode = it },
                singleLine = true,
                label = { Text("Código a crear (=número coins/gemas)") },
                modifier = Modifier.fillMaxWidth().testTag("creator_code_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val amt = (amountText.toLongOrNull() ?: 500000L).coerceAtLeast(1L)
                        rawCode = CodeParser.generateRandomCode(rewardType, amt)
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(16.dp), tint = SunGold)
                    Spacer(Modifier.width(4.dp))
                    Text("Aleatorio", style = MaterialTheme.typography.labelSmall, color = Color.White)
                }
                Button(
                    onClick = { onCreateCode(rawCode) },
                    colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = AbyssDeep),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1.2f).height(48.dp).testTag("create_code_button")
                ) {
                    Text("CREAR CÓDIGO", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp))
                }
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Creados (${creatorCodes.size})",
                style = MaterialTheme.typography.labelSmall,
                color = SunGold
            )
            Spacer(Modifier.height(4.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(165.dp)
                    .background(AbyssDeep.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(creatorCodes, key = { it.docId }) { code ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(OceanSurface, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = code.displayCode,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = Color.White,
                                maxLines = 1
                            )
                            Text(
                                text = "+${code.amount} ${if (code.rewardType == "GEMS") "gemas" else "coins"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = if (code.rewardType == "GEMS") GemAmethyst else SunGold
                            )
                        }
                        IconButton(onClick = { onCopy(code.displayCode) }) {
                            Icon(Icons.Filled.ContentCopy, "Copiar", tint = BioCyan, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatorDarIdTab(
    leaderboardPlayers: List<LeaderboardEntry>,
    onSendDarId: (String) -> Unit
) {
    var command by remember { mutableStateOf("DAR_ID:yoserNOOB cantidad: 2000coins, 200gemas") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Envía monedas y gemas directo a cualquier jugador online:",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        OutlinedTextField(
            value = command,
            onValueChange = { command = it },
            singleLine = true,
            label = { Text("Comando DAR_ID") },
            modifier = Modifier.fillMaxWidth().testTag("dar_id_input")
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leaderboardPlayers.take(3).forEach { player ->
                FilterChip(
                    selected = false,
                    onClick = {
                        command = "DAR_ID:${player.playerName} cantidad: 2000coins, 200gemas"
                    },
                    label = { Text(player.playerName, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)) }
                )
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = { onSendDarId(command) },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldHealth, contentColor = AbyssDeep),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(48.dp).testTag("send_dar_id_button")
            ) {
                Icon(Icons.Filled.Send, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text("ENVIAR DAR_ID", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp))
            }
        }
    }
}
