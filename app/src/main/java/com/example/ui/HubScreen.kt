package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.UserProfile
import com.example.game.MapCatalog
import com.example.game.OceanMapSpec
import com.example.game.RankCatalog
import com.example.game.SharkCatalog
import com.example.ui.theme.AbyssDeep
import com.example.ui.theme.BioCyan
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.GemAmethyst
import com.example.ui.theme.OceanCard
import com.example.ui.theme.PlasmaOrange
import com.example.ui.theme.SunGold
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun HubScreen(
    profile: UserProfile,
    selectedMap: OceanMapSpec,
    customMaps: List<OceanMapSpec>,
    activeTagKey: String,
    activeRoomLabel: String?,
    onlineCount: Int,
    pendingFriendCount: Int,
    canClaimDailyReward: Boolean,
    isCreator: Boolean,
    isModerator: Boolean,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    micEnabled: Boolean = false,
    isModMuted: Boolean = false,
    voiceLevel: Float = 0f,
    activeSpeakers: List<String> = emptyList(),
    onToggleMic: () -> Unit = {},
    onSelectMap: (OceanMapSpec) -> Unit,
    onCreateMapClick: () -> Unit,
    onProfileClick: () -> Unit,
    onSharkTap: () -> Unit,
    onPlayClick: () -> Unit,
    onShopClick: () -> Unit,
    onLeaderboardClick: () -> Unit,
    onDailyRewardsClick: () -> Unit,
    onCodesClick: () -> Unit,
    onModPanelClick: () -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shark = SharkCatalog.byId(profile.selectedSharkId)
    val playerRank = RankCatalog.currentRank(profile.totalKills)
    val allMaps = MapCatalog.allMaps + customMaps
    val biteLvl = (profile.sharkLevels["${shark.id}_bite"] ?: 1L).toInt().coerceIn(1, 10)
    val speedLvl = (profile.sharkLevels["${shark.id}_speed"] ?: 1L).toInt().coerceIn(1, 10)
    val boostLvl = (profile.sharkLevels["${shark.id}_boost"] ?: 1L).toInt().coerceIn(1, 10)

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_arena_bg)
    } else null

    val transition = rememberInfiniteTransition(label = "hub_ocean")
    val ambientPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient"
    )

    Box(modifier = modifier.fillMaxSize().background(AbyssDeep)) {
        AsyncImage(
            model = R.drawable.img_arena_bg,
            contentDescription = "Fondo oceánico HD",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = selectedMap.bgAlpha + 0.25f
        )

        // Map-themed ambient tint + rising particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(selectedMap.waterTop.copy(alpha = 0.55f), selectedMap.waterBottom.copy(alpha = 0.85f))
                )
            )
            for (i in 0 until 20) {
                val bx = ((i * 197 + 40) % size.width.toInt().coerceAtLeast(1)).toFloat() + sin(ambientPhase + i) * 16f
                val by = (size.height - ((ambientPhase * 70f + i * 110f) % (size.height + 60f)))
                drawCircle(
                    color = selectedMap.particleColor.copy(alpha = 0.35f),
                    radius = 2.5f + (i % 4) * 1.4f,
                    center = Offset(bx, by)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Top Compact Arcade Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FURIA ABISAL",
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp, letterSpacing = 2.sp),
                        color = selectedMap.accentColor
                    )
                    CurrencyPill(value = profile.coins, isGem = false)
                    CurrencyPill(value = profile.gems, isGem = true)
                    OnlineDotBadge(count = onlineCount)
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    // Profile quick button (Rank / Kills / Name / Tags)
                    Surface(
                        color = AbyssDeep.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, playerRank.color.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .height(40.dp)
                            .clickable(onClick = onProfileClick)
                            .testTag("open_profile_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "Perfil del jugador",
                                tint = playerRank.color,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "PERFIL",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = Color.White
                            )
                        }
                    }

                    // 7-Day Daily Rewards button with notification dot when ready
                    Box {
                        Surface(
                            color = (if (canClaimDailyReward) SunGold else OceanCard).copy(alpha = if (canClaimDailyReward) 0.28f else 0.72f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, if (canClaimDailyReward) SunGold else Color.White.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .height(40.dp)
                                .clickable(onClick = onDailyRewardsClick)
                                .testTag("open_daily_rewards_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarToday,
                                    contentDescription = "Recompensa 7 días",
                                    tint = if (canClaimDailyReward) SunGold else Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "7 DÍAS",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = Color.White
                                )
                            }
                        }
                        if (canClaimDailyReward) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(10.dp)
                                    .background(CoralDanger, CircleShape)
                            )
                        }
                    }

                    Surface(
                        color = (if (isCreator) SunGold else BioCyan).copy(alpha = 0.22f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, if (isCreator) SunGold else BioCyan),
                        modifier = Modifier
                            .height(40.dp)
                            .clickable(onClick = onCodesClick)
                            .testTag("open_codes_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isCreator) Icons.Filled.VerifiedUser else Icons.Filled.Redeem,
                                contentDescription = "Códigos",
                                tint = if (isCreator) SunGold else BioCyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (isCreator) "CREADOR" else "Códigos",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = Color.White
                            )
                        }
                    }

                    if (isCreator || isModerator) {
                        Surface(
                            color = CoralDanger.copy(alpha = 0.24f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, CoralDanger),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(40.dp)
                                .clickable(onClick = onModPanelClick)
                                .testTag("open_mod_panel_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = "Moderación",
                                    tint = CoralDanger,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "MOD",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = Color.White
                                )
                            }
                        }
                    }

                    VoiceMicButton(
                        micEnabled = micEnabled,
                        isModMuted = isModMuted,
                        voiceLevel = voiceLevel,
                        onClick = onToggleMic,
                        testTag = "hub_mic_button"
                    )

                    IconButton(onClick = onToggleMute, modifier = Modifier.testTag("toggle_mute_button")) {
                        Surface(
                            color = AbyssDeep.copy(alpha = 0.72f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, BioCyan.copy(alpha = 0.4f))
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Sonido",
                                tint = Color.White,
                                modifier = Modifier.padding(7.dp).size(18.dp)
                            )
                        }
                    }

                    IconButton(onClick = onSignOutClick, modifier = Modifier.testTag("sign_out_button")) {
                        Surface(
                            color = AbyssDeep.copy(alpha = 0.72f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, CoralDanger.copy(alpha = 0.45f))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = stringResource(R.string.sign_out),
                                tint = CoralDanger,
                                modifier = Modifier.padding(7.dp).size(18.dp)
                            )
                        }
                    }
                }
            }

            if (activeSpeakers.isNotEmpty()) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    VoiceTalkingPill(
                        speakers = activeSpeakers,
                        modifier = Modifier.align(Alignment.CenterEnd).padding(top = 2.dp)
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            // Main Wide Landscape Split Layout
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // LEFT: Live Giant HD Shark Showcase + 5-Map Carousel
                Column(
                    modifier = Modifier.weight(1.22f).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clickable(onClick = onSharkTap),
                            contentAlignment = Alignment.Center
                        ) {
                            SharkLivePreview(
                                spec = shark,
                                scaleMultiplier = 1.25f,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RarityBadge(rarity = shark.rarity)
                            Text(
                                text = shark.name.uppercase(),
                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                                color = Color.White
                            )
                        }
                        Surface(
                            color = AbyssDeep.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, playerRank.color.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .clickable(onClick = onProfileClick)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PlayerTagPill(
                                    tagKey = activeTagKey,
                                    displayName = profile.displayName,
                                    isCreator = isCreator
                                )
                                if (!RankCatalog.tagIncludesName(activeTagKey, isCreator)) {
                                    Text(
                                        text = profile.displayName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                                RankPill(rank = playerRank)
                                Text(
                                    text = "• ${formatCompactNumber(profile.totalKills)} bajas",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    // Clean "+ Mapa" button (removed map carousel cards as requested)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = EmeraldHealth.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.6.dp, EmeraldHealth),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable(onClick = onCreateMapClick)
                                .testTag("create_map_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.AddLocationAlt, contentDescription = "Crear mapa", tint = EmeraldHealth, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "+ Crear Mapa",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // RIGHT: Sleek Glass Control Deck
                Surface(
                    color = OceanCard.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, shark.rarity.color.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(0.95f).fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp).fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(shark.power.color.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.Bolt, null, tint = shark.power.color, modifier = Modifier.size(18.dp))
                                Column {
                                    Text(
                                        text = "PODER: ${shark.power.title.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = shark.power.color
                                    )
                                    Text(
                                        text = shark.power.description,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 10.5.sp),
                                        color = Color.White.copy(alpha = 0.88f),
                                        maxLines = 1
                                    )
                                }
                            }

                            val effHp = shark.effectiveHp(biteLvl, boostLvl).toInt()
                            val effDmg = shark.effectiveDamage(biteLvl).toInt()
                            val effSpd = shark.effectiveSpeed(speedLvl).toInt()
                            val effBoost = shark.effectiveBoost(boostLvl).toInt()

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatBarRow("VIDA", "$effHp", effHp / 1500f, EmeraldHealth, Modifier.weight(1f))
                                StatBarRow("DAÑO", "$effDmg", effDmg / 480f, CoralDanger, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatBarRow("VEL", "$effSpd", effSpd / 750f, BioCyan, Modifier.weight(1f))
                                StatBarRow("TURBO", "$effBoost", effBoost / 400f, PlasmaOrange, Modifier.weight(1f))
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (activeRoomLabel != null) {
                                Surface(
                                    color = BioCyan.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, BioCyan.copy(alpha = 0.55f)),
                                    modifier = Modifier.fillMaxWidth().clickable(onClick = onLeaderboardClick)
                                ) {
                                    Text(
                                        text = "Sala: $activeRoomLabel",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = BioCyan,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Button(
                                onClick = onPlayClick,
                                colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = AbyssDeep),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("play_hunt_button")
                            ) {
                                Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(26.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${stringResource(R.string.play_hunt)} • ${selectedMap.name.split(" ").first()}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
                                    maxLines = 1
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = onShopClick,
                                    border = BorderStroke(1.4.dp, BioCyan.copy(alpha = 0.85f)),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                    modifier = Modifier.weight(1f).height(46.dp).testTag("open_shop_button")
                                ) {
                                    Icon(Icons.Filled.Storefront, null, tint = BioCyan, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "TIENDA ${profile.unlockedSharkIds.size}/10",
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                }
                                OutlinedButton(
                                    onClick = onLeaderboardClick,
                                    border = BorderStroke(1.4.dp, GemAmethyst.copy(alpha = 0.85f)),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp),
                                    modifier = Modifier.weight(1f).height(46.dp).testTag("open_leaderboard_button")
                                ) {
                                    Icon(Icons.Filled.EmojiEvents, null, tint = GemAmethyst, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (pendingFriendCount > 0) "AMIGOS ($pendingFriendCount!)" else "ONLINE",
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                                        color = if (pendingFriendCount > 0) SunGold else Color.White,
                                        maxLines = 1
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
