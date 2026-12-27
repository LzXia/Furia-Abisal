package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.game.SharkCatalog
import com.example.game.SharkRarity
import com.example.game.SharkSpec
import com.example.ui.theme.AbyssDeep
import com.example.ui.theme.BioCyan
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.GemAmethyst
import com.example.ui.theme.OceanCard
import com.example.ui.theme.OceanSurface
import com.example.ui.theme.PlasmaOrange
import com.example.ui.theme.SunGold
import com.example.ui.theme.TextSecondary

@Composable
fun SharkShopScreen(
    profile: UserProfile,
    onBack: () -> Unit,
    onBuyOrEquip: (SharkSpec) -> Unit,
    onUpgrade: (SharkSpec, String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var selectedRarity by remember { mutableStateOf<SharkRarity?>(null) }
    val sharks = remember(selectedRarity) {
        if (selectedRarity == null) SharkCatalog.allSharks
        else SharkCatalog.allSharks.filter { it.rarity == selectedRarity }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(OceanSurface, AbyssDeep)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Header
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
                    modifier = Modifier.testTag("shop_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.nav_back),
                        tint = Color.White
                    )
                }
                Text(
                    text = "TIENDA DE TIBURONES (${profile.unlockedSharkIds.size}/10)",
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 19.sp),
                    color = Color.White
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(end = 10.dp)
            ) {
                CurrencyPill(value = profile.coins, isGem = false)
                CurrencyPill(value = profile.gems, isGem = true)
            }
        }

        // Rarity filter chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 4.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedRarity == null,
                    onClick = { selectedRarity = null },
                    label = { Text("Todos (10)", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BioCyan.copy(alpha = 0.25f),
                        selectedLabelColor = BioCyan
                    )
                )
            }
            items(SharkRarity.entries) { rarity ->
                FilterChip(
                    selected = selectedRarity == rarity,
                    onClick = { selectedRarity = rarity },
                    label = { Text(rarity.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = rarity.color.copy(alpha = 0.25f),
                        selectedLabelColor = rarity.color
                    )
                )
            }
        }

        // 2-Column Landscape Shark & Creature Grid!
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(sharks, key = { it.id }) { shark ->
                val isUnlocked = shark.id in profile.unlockedSharkIds
                val isEquipped = shark.id == profile.selectedSharkId
                val biteLvl = (profile.sharkLevels["${shark.id}_bite"] ?: 1L).toInt().coerceIn(1, 10)
                val speedLvl = (profile.sharkLevels["${shark.id}_speed"] ?: 1L).toInt().coerceIn(1, 10)
                val boostLvl = (profile.sharkLevels["${shark.id}_boost"] ?: 1L).toInt().coerceIn(1, 10)
                val canAfford = profile.coins >= shark.coinCost && profile.gems >= shark.gemCost

                SharkShopCard(
                    shark = shark,
                    isUnlocked = isUnlocked,
                    isEquipped = isEquipped,
                    canAfford = canAfford,
                    biteLvl = biteLvl,
                    speedLvl = speedLvl,
                    boostLvl = boostLvl,
                    coins = profile.coins,
                    onBuyOrEquip = { onBuyOrEquip(shark) },
                    onUpgrade = { stat -> onUpgrade(shark, stat) }
                )
            }
        }
    }
}

