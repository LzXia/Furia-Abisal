package com.example.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object SharkRenderer {

    fun DrawScope.drawShark(
        spec: SharkSpec,
        centerX: Float,
        centerY: Float,
        headingRad: Float,
        scale: Float,
        swimPhase: Float,
        jawOpen: Float, // 0..1
        isBoosting: Boolean = false,
        isGoldRush: Boolean = false,
        isInvulnerable: Boolean = false,
        alphaOverride: Float = 1f,
        spriteBitmap: ImageBitmap? = null
    ) {
        val flipY = cos(headingRad) < 0f
        val wag = sin(swimPhase) * (if (isBoosting) 18f else 11f)
        val tailWag2 = sin(swimPhase - 0.8f) * (if (isBoosting) 26f else 16f)
        val primary = if (isGoldRush) Color(0xFFFFD54F) else spec.primaryColor
        val secondary = if (isGoldRush) Color(0xFFB36B00) else spec.secondaryColor
        val belly = if (isGoldRush) Color(0xFFFFF8E1) else spec.bellyColor
        val accent = if (isGoldRush) Color(0xFFFFFFFF) else spec.accentColor
        val glow = if (isGoldRush) Color(0xAAFFD54F) else spec.glowColor

        withTransform({
            translate(centerX, centerY)
            rotate(degrees = (headingRad * 180.0 / PI).toFloat(), pivot = Offset.Zero)
            scale(scaleX = scale, scaleY = if (flipY) -scale else scale, pivot = Offset.Zero)
        }) {
            // Bioluminescent / power aura
            if (spec.tier >= 2 || isBoosting || isGoldRush || isInvulnerable) {
                val auraR = if (isBoosting) 96f else 78f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glow.copy(alpha = (if (isBoosting) 0.55f else 0.30f) * alphaOverride), Color.Transparent),
                        center = Offset(0f, 0f),
                        radius = auraR
                    ),
                    radius = auraR,
                    center = Offset.Zero
                )
            }

            // Boost jet / hydrodynamic trail
            if (isBoosting || isGoldRush) {
                val trailPath = Path().apply {
                    moveTo(-58f, -18f + wag * 0.6f)
                    lineTo(-145f, -4f + tailWag2 * 1.1f)
                    lineTo(-125f, wag * 0.9f)
                    lineTo(-148f, 10f + tailWag2 * 1.1f)
                    lineTo(-58f, 18f + wag * 0.6f)
                    close()
                }
                drawPath(
                    path = trailPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, accent.copy(alpha = 0.6f * alphaOverride), Color.White.copy(alpha = 0.85f * alphaOverride)),
                        startX = -150f,
                        endX = -58f
                    )
                )
            }

            // Photorealistic 3D CGI Sprite Rendering with smooth tail-to-head swimming wave!
            if (spriteBitmap != null) {
                val srcW = spriteBitmap.width
                val srcH = spriteBitmap.height
                val baseW = 242f
                val aspect = srcH.toFloat() / srcW.coerceAtLeast(1)
                val baseH = baseW * aspect
                val lungeStretch = 1f + jawOpen * 0.065f
                val lungeSquash = 1f - jawOpen * 0.035f
                val totalW = baseW * lungeStretch
                val totalH = baseH * lungeSquash
                val left = -totalW * 0.50f
                val top = -totalH * 0.50f

                val invulnAlpha = if (isInvulnerable) {
                    (0.55f + 0.45f * sin(swimPhase * 5f)) * alphaOverride
                } else alphaOverride

                val colorFilter = when {
                    isGoldRush -> ColorFilter.tint(Color(0x66FFD54F), BlendMode.SrcAtop)
                    else -> null
                }

                // Multi-slice horizontal undulation: head stays steady, tail whips smoothly!
                val slices = 14
                val ampPx = if (isBoosting) 14f else 8.5f
                for (i in 0 until slices) {
                    val t0 = i.toFloat() / slices
                    val t1 = (i + 1).toFloat() / slices
                    val sx = (t0 * srcW).roundToInt()
                    val sxEnd = (t1 * srcW).roundToInt().coerceAtMost(srcW)
                    val sw = (sxEnd - sx).coerceAtLeast(1)

                    // t=0 is tail (big flex), t=1 is snout (steady)
                    val flex = (1f - t0) * (1f - t0)
                    val waveY = sin(swimPhase - (1f - t0) * 3.1f) * ampPx * flex

                    val dx = left + t0 * totalW
                    val dw = ((t1 - t0) * totalW) + 1.4f // slight overlap eliminates seams
                    val dy = top + waveY

                    drawImage(
                        image = spriteBitmap,
                        srcOffset = IntOffset(sx, 0),
                        srcSize = IntSize(sw, srcH),
                        dstOffset = IntOffset(dx.roundToInt(), dy.roundToInt()),
                        dstSize = IntSize(dw.roundToInt().coerceAtLeast(1), totalH.roundToInt().coerceAtLeast(1)),
                        alpha = invulnAlpha,
                        colorFilter = colorFilter,
                        filterQuality = FilterQuality.High
                    )
                }

                // Subtle bite lunge glow at jaws when chomping
                if (jawOpen > 0.35f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.28f * jawOpen * invulnAlpha), Color.Transparent),
                            center = Offset(totalW * 0.38f, totalH * 0.08f),
                            radius = 34f
                        ),
                        radius = 34f,
                        center = Offset(totalW * 0.38f, totalH * 0.08f)
                    )
                }
                return@withTransform
            }

            // Species rear tentacles for Cyber-Kraken Rex
            if (spec.silhouette == SharkSilhouette.CYBER_KRAKEN) {
                for (tIdx in -2..2) {
                    val baseOffset = tIdx * 10f
                    val tentacle = Path().apply {
                        moveTo(-36f, baseOffset)
                        cubicTo(
                            -72f, baseOffset + sin(swimPhase + tIdx) * 18f,
                            -106f, baseOffset * 1.8f + cos(swimPhase + tIdx) * 24f,
                            -138f, baseOffset * 2.1f + sin(swimPhase * 1.2f + tIdx) * 28f
                        )
                    }
                    drawPath(
                        tentacle,
                        color = accent.copy(alpha = 0.85f * alphaOverride),
                        style = Stroke(width = 6.5f, cap = StrokeCap.Round)
                    )
                    drawPath(
                        tentacle,
                        color = Color.White.copy(alpha = 0.55f * alphaOverride),
                        style = Stroke(width = 2.0f, cap = StrokeCap.Round)
                    )
                }
            }

            // Back pectoral fin (depth layer)
            val backPec = Path().apply {
                moveTo(22f, 10f)
                quadraticTo(-6f, 44f, -34f, 40f)
                quadraticTo(-18f, 22f, -4f, 14f)
                close()
            }
            drawPath(
                backPec,
                brush = Brush.linearGradient(
                    colors = listOf(secondary.copy(alpha = alphaOverride), primary.copy(alpha = 0.85f * alphaOverride)),
                    start = Offset(22f, 10f),
                    end = Offset(-34f, 44f)
                )
            )

            // Dorsal fin (species-varied shape!)
            val dorsalPath = Path().apply {
                when (spec.silhouette) {
                    SharkSilhouette.MEGALODON -> {
                        moveTo(-24f, -20f)
                        lineTo(-10f, -66f)
                        lineTo(4f, -54f)
                        lineTo(14f, -64f)
                        quadraticTo(22f, -34f, 34f, -20f)
                    }
                    SharkSilhouette.FROST_HYDRA -> {
                        moveTo(-30f, -18f)
                        lineTo(-18f, -58f)
                        lineTo(-4f, -36f)
                        lineTo(10f, -62f)
                        lineTo(24f, -28f)
                        lineTo(36f, -16f)
                    }
                    SharkSilhouette.COSMIC_DRAGON -> {
                        moveTo(-48f, -14f)
                        quadraticTo(-42f, -72f, -6f, -78f)
                        quadraticTo(10f, -52f, 32f, -20f)
                    }
                    else -> {
                        moveTo(-20f, -20f)
                        quadraticTo(-6f, -58f, -22f, -56f)
                        quadraticTo(6f, -48f, 24f, -18f)
                    }
                }
                close()
            }
            drawPath(
                dorsalPath,
                brush = Brush.verticalGradient(
                    colors = listOf(accent.copy(alpha = 0.9f * alphaOverride), primary.copy(alpha = alphaOverride), secondary.copy(alpha = alphaOverride)),
                    startY = -72f,
                    endY = -16f
                )
            )
            drawPath(
                dorsalPath,
                color = Color.White.copy(alpha = 0.25f * alphaOverride),
                style = Stroke(width = 1.6f, join = StrokeJoin.Round)
            )

            // Tail fin (crescent caudal fin with articulated wag)
            val tailPath = Path().apply {
                moveTo(-48f, -9f + wag * 0.4f)
                lineTo(-78f, -5f + wag * 0.85f)
                quadraticTo(-102f, -46f + tailWag2, -118f, -48f + tailWag2)
                quadraticTo(-98f, -14f + wag * 0.9f, -94f, wag * 0.95f)
                quadraticTo(-98f, 16f + wag * 0.9f, -112f, 40f + tailWag2)
                quadraticTo(-94f, 30f + tailWag2 * 0.7f, -74f, 8f + wag * 0.85f)
                lineTo(-48f, 10f + wag * 0.4f)
                close()
            }
            drawPath(
                tailPath,
                brush = Brush.linearGradient(
                    colors = listOf(primary.copy(alpha = alphaOverride), secondary.copy(alpha = alphaOverride), accent.copy(alpha = 0.75f * alphaOverride)),
                    start = Offset(-48f, -20f),
                    end = Offset(-118f, 30f)
                )
            )

            // Secondary small dorsal & anal fin
            val smallDorsal = Path().apply {
                moveTo(-56f, -9f + wag * 0.45f)
                lineTo(-66f, -22f + wag * 0.6f)
                lineTo(-44f, -12f + wag * 0.35f)
                close()
            }
            drawPath(smallDorsal, color = secondary.copy(alpha = alphaOverride))

            // Main muscular body (anatomical torpedo contour)
            val jawDrop = jawOpen * 16f
            val bodyPath = Path().apply {
                when (spec.silhouette) {
                    SharkSilhouette.SAWSHARK -> {
                        moveTo(118f, -2f)
                        lineTo(74f, -12f)
                        quadraticTo(38f, -28f, -4f, -28f)
                        quadraticTo(-48f, -24f, -78f, -6f + wag * 0.75f)
                        lineTo(-78f, 7f + wag * 0.75f)
                        quadraticTo(-46f, 22f, -4f, 24f)
                        quadraticTo(30f, 26f, 52f, 10f)
                        lineTo(74f, 4f)
                        lineTo(118f, 2f)
                        close()
                    }
                    else -> {
                        moveTo(82f, -2f)
                        quadraticTo(58f, -22f, 20f, -30f)
                        quadraticTo(-24f, -32f, -78f, -6f + wag * 0.75f)
                        lineTo(-78f, 8f + wag * 0.75f)
                        quadraticTo(-28f, 28f, 20f, 24f)
                        quadraticTo(36f, 22f, 48f, 14f)
                        // Upper jaw roof
                        lineTo(72f, 3f)
                        quadraticTo(82f, 2f, 82f, -2f)
                        close()
                    }
                }
            }

            // Counter-shaded dorsal-to-belly gradient fill
            drawPath(
                bodyPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        secondary.copy(alpha = alphaOverride),
                        primary.copy(alpha = alphaOverride),
                        primary.copy(alpha = alphaOverride),
                        belly.copy(alpha = alphaOverride)
                    ),
                    startY = -34f,
                    endY = 28f
                )
            )

            // Crisp metallic rim highlight along the dorsal back
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.55f * alphaOverride), accent.copy(alpha = 0.65f * alphaOverride), Color.Transparent),
                    startX = -56f,
                    endX = 76f
                ),
                start = Offset(-52f, -15f + wag * 0.25f),
                end = Offset(72f, -8f),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )

            // Sawshark serrated rostrum teeth
            if (spec.silhouette == SharkSilhouette.SAWSHARK) {
                for (i in 0 until 7) {
                    val tx = 78f + i * 5.8f
                    drawLine(accent.copy(alpha = alphaOverride), Offset(tx, -5f), Offset(tx + 2f, -13f), strokeWidth = 2.2f)
                    drawLine(accent.copy(alpha = alphaOverride), Offset(tx, 3f), Offset(tx + 2f, 11f), strokeWidth = 2.2f)
                }
            }

            // Animated Lower Jaw & Razor Teeth
            val mouthColor = if (spec.silhouette == SharkSilhouette.MEGALODON) Color(0xFFFF5722) else Color(0xFF4A0E1C)
            val mouthPath = Path().apply {
                moveTo(28f, 6f)
                lineTo(69f, 2f)
                lineTo(60f, 15f + jawDrop)
                quadraticTo(38f, 22f + jawDrop * 0.7f, 26f, 11f)
                close()
            }
            drawPath(mouthPath, color = mouthColor.copy(alpha = alphaOverride))

            // Lower jaw rim
            val jawPath = Path().apply {
                moveTo(24f, 12f)
                quadraticTo(42f, 24f + jawDrop * 0.8f, 64f, 14f + jawDrop)
                lineTo(54f, 10f + jawDrop * 0.6f)
                quadraticTo(38f, 16f + jawDrop * 0.5f, 24f, 12f)
                close()
            }
            drawPath(jawPath, color = belly.copy(alpha = alphaOverride))

            // Upper & lower razor sharp teeth
            val teethCount = 6
            for (i in 0 until teethCount) {
                val frac = i.toFloat() / (teethCount - 1)
                val ux = 34f + frac * 31f
                val uy = 5f - frac * 2.5f
                val upperTooth = Path().apply {
                    moveTo(ux - 2.4f, uy)
                    lineTo(ux + 2.4f, uy)
                    lineTo(ux + 0.5f, uy + 6.5f + jawOpen * 2f)
                    close()
                }
                drawPath(upperTooth, color = Color.White.copy(alpha = alphaOverride))

                val lx = 33f + frac * 24f
                val ly = 13f + jawDrop * (0.4f + frac * 0.55f)
                val lowerTooth = Path().apply {
                    moveTo(lx - 2.0f, ly)
                    lineTo(lx + 2.0f, ly)
                    lineTo(lx - 0.5f, ly - 5.2f)
                    close()
                }
                drawPath(lowerTooth, color = Color(0xFFFFF8E1).copy(alpha = alphaOverride))
            }

            // Species markings: stripes, lava cracks, cyber armor, frost facets, cosmic runes
            when (spec.silhouette) {
                SharkSilhouette.TIGER -> {
                    for (s in -3..2) {
                        val sx = s * 14f
                        drawLine(
                            color = Color(0xFF280508).copy(alpha = 0.85f * alphaOverride),
                            start = Offset(sx, -26f),
                            end = Offset(sx - 5f, 4f),
                            strokeWidth = 5.5f,
                            cap = StrokeCap.Round
                        )
                    }
                }
                SharkSilhouette.GREAT_WHITE -> {
                    // Subtle battle scars like user's fierce Great White sketch
                    drawLine(Color(0x66101820), Offset(28f, -12f), Offset(20f, -2f), strokeWidth = 1.6f)
                    drawLine(Color(0x66101820), Offset(32f, -10f), Offset(26f, -1f), strokeWidth = 1.4f)
                    drawLine(Color(0x88182834), Offset(56f, -10f), Offset(48f, -3f), strokeWidth = 1.5f)
                }
                SharkSilhouette.HAMMERHEAD -> {
                    // T-shaped cephalofoil bar
                    drawRoundRect(
                        color = primary.copy(alpha = alphaOverride),
                        topLeft = Offset(58f, -28f),
                        size = Size(18f, 56f),
                        cornerRadius = CornerRadius(9f, 9f)
                    )
                    drawCircle(accent.copy(alpha = alphaOverride), radius = 5.2f, center = Offset(67f, -24f))
                    drawCircle(accent.copy(alpha = alphaOverride), radius = 5.2f, center = Offset(67f, 24f))
                    // Crackling electric arc
                    val bolt = Path().apply {
                        moveTo(58f, -20f)
                        lineTo(36f, -10f + sin(swimPhase * 3f) * 6f)
                        lineTo(14f, -14f)
                        lineTo(-10f, -6f + cos(swimPhase * 2.5f) * 5f)
                    }
                    drawPath(bolt, color = accent.copy(alpha = 0.85f * alphaOverride), style = Stroke(width = 2.2f))
                }
                SharkSilhouette.MEGALODON -> {
                    // Glowing magma cracks
                    val crack = Path().apply {
                        moveTo(-48f, -8f)
                        lineTo(-22f, -18f)
                        lineTo(-10f, -2f)
                        lineTo(12f, -16f)
                        lineTo(26f, -4f)
                        lineTo(44f, -12f)
                    }
                    drawPath(crack, color = Color(0xFFFF6D00).copy(alpha = 0.95f * alphaOverride), style = Stroke(width = 3.8f, cap = StrokeCap.Round))
                    drawPath(crack, color = Color(0xFFFFEA00).copy(alpha = 0.9f * alphaOverride), style = Stroke(width = 1.5f, cap = StrokeCap.Round))
                }
                SharkSilhouette.CYBER_KRAKEN -> {
                    // Armored plate lines and glowing core
                    drawRoundRect(
                        color = accent.copy(alpha = 0.85f * alphaOverride),
                        topLeft = Offset(-12f, -10f),
                        size = Size(20f, 12f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawLine(accent.copy(alpha = 0.9f * alphaOverride), Offset(-42f, -14f), Offset(32f, -14f), strokeWidth = 2.4f)
                    drawCircle(Color.White.copy(alpha = 0.95f * alphaOverride), radius = 4f, center = Offset(-2f, -4f))
                }
                SharkSilhouette.FROST_HYDRA -> {
                    // Crystalline armor facets
                    val gem = Path().apply {
                        moveTo(-8f, -18f)
                        lineTo(10f, -6f)
                        lineTo(-2f, 6f)
                        lineTo(-22f, -4f)
                        close()
                    }
                    drawPath(gem, color = accent.copy(alpha = 0.7f * alphaOverride))
                    drawPath(gem, color = Color.White.copy(alpha = 0.9f * alphaOverride), style = Stroke(width = 1.6f))
                }
                SharkSilhouette.COSMIC_DRAGON -> {
                    // Iridescent wing-fin + starlight runes
                    val wing = Path().apply {
                        moveTo(14f, -16f)
                        lineTo(-26f, -66f)
                        quadraticTo(-48f, -34f, -20f, -10f)
                        close()
                    }
                    drawPath(
                        wing,
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFFE040FB).copy(alpha = 0.75f * alphaOverride), Color(0xFF00E5FF).copy(alpha = 0.55f * alphaOverride))
                        )
                    )
                    drawCircle(Color(0xFFFFD54F).copy(alpha = alphaOverride), radius = 3.2f, center = Offset(-10f, -12f))
                    drawCircle(Color(0xFF00E5FF).copy(alpha = alphaOverride), radius = 2.8f, center = Offset(6f, -8f))
                    drawCircle(Color(0xFFE040FB).copy(alpha = alphaOverride), radius = 2.5f, center = Offset(-28f, -6f))
                }
                SharkSilhouette.GHOST -> {
                    // Glowing spectral ribcage
                    for (r in 0..4) {
                        val rx = -30f + r * 11f
                        drawArc(
                            color = accent.copy(alpha = 0.75f * alphaOverride),
                            startAngle = -60f,
                            sweepAngle = 120f,
                            useCenter = false,
                            topLeft = Offset(rx, -14f),
                            size = Size(8f, 22f),
                            style = Stroke(width = 2.0f)
                        )
                    }
                }
                else -> Unit
            }

            // Detailed gill slits (5 curved slits!)
            for (g in 0 until 5) {
                val gx = 16f - g * 6.2f
                drawArc(
                    color = Color(0x9906121C),
                    startAngle = 125f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(gx, -8f),
                    size = Size(9f, 20f),
                    style = Stroke(width = 2.1f, cap = StrokeCap.Round)
                )
            }

            // Foreground Pectoral Fin (swept, articulated!)
            val pecTilt = sin(swimPhase * 0.7f) * 4f
            val frontPec = Path().apply {
                moveTo(14f, 12f)
                quadraticTo(-18f, 54f + pecTilt, -46f, 48f + pecTilt)
                quadraticTo(-26f, 26f, -10f, 16f)
                close()
            }
            drawPath(
                frontPec,
                brush = Brush.linearGradient(
                    colors = listOf(primary.copy(alpha = alphaOverride), secondary.copy(alpha = alphaOverride), accent.copy(alpha = 0.45f * alphaOverride)),
                    start = Offset(14f, 12f),
                    end = Offset(-46f, 50f)
                )
            )
            drawPath(frontPec, color = Color.White.copy(alpha = 0.22f * alphaOverride), style = Stroke(width = 1.4f))

            // Fierce glowing eye (non-hammerhead)
            if (spec.silhouette != SharkSilhouette.HAMMERHEAD) {
                val eyeX = 48f
                val eyeY = -9f
                drawCircle(Color(0xFF07111A).copy(alpha = alphaOverride), radius = 5.6f, center = Offset(eyeX, eyeY))
                drawCircle(accent.copy(alpha = alphaOverride), radius = 3.5f, center = Offset(eyeX + 0.8f, eyeY))
                drawCircle(Color.White.copy(alpha = alphaOverride), radius = 1.6f, center = Offset(eyeX + 2.0f, eyeY - 1.2f))
                // Brow ridge shadow for fierce predator look
                drawLine(
                    color = secondary.copy(alpha = alphaOverride),
                    start = Offset(eyeX - 7f, eyeY - 4f),
                    end = Offset(eyeX + 7f, eyeY - 7f),
                    strokeWidth = 2.8f,
                    cap = StrokeCap.Round
                )
            }

            // Crisp dark-cyan body outline for razor readability over any water depth
            drawPath(
                bodyPath,
                color = Color(0x55020C14),
                style = Stroke(width = 2.0f, join = StrokeJoin.Round)
            )
        }
    }

    fun DrawScope.drawPrey(
        prey: PreyEntity,
        timeSec: Float,
        sharkSprites: Map<String, ImageBitmap> = emptyMap()
    ) {
        val flipX = if (prey.facingRight) 1f else -1f
        val bob = sin(timeSec * 5f + prey.phase) * 3f
        withTransform({
            translate(prey.x, prey.y + bob)
            scale(scaleX = flipX, scaleY = 1f, pivot = Offset.Zero)
        }) {
            val goldTint = prey.golden
            when (prey.type) {
                PreyType.TROPICAL_FISH, PreyType.CLOWN_FISH, PreyType.GOLD_FISH, PreyType.GEM_FISH -> {
                    val isGemFish = prey.type == PreyType.GEM_FISH
                    val base = when {
                        isGemFish -> Color(0xFF9C27B0)
                        goldTint -> Color(0xFFFFD54F)
                        prey.type == PreyType.CLOWN_FISH -> Color(0xFFFF6D00)
                        prey.type == PreyType.GOLD_FISH -> Color(0xFFFFC107)
                        else -> Color(0xFF00E5FF)
                    }
                    if (isGemFish) {
                        val pulse = 1f + sin(timeSec * 6f + prey.phase) * 0.14f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xAAEA80FC), Color(0x669C27B0), Color.Transparent),
                                center = Offset.Zero,
                                radius = 44f * pulse
                            ),
                            radius = 44f * pulse,
                            center = Offset.Zero
                        )
                        drawCircle(
                            color = Color(0xFFEA80FC).copy(alpha = 0.72f),
                            radius = 30f * pulse,
                            center = Offset.Zero,
                            style = Stroke(width = 2.6f)
                        )
                    }
                    val tailSwish = sin(timeSec * 14f + prey.phase) * 4f
                    val tail = Path().apply {
                        moveTo(-11f, 0f)
                        lineTo(-22f, -9f + tailSwish)
                        lineTo(-22f, 9f + tailSwish)
                        close()
                    }
                    drawPath(tail, color = if (isGemFish) Color(0xFFCE93D8) else base.copy(alpha = 0.85f))
                    drawOval(
                        brush = Brush.verticalGradient(
                            if (isGemFish) listOf(Color(0xFFBA68C8), Color(0xFF6A1B9A))
                            else listOf(base, Color.White.copy(alpha = 0.8f))
                        ),
                        topLeft = Offset(-14f, -9f),
                        size = Size(28f, 18f)
                    )
                    if (prey.type == PreyType.CLOWN_FISH && !goldTint) {
                        drawRect(Color.White, topLeft = Offset(-4f, -8f), size = Size(4f, 16f))
                    }
                    if (isGemFish) {
                        val diamond = Path().apply {
                            moveTo(0f, -15f); lineTo(7f, -22f); lineTo(0f, -29f); lineTo(-7f, -22f); close()
                        }
                        drawPath(diamond, color = Color(0xFFEA80FC))
                        drawPath(diamond, color = Color.White, style = Stroke(width = 1.2f))
                    }
                    drawCircle(Color(0xFF08141E), radius = 2.4f, center = Offset(8f, -2f))
                    drawCircle(Color.White, radius = 1.0f, center = Offset(8.6f, -2.6f))
                }
                PreyType.TURTLE -> {
                    val finSwing = sin(timeSec * 6f + prey.phase) * 5f
                    drawOval(Color(0xFF66BB6A), topLeft = Offset(10f, -6f), size = Size(12f, 10f))
                    drawOval(Color(0xFF4CAF50), topLeft = Offset(0f, 8f + finSwing), size = Size(14f, 8f))
                    drawOval(Color(0xFF4CAF50), topLeft = Offset(-16f, 8f - finSwing), size = Size(12f, 7f))
                    drawOval(
                        brush = Brush.radialGradient(listOf(if (goldTint) Color(0xFFFFD54F) else Color(0xFF81C784), Color(0xFF1B5E20))),
                        topLeft = Offset(-20f, -13f),
                        size = Size(34f, 24f)
                    )
                    drawOval(Color(0xFF2E7D32), topLeft = Offset(-14f, -8f), size = Size(22f, 14f), style = Stroke(2f))
                }
                PreyType.SWIMMER -> {
                    val kick = sin(timeSec * 9f + prey.phase) * 7f
                    // Animated legs & arms
                    drawLine(Color(0xFFFFCCBC), Offset(-14f, 2f), Offset(-26f, -4f + kick), strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(Color(0xFFFFCCBC), Offset(-14f, 4f), Offset(-26f, 8f - kick), strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(Color(0xFFFFCCBC), Offset(6f, 0f), Offset(18f, -8f - kick * 0.6f), strokeWidth = 4.5f, cap = StrokeCap.Round)
                    // Swimsuit torso
                    drawRoundRect(
                        color = if (goldTint) Color(0xFFFFD54F) else Color(0xFFFF5252),
                        topLeft = Offset(-14f, -6f),
                        size = Size(24f, 12f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    // Head
                    drawCircle(Color(0xFFFFCCBC), radius = 7.5f, center = Offset(14f, -3f))
                    // Bright swim cap/floatie
                    drawArc(Color(0xFF00E5FF), startAngle = 180f, sweepAngle = 180f, useCenter = true, topLeft = Offset(7f, -10.5f), size = Size(14f, 10f))
                }
                PreyType.DIVER -> {
                    val kick = sin(timeSec * 6f + prey.phase) * 6f
                    // Yellow scuba tank
                    drawRoundRect(Color(0xFFFFD54F), topLeft = Offset(-12f, -13f), size = Size(18f, 8f), cornerRadius = CornerRadius(3f, 3f))
                    // Wetsuit body
                    drawRoundRect(Color(0xFF1E293B), topLeft = Offset(-16f, -6f), size = Size(28f, 13f), cornerRadius = CornerRadius(6f, 6f))
                    drawLine(Color(0xFF00E5FF), Offset(-16f, 0f), Offset(-28f, kick), strokeWidth = 5f, cap = StrokeCap.Round)
                    drawLine(Color(0xFF00E5FF), Offset(-16f, 4f), Offset(-28f, -kick), strokeWidth = 5f, cap = StrokeCap.Round)
                    // Helmet + visor
                    drawCircle(Color(0xFF334155), radius = 8.5f, center = Offset(16f, -1f))
                    drawRoundRect(Color(0xFF80D8FF), topLeft = Offset(16f, -5f), size = Size(8f, 8f), cornerRadius = CornerRadius(3f, 3f))
                    // Harpoon
                    drawLine(Color(0xFFCFD8DC), Offset(8f, 4f), Offset(32f, 4f), strokeWidth = 2.4f)
                }
                PreyType.SEAGULL -> {
                    val flap = sin(timeSec * 12f + prey.phase) * 14f
                    drawLine(Color.White, Offset(-4f, -2f), Offset(-16f, -12f + flap), strokeWidth = 4.5f, cap = StrokeCap.Round)
                    drawLine(Color.White, Offset(2f, -2f), Offset(14f, -12f - flap * 0.5f), strokeWidth = 4.5f, cap = StrokeCap.Round)
                    drawOval(Color(0xFFF5F5F5), topLeft = Offset(-14f, -6f), size = Size(28f, 11f))
                    drawCircle(Color.White, radius = 6f, center = Offset(12f, -4f))
                    val beak = Path().apply { moveTo(17f, -5f); lineTo(25f, -3f); lineTo(17f, -1f); close() }
                    drawPath(beak, color = Color(0xFFFFB300))
                }
                PreyType.BARRACUDA -> {
                    drawOval(
                        brush = Brush.verticalGradient(listOf(Color(0xFF455A64), Color(0xFFCFD8DC))),
                        topLeft = Offset(-28f, -7f),
                        size = Size(56f, 14f)
                    )
                    val tail = Path().apply { moveTo(-26f, 0f); lineTo(-38f, -9f); lineTo(-38f, 9f); close() }
                    drawPath(tail, color = Color(0xFF607D8B))
                    drawCircle(Color(0xFFFFEA00), radius = 3f, center = Offset(20f, -2f))
                }
                PreyType.ANGLER_FISH -> {
                    drawCircle(Color(0x5576FF03), radius = 14f, center = Offset(26f, -18f))
                    drawLine(Color(0xFF3E2723), Offset(8f, -12f), Offset(26f, -18f), strokeWidth = 2.5f)
                    drawCircle(Color(0xFFC6FF00), radius = 5.5f, center = Offset(26f, -18f))
                    drawOval(Color(0xFF263238), topLeft = Offset(-22f, -16f), size = Size(44f, 32f))
                    drawCircle(Color(0xFFFF5252), radius = 3.5f, center = Offset(12f, -6f))
                    for (t in 0..3) {
                        drawLine(Color.White, Offset(8f + t * 3.5f, 8f), Offset(10f + t * 3.5f, 2f), strokeWidth = 2f)
                    }
                }
                PreyType.JELLYFISH -> {
                    val pulse = 1f + sin(timeSec * 5f + prey.phase) * 0.14f
                    drawCircle(Color(0x44E040FB), radius = 26f * pulse, center = Offset(0f, -6f))
                    drawArc(
                        brush = Brush.verticalGradient(listOf(Color(0xFFEA80FC), Color(0x997C4DFF))),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(-18f * pulse, -22f),
                        size = Size(36f * pulse, 28f)
                    )
                    for (t in -2..2) {
                        val tx = t * 6.5f
                        drawLine(
                            color = Color(0xAAFF80AB),
                            start = Offset(tx, -6f),
                            end = Offset(tx + sin(timeSec * 6f + t) * 6f, 22f),
                            strokeWidth = 2.6f,
                            cap = StrokeCap.Round
                        )
                    }
                }
                PreyType.BOAT -> {
                    val hull = Path().apply {
                        moveTo(-54f, -12f)
                        lineTo(54f, -12f)
                        lineTo(42f, 18f)
                        lineTo(-44f, 18f)
                        close()
                    }
                    drawPath(hull, brush = Brush.verticalGradient(listOf(Color(0xFF8D6E63), Color(0xFF4E342E))))
                    drawRoundRect(Color(0xFFF5F5F5), topLeft = Offset(-24f, -34f), size = Size(40f, 22f), cornerRadius = CornerRadius(4f, 4f))
                    drawRect(Color(0xFF00E5FF), topLeft = Offset(-14f, -29f), size = Size(20f, 10f))
                    drawLine(Color(0xFFFFD54F), Offset(-48f, -10f), Offset(48f, -10f), strokeWidth = 3f)
                }
                PreyType.JET_SKI -> {
                    drawRoundRect(Color(0xFFFF1744), topLeft = Offset(-32f, -6f), size = Size(64f, 18f), cornerRadius = CornerRadius(9f, 9f))
                    drawRect(Color.White, topLeft = Offset(-18f, -2f), size = Size(36f, 6f))
                    // Rider
                    drawCircle(Color(0xFFFFCCBC), radius = 6.5f, center = Offset(-4f, -22f))
                    drawRoundRect(Color(0xFF212121), topLeft = Offset(-12f, -16f), size = Size(16f, 12f), cornerRadius = CornerRadius(4f, 4f))
                }
                PreyType.RIVAL_SHARK -> {
                    val rivalSpec = SharkCatalog.allSharks[2].copy(
                        primaryColor = Color(0xFF4A5568),
                        secondaryColor = Color(0xFF1A202C),
                        accentColor = Color(0xFFFF5252),
                        glowColor = Color(0x44FF5252)
                    )
                    drawShark(
                        spec = rivalSpec,
                        centerX = 0f,
                        centerY = 0f,
                        headingRad = 0f,
                        scale = 0.72f,
                        swimPhase = timeSec * 8f + prey.phase,
                        jawOpen = 0.45f,
                        spriteBitmap = sharkSprites[rivalSpec.id]
                    )
                }
                PreyType.GIANT_SQUID -> {
                    val mantle = Path().apply {
                        moveTo(36f, 0f)
                        quadraticTo(10f, -26f, -16f, -18f)
                        lineTo(-16f, 18f)
                        quadraticTo(10f, 26f, 36f, 0f)
                        close()
                    }
                    drawPath(mantle, brush = Brush.horizontalGradient(listOf(Color(0xFFAD1457), Color(0xFFFF4081))))
                    for (t in -3..3) {
                        val ty = t * 5f
                        drawLine(
                            color = Color(0xFFFF80AB),
                            start = Offset(-14f, ty),
                            end = Offset(-56f, ty * 1.4f + sin(timeSec * 8f + t) * 10f),
                            strokeWidth = 4.2f,
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(Color(0xFFFFEA00), radius = 5f, center = Offset(2f, -7f))
                }
                PreyType.SUBMARINE -> {
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xFF546E7A), Color(0xFF263238))),
                        topLeft = Offset(-58f, -22f),
                        size = Size(116f, 44f),
                        cornerRadius = CornerRadius(22f, 22f)
                    )
                    drawRoundRect(Color(0xFF37474F), topLeft = Offset(-18f, -38f), size = Size(34f, 18f), cornerRadius = CornerRadius(5f, 5f))
                    // Glowing portholes
                    for (p in -1..1) {
                        drawCircle(Color(0xFFFFD54F), radius = 6f, center = Offset(p * 26f, 0f))
                    }
                    // Red nose headlight
                    drawCircle(Color(0xFFFF5252), radius = 7f, center = Offset(48f, -4f))
                }
                PreyType.MINE -> {
                    drawCircle(Color(0xFF212121), radius = 20f, center = Offset.Zero)
                    for (a in 0 until 8) {
                        val ang = a * (PI / 4.0)
                        drawLine(
                            color = Color(0xFF37474F),
                            start = Offset(cos(ang).toFloat() * 14f, sin(ang).toFloat() * 14f),
                            end = Offset(cos(ang).toFloat() * 28f, sin(ang).toFloat() * 28f),
                            strokeWidth = 5f,
                            cap = StrokeCap.Round
                        )
                    }
                    val blink = (sin(timeSec * 8f + prey.phase) > 0f)
                    drawCircle(if (blink) Color(0xFFFF1744) else Color(0xFF7F0000), radius = 6f, center = Offset.Zero)
                }
                PreyType.TREASURE_CHEST -> {
                    drawCircle(Color(0x66FFD54F), radius = 38f, center = Offset.Zero)
                    drawRoundRect(Color(0xFF6D4C41), topLeft = Offset(-24f, -16f), size = Size(48f, 32f), cornerRadius = CornerRadius(6f, 6f))
                    drawRoundRect(Color(0xFFFFD54F), topLeft = Offset(-24f, -4f), size = Size(48f, 6f), cornerRadius = CornerRadius(2f, 2f))
                    drawCircle(Color(0xFFFFEA00), radius = 6f, center = Offset(0f, 0f))
                }
                PreyType.CRAB -> {
                    val legWiggle = sin(timeSec * 14f + prey.phase) * 4f
                    val shell = if (goldTint) Color(0xFFFFD54F) else Color(0xFFE53935)
                    for (side in listOf(-1f, 1f)) {
                        for (l in 0..2) {
                            val lx = side * (12f + l * 4f)
                            drawLine(
                                color = shell,
                                start = Offset(side * 10f, 2f + l * 2f),
                                end = Offset(lx + side * 6f, 10f + l * 2f + (if (l % 2 == 0) legWiggle else -legWiggle)),
                                strokeWidth = 3f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                    // Claws
                    drawCircle(Color(0xFFFF5252), radius = 7f, center = Offset(20f, -10f + legWiggle * 0.5f))
                    drawCircle(Color(0xFFFF5252), radius = 7f, center = Offset(-20f, -10f - legWiggle * 0.5f))
                    drawOval(shell, topLeft = Offset(-16f, -11f), size = Size(32f, 20f))
                    drawCircle(Color.White, radius = 3f, center = Offset(6f, -11f))
                    drawCircle(Color.White, radius = 3f, center = Offset(-6f, -11f))
                    drawCircle(Color.Black, radius = 1.6f, center = Offset(6f, -11f))
                    drawCircle(Color.Black, radius = 1.6f, center = Offset(-6f, -11f))
                }
                PreyType.MANTA_RAY -> {
                    val wing = sin(timeSec * 4.5f + prey.phase) * 14f
                    val rayPath = Path().apply {
                        moveTo(28f, 0f)
                        lineTo(-6f, -34f + wing)
                        lineTo(-22f, -4f)
                        lineTo(-22f, 4f)
                        lineTo(-6f, 34f - wing)
                        close()
                    }
                    drawPath(
                        rayPath,
                        brush = Brush.verticalGradient(
                            if (goldTint) listOf(Color(0xFFFFD54F), Color(0xFFFFF8E1))
                            else listOf(Color(0xFF1A237E), Color(0xFF283593), Color(0xFF5C6BC0))
                        )
                    )
                    drawLine(
                        color = Color(0xFF1A237E),
                        start = Offset(-20f, 0f),
                        end = Offset(-62f, sin(timeSec * 6f + prey.phase) * 10f),
                        strokeWidth = 3.2f,
                        cap = StrokeCap.Round
                    )
                    drawCircle(Color(0xFF80D8FF), radius = 3f, center = Offset(16f, -6f))
                    drawCircle(Color(0xFF80D8FF), radius = 3f, center = Offset(16f, 6f))
                }
                PreyType.ORCA -> {
                    val wag = sin(timeSec * 7f + prey.phase) * 10f
                    val orcaBody = Path().apply {
                        moveTo(58f, 0f)
                        quadraticTo(30f, -26f, -16f, -22f)
                        lineTo(-56f, -4f + wag)
                        lineTo(-56f, 6f + wag)
                        quadraticTo(-14f, 24f, 24f, 20f)
                        quadraticTo(50f, 14f, 58f, 0f)
                        close()
                    }
                    // Tall black dorsal fin
                    val dorsal = Path().apply {
                        moveTo(-8f, -18f)
                        lineTo(-18f, -54f)
                        lineTo(12f, -20f)
                        close()
                    }
                    drawPath(dorsal, color = Color(0xFF0D1117))
                    // Fluke
                    val tail = Path().apply {
                        moveTo(-50f, wag)
                        lineTo(-74f, -24f + wag)
                        lineTo(-64f, wag)
                        lineTo(-74f, 24f + wag)
                        close()
                    }
                    drawPath(tail, color = Color(0xFF0D1117))
                    drawPath(orcaBody, color = if (goldTint) Color(0xFFFFD54F) else Color(0xFF0D1117))
                    // Iconic white belly & eye patch
                    drawOval(Color.White, topLeft = Offset(-20f, 4f), size = Size(60f, 16f))
                    drawOval(Color.White, topLeft = Offset(18f, -12f), size = Size(18f, 8f))
                    drawCircle(Color(0xFF00E5FF), radius = 2.6f, center = Offset(40f, -4f))
                }
                PreyType.HELICOPTER -> {
                    val spinW = 30f + sin(timeSec * 45f) * 28f
                    // Tail boom
                    drawRect(Color(0xFF37474F), topLeft = Offset(-56f, -6f), size = Size(38f, 8f))
                    // Rotor blades
                    drawLine(Color(0xFFECEFF1), Offset(-spinW, -32f), Offset(spinW, -32f), strokeWidth = 4.5f, cap = StrokeCap.Round)
                    drawLine(Color(0xFF546E7A), Offset(0f, -18f), Offset(0f, -32f), strokeWidth = 4f)
                    // Cabin body
                    drawRoundRect(
                        color = if (goldTint) Color(0xFFFFD54F) else Color(0xFFD32F2F),
                        topLeft = Offset(-22f, -18f),
                        size = Size(54f, 28f),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    // Cockpit glass
                    drawRoundRect(Color(0xFF80D8FF), topLeft = Offset(8f, -14f), size = Size(20f, 16f), cornerRadius = CornerRadius(6f, 6f))
                    // Skids
                    drawLine(Color(0xFF263238), Offset(-18f, 16f), Offset(26f, 16f), strokeWidth = 3.5f)
                    drawLine(Color(0xFF263238), Offset(-8f, 10f), Offset(-8f, 16f), strokeWidth = 3f)
                    drawLine(Color(0xFF263238), Offset(16f, 10f), Offset(16f, 16f), strokeWidth = 3f)
                }
                PreyType.SUNKEN_CARGO -> {
                    drawCircle(Color(0x4400E5FF), radius = 34f, center = Offset.Zero)
                    drawRoundRect(Color(0xFF00838F), topLeft = Offset(-28f, -18f), size = Size(56f, 36f), cornerRadius = CornerRadius(4f, 4f))
                    for (rib in -1..1) {
                        drawLine(Color(0xFF004D40), Offset(rib * 16f, -16f), Offset(rib * 16f, 16f), strokeWidth = 3f)
                    }
                    drawRect(Color(0xFFFFD54F), topLeft = Offset(-28f, -3f), size = Size(56f, 6f))
                }
            }

            if (prey.stunnedTimer > 0f) {
                drawCircle(Color(0x6600E5FF), radius = prey.type.radius + 8f, style = Stroke(2.5f))
            }
        }
    }

    fun DrawScope.drawLandmark(
        landmark: WorldLandmark,
        map: OceanMapSpec,
        timeSec: Float
    ) {
        val primary = map.cityPrimary
        val window = map.cityWindow
        val accent = map.accentColor
        val x = landmark.x
        val baseY = landmark.baseY
        val w = landmark.width
        val h = landmark.height

        when (landmark.kind) {
            LandmarkKind.CITY_TOWER -> {
                // Underwater / coastal skyscraper silhouette with glowing windows
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(primary.copy(alpha = 0.92f), Color(0xFF040A12).copy(alpha = 0.96f)),
                        startY = baseY - h,
                        endY = baseY
                    ),
                    topLeft = Offset(x - w / 2f, baseY - h),
                    size = Size(w, h + 18f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawRoundRect(
                    color = accent.copy(alpha = 0.35f),
                    topLeft = Offset(x - w / 2f, baseY - h),
                    size = Size(w, h + 18f),
                    cornerRadius = CornerRadius(8f, 8f),
                    style = Stroke(width = 2.2f)
                )
                // Rooftop beacon antenna
                drawLine(accent.copy(alpha = 0.65f), Offset(x, baseY - h), Offset(x, baseY - h - 42f), strokeWidth = 3f)
                val pulse = if (sin(timeSec * 3.5f + landmark.seed) > 0f) 0.95f else 0.35f
                drawCircle(window.copy(alpha = pulse), radius = 6f, center = Offset(x, baseY - h - 42f))

                // Glowing lit windows grid
                val cols = (w / 24f).toInt().coerceIn(2, 6)
                val rows = (h / 34f).toInt().coerceIn(3, 14)
                val padX = w / (cols + 1f)
                val padY = h / (rows + 1f)
                for (r in 1..rows) {
                    for (c in 1..cols) {
                        val lit = ((r * 7 + c * 13 + landmark.seed) % 5) != 0
                        if (lit) {
                            drawRect(
                                color = window.copy(alpha = 0.45f + ((r + c) % 3) * 0.16f),
                                topLeft = Offset(x - w / 2f + c * padX - 6f, baseY - h + r * padY - 7f),
                                size = Size(12f, 14f)
                            )
                        }
                    }
                }
            }
            LandmarkKind.GLASS_DOME -> {
                val r = w / 2f
                // Glowing biodome habitat
                drawArc(
                    brush = Brush.radialGradient(
                        colors = listOf(window.copy(alpha = 0.34f), accent.copy(alpha = 0.18f), primary.copy(alpha = 0.72f)),
                        center = Offset(x, baseY - r * 0.25f),
                        radius = r * 1.1f
                    ),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(x - r, baseY - r),
                    size = Size(w, w)
                )
                drawArc(
                    color = accent.copy(alpha = 0.65f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(x - r, baseY - r),
                    size = Size(w, w),
                    style = Stroke(width = 4f)
                )
                // Mini buildings inside dome
                drawRect(primary, topLeft = Offset(x - r * 0.55f, baseY - r * 0.52f), size = Size(r * 0.35f, r * 0.52f))
                drawRect(primary, topLeft = Offset(x - r * 0.12f, baseY - r * 0.74f), size = Size(r * 0.38f, r * 0.74f))
                drawRect(window.copy(alpha = 0.55f), topLeft = Offset(x - r * 0.02f, baseY - r * 0.62f), size = Size(10f, 12f))
                drawRect(window.copy(alpha = 0.55f), topLeft = Offset(x + r * 0.10f, baseY - r * 0.44f), size = Size(10f, 12f))
                // Base foundation
                drawRoundRect(primary, topLeft = Offset(x - r - 12f, baseY - 12f), size = Size(w + 24f, 26f), cornerRadius = CornerRadius(6f, 6f))
            }
            LandmarkKind.SUNKEN_SHIP -> {
                withTransform({
                    translate(x, baseY - 22f)
                    rotate(degrees = if (landmark.seed % 2 == 0) -14f else 12f, pivot = Offset.Zero)
                }) {
                    // Hull
                    val hull = Path().apply {
                        moveTo(-w / 2f, -18f)
                        lineTo(w / 2f, -24f)
                        lineTo(w * 0.36f, 28f)
                        lineTo(-w * 0.42f, 28f)
                        close()
                    }
                    drawPath(hull, color = Color(0xFF3E2723).copy(alpha = 0.92f))
                    // Broken masts
                    drawLine(Color(0xFF4E342E), Offset(-w * 0.15f, -18f), Offset(-w * 0.12f, -h), strokeWidth = 10f)
                    drawLine(Color(0xFF4E342E), Offset(w * 0.2f, -20f), Offset(w * 0.22f, -h * 0.75f), strokeWidth = 8f)
                    // Tattered sail
                    val sail = Path().apply {
                        moveTo(-w * 0.12f, -h * 0.85f)
                        quadraticTo(-w * 0.42f, -h * 0.55f, -w * 0.12f, -h * 0.3f)
                        close()
                    }
                    drawPath(sail, color = Color(0x88CFD8DC))
                    // Warm portholes
                    for (p in -2..2) {
                        drawCircle(window.copy(alpha = 0.45f), radius = 6f, center = Offset(p * 28f, 4f))
                    }
                }
            }
            LandmarkKind.TEMPLE_ARCH -> {
                val pillarW = 28f
                drawRect(primary.copy(alpha = 0.9f), topLeft = Offset(x - w / 2f, baseY - h), size = Size(pillarW, h + 14f))
                drawRect(primary.copy(alpha = 0.9f), topLeft = Offset(x + w / 2f - pillarW, baseY - h), size = Size(pillarW, h + 14f))
                drawRoundRect(
                    primary.copy(alpha = 0.95f),
                    topLeft = Offset(x - w / 2f - 18f, baseY - h - 22f),
                    size = Size(w + 36f, 28f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                // Glowing ancient rune strip
                drawLine(
                    accent.copy(alpha = 0.75f),
                    Offset(x - w / 2f - 6f, baseY - h - 8f),
                    Offset(x + w / 2f + 6f, baseY - h - 8f),
                    strokeWidth = 4f
                )
                drawCircle(window.copy(alpha = 0.45f), radius = 16f, center = Offset(x, baseY - h - 38f))
            }
            LandmarkKind.HARBOR_PIER -> {
                // Wooden pier standing above surface water
                drawRect(Color(0xFF4E342E), topLeft = Offset(x - w / 2f, baseY - 24f), size = Size(w, 18f))
                var px = x - w / 2f + 22f
                while (px < x + w / 2f) {
                    drawRect(Color(0xFF3E2723), topLeft = Offset(px, baseY - 12f), size = Size(12f, 210f))
                    px += 68f
                }
                // Warm dock lamps
                var lx = x - w / 2f + 40f
                while (lx < x + w / 2f) {
                    drawLine(Color(0xFF263238), Offset(lx, baseY - 24f), Offset(lx, baseY - 76f), strokeWidth = 4f)
                    drawCircle(Color(0x66FFE082), radius = 20f, center = Offset(lx, baseY - 78f))
                    drawCircle(Color(0xFFFFF59D), radius = 6f, center = Offset(lx, baseY - 78f))
                    lx += 136f
                }
            }
            LandmarkKind.LIGHTHOUSE -> {
                val lhPath = Path().apply {
                    moveTo(x - w / 2f, baseY + 12f)
                    lineTo(x + w / 2f, baseY + 12f)
                    lineTo(x + w * 0.28f, baseY - h)
                    lineTo(x - w * 0.28f, baseY - h)
                    close()
                }
                drawPath(lhPath, color = Color(0xFFECEFF1))
                // Red stripes
                drawRect(Color(0xFFD32F2F), topLeft = Offset(x - w * 0.36f, baseY - h * 0.45f), size = Size(w * 0.72f, 26f))
                drawRect(Color(0xFFD32F2F), topLeft = Offset(x - w * 0.32f, baseY - h * 0.80f), size = Size(w * 0.64f, 24f))
                // Rotating searchlight cone
                val beamDir = sin(timeSec * 1.1f + landmark.seed)
                val beamPath = Path().apply {
                    moveTo(x, baseY - h - 10f)
                    lineTo(x + beamDir * 360f - 40f, baseY - h - 75f)
                    lineTo(x + beamDir * 360f + 40f, baseY - h + 65f)
                    close()
                }
                drawPath(beamPath, color = Color(0x33FFF59D))
                drawCircle(Color(0xFFFFF59D), radius = 14f, center = Offset(x, baseY - h - 10f))
            }
            LandmarkKind.VOLCANO_VENT -> {
                val vent = Path().apply {
                    moveTo(x - w / 2f, baseY + 15f)
                    lineTo(x - w * 0.18f, baseY - h)
                    lineTo(x + w * 0.18f, baseY - h)
                    lineTo(x + w / 2f, baseY + 15f)
                    close()
                }
                drawPath(vent, color = Color(0xFF2B1210))
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xAAFF6D00), Color.Transparent),
                        center = Offset(x, baseY - h),
                        radius = 46f
                    ),
                    radius = 46f,
                    center = Offset(x, baseY - h)
                )
            }
            LandmarkKind.CORAL_CASTLE -> {
                for (c in -1..1) {
                    val ch = h * (if (c == 0) 1f else 0.68f)
                    val cx = x + c * (w * 0.28f)
                    drawRoundRect(
                        color = primary.copy(alpha = 0.88f),
                        topLeft = Offset(cx - 22f, baseY - ch),
                        size = Size(44f, ch + 14f),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    val spire = Path().apply {
                        moveTo(cx - 24f, baseY - ch)
                        lineTo(cx, baseY - ch - 38f)
                        lineTo(cx + 24f, baseY - ch)
                        close()
                    }
                    drawPath(spire, color = accent.copy(alpha = 0.72f))
                    drawCircle(window.copy(alpha = 0.75f), radius = 7f, center = Offset(cx, baseY - ch + 26f))
                }
            }
        }
    }
}
