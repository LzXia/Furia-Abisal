package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.UserProfile
import com.example.game.RankCatalog
import com.example.game.SharkCatalog
import com.example.ui.theme.AbyssDeep
import com.example.ui.theme.BioCyan
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.GemAmethyst
import com.example.ui.theme.OceanCard
import com.example.ui.theme.SunGold
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.GameViewModel

@Composable
fun PlayerProfileDialog(
    profile: UserProfile,
    isCreator: Boolean,
    isModerator: Boolean = false,
    activeTagKey: String,
    onUpdateName: (String) -> Unit,
    onSelectTag: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val shark = remember(profile.selectedSharkId) { SharkCatalog.byId(profile.selectedSharkId) }
    val currentRank = remember(profile.totalKills) { RankCatalog.currentRank(profile.totalKills) }
    val nextRank = remember(profile.totalKills) { RankCatalog.nextRank(profile.totalKills) }
    val rankProgress = remember(profile.totalKills) { RankCatalog.progressToNext(profile.totalKills) }
    val availableTags = remember(isCreator, isModerator) { RankCatalog.allowedTags(isCreator, isModerator) }

    var nameInput by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    val isFirstChangeFree = profile.nameChangesUsed == 0L
    val changeCost = if (isFirstChangeFree) 0L else GameViewModel.NAME_CHANGE_GEM_COST
    val canAffordChange = isFirstChangeFree || profile.gems >= changeCost

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = OceanCard,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.6.dp, currentRank.color.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.88f)
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlayerTagPill(
                            tagKey = activeTagKey,
                            displayName = profile.displayName,
                            isCreator = isCreator
                        )
                        if (!RankCatalog.tagIncludesName(activeTagKey, isCreator)) {
                            Text(
                                text = profile.displayName.uppercase(),
                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 18.sp),
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                        RankPill(rank = currentRank)
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_profile_dialog")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = Color.White)
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Scrollable Split Landscape Content
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // LEFT: Live Shark Preview + Rank Progression + Kills & Stats
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .background(
                                Brush.verticalGradient(listOf(AbyssDeep.copy(alpha = 0.78f), OceanCard)),
                                RoundedCornerShape(16.dp)
                            )
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            SharkLivePreview(
                                spec = shark,
                                scaleMultiplier = 1.05f,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Rank Bar
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "RANGO: ${currentRank.title.uppercase()}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = currentRank.color
                                )
                                Text(
                                    text = if (nextRank != null) "${profile.totalKills}/${nextRank.minKills} bajas" else "MÁXIMO",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = TextSecondary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { rankProgress },
                                color = currentRank.color,
                                trackColor = Color.White.copy(alpha = 0.14f),
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                            )
                            if (nextRank != null) {
                                Text(
                                    text = "Siguiente: ${nextRank.title} (${nextRank.minKills} asesinatos)",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.sp),
                                    color = TextSecondary
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        // Key Player Stats Grid
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ProfileStatTile(
                                label = "ASESINATOS",
                                value = formatCompactNumber(profile.totalKills),
                                icon = Icons.Filled.GpsFixed,
                                accent = CoralDanger,
                                modifier = Modifier.weight(1f)
                            )
                            ProfileStatTile(
                                label = "RÉCORD",
                                value = formatCompactNumber(profile.highScore),
                                icon = Icons.Filled.EmojiEvents,
                                accent = SunGold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ProfileStatTile(
                                label = "TIBURONES",
                                value = "${profile.unlockedSharkIds.size}/10",
                                icon = Icons.Filled.Star,
                                accent = BioCyan,
                                modifier = Modifier.weight(1f)
                            )
                            ProfileStatTile(
                                label = "RACHA",
                                value = "Día ${profile.streakDays}/7",
                                icon = Icons.Filled.MonetizationOn,
                                accent = EmeraldHealth,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // RIGHT: Name Change (Free first, then 300 Gems) + Dynamic TAG Selector
                    Column(
                        modifier = Modifier
                            .weight(1.15f)
                            .padding(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Change Name Card
                        Surface(
                            color = AbyssDeep.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (isFirstChangeFree) EmeraldHealth.copy(alpha = 0.6f) else GemAmethyst.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Filled.Edit, null, tint = BioCyan, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "CAMBIAR NOMBRE",
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                                            color = Color.White
                                        )
                                    }
                                    Surface(
                                        color = (if (isFirstChangeFree) EmeraldHealth else GemAmethyst).copy(alpha = 0.22f),
                                        shape = RoundedCornerShape(50),
                                        border = BorderStroke(1.dp, if (isFirstChangeFree) EmeraldHealth else GemAmethyst)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (!isFirstChangeFree) {
                                                Icon(Icons.Filled.Diamond, null, tint = GemAmethyst, modifier = Modifier.size(12.dp))
                                            }
                                            Text(
                                                text = if (isFirstChangeFree) "GRATIS (1er cambio)" else "300 GEMAS",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                                color = if (isFirstChangeFree) EmeraldHealth else Color.White
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = nameInput,
                                    onValueChange = { if (it.length <= 24) nameInput = it },
                                    singleLine = true,
                                    placeholder = { Text("Ej: LegenD", fontSize = 12.sp) },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = BioCyan,
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White
                                    ),
                                    modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                                )

                                if (isCreator && activeTagKey == "CREADOR") {
                                    Text(
                                        text = "Vista previa de tu TAG: Creador:${nameInput.trim().ifBlank { "LzSunsh" }}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = SunGold
                                    )
                                }

                                Button(
                                    onClick = { onUpdateName(nameInput) },
                                    enabled = canAffordChange && nameInput.trim().length >= 2 && nameInput.trim() != profile.displayName,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isFirstChangeFree) EmeraldHealth else GemAmethyst,
                                        contentColor = AbyssDeep
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_save_name_button")
                                ) {
                                    Text(
                                        text = if (isFirstChangeFree) "GUARDAR NOMBRE GRATIS"
                                        else if (canAffordChange) "CAMBIAR POR 300 GEMAS"
                                        else "FALTAN GEMAS (${profile.gems}/300)",
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp)
                                    )
                                }
                            }
                        }

                        // TAG Selector Card
                        Surface(
                            color = AbyssDeep.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, SunGold.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.Verified, null, tint = SunGold, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "ELIGE TU TAG ONLINE",
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                                        color = Color.White
                                    )
                                }
                                Text(
                                    text = when {
                                        isCreator -> "Como creador tienes acceso exclusivo a Creador:<tu nombre> y Admin:@<tu nombre> (se actualizan solos al cambiar tu nombre)."
                                        isModerator -> "Como moderador puedes equipar Admin:@<tu nombre> (sin poderes para generar monedas ni gemas)."
                                        else -> "Los tags Creador y Admin son exclusivos. Elige un tag público para el Ranking y la Arena."
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.5.sp),
                                    color = TextSecondary
                                )

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(vertical = 2.dp)
                                ) {
                                    items(availableTags) { tagKey ->
                                        val isSelected = activeTagKey == tagKey
                                        val accent = RankCatalog.tagColor(tagKey, isCreator)
                                        val label = RankCatalog.formatTag(tagKey, profile.displayName, isCreator)
                                        Surface(
                                            color = if (isSelected) accent.copy(alpha = 0.28f) else OceanCard,
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) accent else accent.copy(alpha = 0.45f)),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .clickable { onSelectTag(tagKey) }
                                                .testTag("tag_chip_$tagKey")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 14.dp)
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = if (isSelected) Color.White else accent,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Rank Ladder Preview
                        Surface(
                            color = AbyssDeep.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("ESCALERA DE RANGOS", style = MaterialTheme.typography.labelSmall, color = BioCyan)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(RankCatalog.tiers) { tier ->
                                        val reached = profile.totalKills >= tier.minKills
                                        Surface(
                                            color = tier.color.copy(alpha = if (reached) 0.22f else 0.06f),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, tier.color.copy(alpha = if (reached) 0.7f else 0.2f))
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    text = tier.title,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                                    color = if (reached) tier.color else TextSecondary
                                                )
                                                Text(
                                                    text = "${tier.minKills}+",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                                    color = Color.White.copy(alpha = if (reached) 0.9f else 0.45f)
                                                )
                                            }
                                        }
                                    }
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
private fun ProfileStatTile(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = OceanCard.copy(alpha = 0.85f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = TextSecondary, maxLines = 1)
                Text(value, style = MaterialTheme.typography.titleMedium.copy(fontSize = 12.5.sp), color = Color.White, maxLines = 1)
            }
        }
    }
}