@Composable
private fun SharkShopCard(
    shark: SharkSpec,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    canAfford: Boolean,
    biteLvl: Int,
    speedLvl: Int,
    boostLvl: Int,
    coins: Long,
    onBuyOrEquip: () -> Unit,
    onUpgrade: (String) -> Unit
) {
    Surface(
        color = OceanCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (isEquipped) 2.dp else 1.dp,
            color = if (isEquipped) SunGold else shark.rarity.color.copy(alpha = 0.5f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(AbyssDeep, shark.primaryColor.copy(alpha = 0.35f), AbyssDeep)
                        )
                    )
            ) {
                if (shark.cardBannerRes != null) {
                    val previewPainter = if (LocalInspectionMode.current) {
                        painterResource(shark.cardBannerRes)
                    } else null
                    AsyncImage(
                        model = shark.cardBannerRes,
                        contentDescription = shark.name,
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(Brush.verticalGradient(listOf(Color.Transparent, AbyssDeep.copy(alpha = 0.68f))))
                    )
                } else {
                    SharkLivePreview(
                        spec = shark,
                        scaleMultiplier = 0.88f,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RarityBadge(rarity = shark.rarity)
                    Surface(
                        color = AbyssDeep.copy(alpha = 0.82f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, SunGold.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "ORO x${shark.goldMultiplier}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = SunGold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = shark.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = Color.White,
                    maxLines = 1
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = shark.power.color, modifier = Modifier.size(13.dp))
                    Text(
                        text = shark.power.title,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = shark.power.color,
                        maxLines = 1
                    )
                }
            }

            val effHp = shark.effectiveHp(biteLvl, boostLvl).toInt()
            val effDmg = shark.effectiveDamage(biteLvl).toInt()
            val effSpd = shark.effectiveSpeed(speedLvl).toInt()
            val effBoost = shark.effectiveBoost(boostLvl).toInt()

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatBarRow("HP", "$effHp", effHp / 1500f, EmeraldHealth, Modifier.weight(1f))
                StatBarRow("DAÑO", "$effDmg", effDmg / 480f, CoralDanger, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatBarRow("VEL", "$effSpd", effSpd / 750f, BioCyan, Modifier.weight(1f))
                StatBarRow("TURBO", "$effBoost", effBoost / 400f, PlasmaOrange, Modifier.weight(1f))
            }

            if (isUnlocked) {
                Button(
                    onClick = onBuyOrEquip,
                    enabled = !isEquipped,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isEquipped) EmeraldHealth.copy(alpha = 0.25f) else BioCyan,
                        contentColor = if (isEquipped) EmeraldHealth else AbyssDeep,
                        disabledContainerColor = EmeraldHealth.copy(alpha = 0.2f),
                        disabledContentColor = EmeraldHealth
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(40.dp).testTag("equip_${shark.id}")
                ) {
                    if (isEquipped) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.label_equipped), style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp))
                    } else {
                        Text(stringResource(R.string.action_equip), style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp))
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    UpgradeMiniButton("Mord", biteLvl, shark.upgradeCost(biteLvl), biteLvl < 10 && coins >= shark.upgradeCost(biteLvl), { onUpgrade("bite") }, Modifier.weight(1f))
                    UpgradeMiniButton("Vel", speedLvl, shark.upgradeCost(speedLvl), speedLvl < 10 && coins >= shark.upgradeCost(speedLvl), { onUpgrade("speed") }, Modifier.weight(1f))
                    UpgradeMiniButton("Turb", boostLvl, shark.upgradeCost(boostLvl), boostLvl < 10 && coins >= shark.upgradeCost(boostLvl), { onUpgrade("boost") }, Modifier.weight(1f))
                }
            } else {
                Button(
                    onClick = onBuyOrEquip,
                    enabled = canAfford,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SunGold,
                        contentColor = AbyssDeep,
                        disabledContainerColor = Color.White.copy(alpha = 0.12f),
                        disabledContentColor = TextSecondary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(40.dp).testTag("buy_${shark.id}")
                ) {
                    Icon(Icons.Filled.MonetizationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(formatCompactNumber(shark.coinCost), style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp))
                    if (shark.gemCost > 0L) {
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            Icons.Filled.Diamond,
                            contentDescription = null,
                            tint = if (canAfford) GemAmethyst else TextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text("${shark.gemCost}", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp))
                    }
                }
            }
        }
    }
}

@Composable
private fun UpgradeMiniButton(
    label: String,
    level: Int,
    cost: Long,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
        border = BorderStroke(1.dp, if (enabled) BioCyan.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.15f)),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier.height(40.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Upgrade, contentDescription = null, modifier = Modifier.size(10.dp))
                Text("$label N$level", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp), maxLines = 1)
            }
            Text(
                text = if (level >= 10) "MÁX" else formatCompactNumber(cost),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                color = if (level >= 10) EmeraldHealth else SunGold
            )
        }
    }
}
