package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.UserProfile
import com.example.ui.theme.AbyssDeep
import com.example.ui.theme.BioCyan
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.GemAmethyst
import com.example.ui.theme.OceanCard
import com.example.ui.theme.SunGold
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.GameViewModel

@Composable
fun DailyRewardsDialog(
    profile: UserProfile,
    canClaimToday: Boolean,
    targetDay: Int,
    onClaim: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = OceanCard,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, SunGold.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .background(Brush.verticalGradient(listOf(OceanCard, AbyssDeep)))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.CalendarToday, null, tint = SunGold, modifier = Modifier.size(22.dp))
                        Column {
                            Text(
                                text = "RECOMPENSA DIARIA x7 DÍAS",
                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 18.sp),
                                color = SunGold
                            )
                            Text(
                                text = if (canClaimToday) "¡Tu premio del Día $targetDay está listo!" else "Vuelve mañana para seguir tu racha",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (canClaimToday) EmeraldHealth else TextSecondary
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("daily_rewards_close")) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = Color.White)
                    }
                }

                // 7-day horizontal reward grid ideal for landscape mode
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GameViewModel.DAILY_REWARDS.forEach { reward ->
                        val isClaimed = if (canClaimToday) {
                            reward.day < targetDay
                        } else {
                            reward.day <= targetDay
                        }
                        val isToday = canClaimToday && reward.day == targetDay
                        val borderColor = when {
                            isToday -> SunGold
                            isClaimed -> EmeraldHealth.copy(alpha = 0.7f)
                            else -> Color.White.copy(alpha = 0.16f)
                        }
                        val bgColor = when {
                            isToday -> SunGold.copy(alpha = 0.22f)
                            isClaimed -> EmeraldHealth.copy(alpha = 0.14f)
                            else -> AbyssDeep.copy(alpha = 0.75f)
                        }
                        Surface(
                            color = bgColor,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(if (isToday) 2.dp else 1.dp, borderColor),
                            modifier = Modifier
                                .weight(if (reward.day == 7) 1.2f else 1f)
                                .height(98.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "DÍA ${reward.day}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isToday) SunGold else Color.White
                                )
                                if (isClaimed) {
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = "Reclamado",
                                        tint = EmeraldHealth,
                                        modifier = Modifier.size(28.dp)
                                    )
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.MonetizationOn, null, tint = SunGold, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(2.dp))
                                            Text(
                                                text = "+${reward.coins}",
                                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp),
                                                color = Color.White,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                        if (reward.gems > 0L) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Filled.Diamond, null, tint = GemAmethyst, modifier = Modifier.size(13.dp))
                                                Spacer(Modifier.width(2.dp))
                                                Text(
                                                    text = "+${reward.gems}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = GemAmethyst
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = when {
                                        isClaimed -> "Listo"
                                        isToday -> "HOY"
                                        else -> "Pronto"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = when {
                                        isClaimed -> EmeraldHealth
                                        isToday -> SunGold
                                        else -> TextSecondary
                                    }
                                )
                            }
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Button(
                        onClick = onClaim,
                        enabled = canClaimToday,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SunGold,
                            contentColor = AbyssDeep,
                            disabledContainerColor = BioCyan.copy(alpha = 0.16f),
                            disabledContentColor = TextSecondary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(48.dp)
                            .testTag("claim_daily_reward_button")
                    ) {
                        Text(
                            text = if (canClaimToday) "RECLAMAR DÍA $targetDay" else "RECOMPENSA RECLAMADA",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