@Composable
fun PlayerTagPill(
    tagKey: String,
    displayName: String,
    isCreator: Boolean = false,
    modifier: Modifier = Modifier
) {
    val label = RankCatalog.formatTag(tagKey, displayName, isCreator)
    val isGoldenCreator = tagKey == "CREADOR" || (isCreator && tagKey.isBlank())
    val accent = RankCatalog.tagColor(tagKey, isCreator)

    if (isGoldenCreator) {
        val transition = rememberInfiniteTransition(label = "creator_gold_tag")
        val shimmerOffset by transition.animateFloat(
            initialValue = -120f,
            targetValue = 320f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer"
        )
        val pulse by transition.animateFloat(
            initialValue = 0.65f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse"
        )
        val goldBrush = Brush.linearGradient(
            colors = listOf(
                Color(0xFFD99000),
                Color(0xFFFFD54F),
                Color(0xFFFFF8DC),
                Color(0xFFFFB300),
                Color(0xFFD99000)
            ),
            start = androidx.compose.ui.geometry.Offset(shimmerOffset, 0f),
            end = androidx.compose.ui.geometry.Offset(shimmerOffset + 140f, 40f)
        )
        Surface(
            color = Color.Transparent,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.5.dp, Color(0xFFFFEA00).copy(alpha = pulse)),
            modifier = modifier
                .clip(RoundedCornerShape(50))
                .background(goldBrush, RoundedCornerShape(50))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = Color(0xFF3E2700),
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                    color = Color(0xFF2B1B00),
                    maxLines = 1
                )
            }
        }
    } else {
        Surface(
            color = accent.copy(alpha = 0.22f),
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, accent),
            modifier = modifier
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
fun RankPill(
    rank: RankCatalog.RankTier,
    modifier: Modifier = Modifier
) {
    Surface(
        color = rank.color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, rank.color.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Text(
            text = rank.title.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
            color = rank.color,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}
