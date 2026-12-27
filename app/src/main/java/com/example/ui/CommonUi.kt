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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.SharkRarity
import com.example.game.SharkRenderer.drawShark
import com.example.game.SharkSpec
import com.example.ui.theme.AbyssDeep
import com.example.ui.theme.BioCyan
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.GemAmethyst
import com.example.ui.theme.OceanCard
import com.example.ui.theme.SunGold
import com.example.ui.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun CurrencyPill(
    value: Long,
    isGem: Boolean,
    modifier: Modifier = Modifier
) {
    val accent = if (isGem) GemAmethyst else SunGold
    Surface(
        modifier = modifier,
        color = AbyssDeep.copy(alpha = 0.78f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (isGem) Icons.Filled.Diamond else Icons.Filled.MonetizationOn,
                contentDescription = if (isGem) "Gemas" else "Monedas",
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = formatCompactNumber(value),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
fun RarityBadge(rarity: SharkRarity, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = rarity.color.copy(alpha = 0.22f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, rarity.color.copy(alpha = 0.85f))
    ) {
        Text(
            text = rarity.label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = rarity.color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun StatBarRow(
    label: String,
    valueText: String,
    progress: Float,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.12f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0.04f, 1f))
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(listOf(barColor.copy(alpha = 0.7f), barColor))
                    )
            )
        }
    }
}

@Composable
fun SharkLivePreview(
    spec: SharkSpec,
    modifier: Modifier = Modifier,
    scaleMultiplier: Float = 1.0f,
    animateJaw: Boolean = true
) {
    val transition = rememberInfiniteTransition(label = "shark_preview_${spec.id}")
    val swimPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "swim"
    )
    val context = LocalContext.current
    val spriteBitmap = remember(spec.spriteRes) {
        try {
            ImageBitmap.imageResource(context.resources, spec.spriteRes)
        } catch (_: Exception) {
            null
        }
    }
    Canvas(modifier = modifier) {
        val bobY = sin(swimPhase) * (size.height * 0.038f)
        val autoScale = (size.width / 258f) * scaleMultiplier * (0.86f + spec.bodyScale * 0.14f)
        val jaw = if (animateJaw) (sin(swimPhase * 0.5f) * 0.5f + 0.5f) * 0.55f else 0.12f
        drawShark(
            spec = spec,
            centerX = size.width * 0.50f,
            centerY = size.height * 0.52f + bobY,
            headingRad = -0.02f + sin(swimPhase) * 0.025f,
            scale = autoScale,
            swimPhase = swimPhase,
            jawOpen = jaw,
            isBoosting = spec.tier >= 6,
            spriteBitmap = spriteBitmap
        )
    }
}

@Composable
fun OnlineDotBadge(count: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = AbyssDeep.copy(alpha = 0.78f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, BioCyan.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF00E676))
            )
            Text(
                text = "$count online",
                style = MaterialTheme.typography.labelSmall,
                color = BioCyan
            )
        }
    }
}

@Composable
fun OceanAmbientPanel(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        color = OceanCard.copy(alpha = 0.86f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, BioCyan.copy(alpha = 0.28f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}

@Composable
fun VoiceMicButton(
    micEnabled: Boolean,
    isModMuted: Boolean,
    voiceLevel: Float,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val activeColor = when {
        isModMuted -> CoralDanger
        micEnabled && voiceLevel > 0.14f -> EmeraldHealth
        micEnabled -> BioCyan
        else -> Color.White.copy(alpha = 0.45f)
    }
    val bgColor = when {
        isModMuted -> CoralDanger.copy(alpha = 0.24f)
        micEnabled && voiceLevel > 0.14f -> EmeraldHealth.copy(alpha = 0.30f)
        micEnabled -> BioCyan.copy(alpha = 0.22f)
        else -> AbyssDeep.copy(alpha = 0.72f)
    }
    val borderWidth = if (micEnabled && voiceLevel > 0.14f) 2.2.dp else 1.2.dp

    IconButton(
        onClick = onClick,
        modifier = modifier.testTag(testTag)
    ) {
        Surface(
            color = bgColor,
            shape = CircleShape,
            border = BorderStroke(borderWidth, activeColor)
        ) {
            Icon(
                imageVector = if (micEnabled && !isModMuted) Icons.Filled.Mic else Icons.Filled.MicOff,
                contentDescription = when {
                    isModMuted -> "Micrófono silenciado por moderación"
                    micEnabled -> "Apagar micrófono"
                    else -> "Encender micrófono"
                },
                tint = if (micEnabled || isModMuted) activeColor else Color.White.copy(alpha = 0.85f),
                modifier = Modifier
                    .padding(7.dp)
                    .size(19.dp)
            )
        }
    }
}

@Composable
fun VoiceTalkingPill(
    speakers: List<String>,
    modifier: Modifier = Modifier
) {
    if (speakers.isEmpty()) return
    val text = if (speakers.size == 1) {
        speakers.first().take(16)
    } else {
        "${speakers.first().take(12)} +${speakers.size - 1}"
    }
    Surface(
        modifier = modifier,
        color = AbyssDeep.copy(alpha = 0.82f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, EmeraldHealth.copy(alpha = 0.75f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.GraphicEq,
                contentDescription = "Jugadores hablando",
                tint = EmeraldHealth,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = EmeraldHealth
            )
        }
    }
}

fun formatCompactNumber(num: Long): String = when {
    num >= 1_000_000L -> String.format("%.1fM", num / 1_000_000f)
    num >= 10_000L -> String.format("%.1fK", num / 1_000f)
    else -> num.toString()
}
