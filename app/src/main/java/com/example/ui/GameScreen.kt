package com.example.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.OnlineHunter
import com.example.data.UserProfile
import com.example.game.GameEngine
import com.example.game.HudState
import com.example.game.OceanMapSpec
import com.example.game.OnlineGameMode
import com.example.game.PreyType
import com.example.game.RankCatalog
import com.example.game.RemoteHunterRender
import com.example.game.SharkCatalog
import com.example.game.SharkRenderer.drawLandmark
import com.example.game.SharkRenderer.drawPrey
import com.example.game.SharkRenderer.drawShark
import com.example.game.SharkSpec
import com.example.game.SoundEffects
import com.example.ui.theme.AbyssDeep
import com.example.ui.theme.BioCyan
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.GemAmethyst
import com.example.ui.theme.OceanCard
import com.example.ui.theme.PlasmaOrange
import com.example.ui.theme.SunGold
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun GameScreen(
    profile: UserProfile,
    activeTagKey: String = "",
    isCreator: Boolean = false,
    selectedMap: OceanMapSpec,
    cityDensity: String,
    gameMode: OnlineGameMode,
    activeRoomName: String?,
    currentUserId: String,
    onlineHunters: List<OnlineHunter>,
    friendUserIds: Set<String>,
    soundEffects: SoundEffects,
    micEnabled: Boolean = false,
    isModMuted: Boolean = false,
    voiceLevel: Float = 0f,
    activeSpeakers: List<String> = emptyList(),
    onToggleMic: () -> Unit = {},
    onRunFinished: (SharkSpec, Long, Long, Long, Int) -> Unit,
    onSyncPresence: (SharkSpec, Float, Float, Float, Long, String) -> Unit,
    onExitToHub: () -> Unit,
    onOpenShop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shark = remember(profile.selectedSharkId) { SharkCatalog.byId(profile.selectedSharkId) }
    val context = LocalContext.current
    val sharkSprites = remember(context) {
        SharkCatalog.allSharks
            .mapNotNull { spec ->
                runCatching { ImageBitmap.imageResource(context.resources, spec.spriteRes) }
                    .getOrNull()
                    ?.let { spec.id to it }
            }
            .toMap()
    }
    val biteLvl = (profile.sharkLevels["${shark.id}_bite"] ?: 1L).toInt().coerceIn(1, 10)
    val speedLvl = (profile.sharkLevels["${shark.id}_speed"] ?: 1L).toInt().coerceIn(1, 10)
    val boostLvl = (profile.sharkLevels["${shark.id}_boost"] ?: 1L).toInt().coerceIn(1, 10)

    var restartSeed by remember { mutableIntStateOf(0) }
    val engine = remember(shark.id, selectedMap.id, cityDensity, gameMode, restartSeed) {
        GameEngine(shark, selectedMap, biteLvl, speedLvl, boostLvl, soundEffects, cityDensity, gameMode)
    }

    var hud by remember { mutableStateOf(engine.hudState(onlineHunters.size.coerceAtLeast(1))) }
    var frameTick by remember { mutableIntStateOf(0) }
    var savedGameOver by remember(restartSeed) { mutableStateOf(false) }

    // Virtual joystick UI state
    var joyActive by remember { mutableStateOf(false) }
    var joyOriginX by remember { mutableFloatStateOf(0f) }
    var joyOriginY by remember { mutableFloatStateOf(0f) }
    var joyKnobX by remember { mutableFloatStateOf(0f) }
    var joyKnobY by remember { mutableFloatStateOf(0f) }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_arena_bg)
    } else null

    BackHandler {
        if (!engine.isGameOver) {
            engine.isPaused = !engine.isPaused
            hud = engine.hudState(onlineHunters.size.coerceAtLeast(1))
        } else {
            onExitToHub()
        }
    }

    // Sync remote online hunters into simulation engine
    LaunchedEffect(onlineHunters, friendUserIds) {
        val remotes = onlineHunters
            .filter { it.userId != currentUserId && it.activeState == "HUNTING" }
            .map {
                RemoteHunterRender(
                    userId = it.userId,
                    name = if (it.userId in friendUserIds) "★ ${it.playerName}" else it.playerName,
                    shark = SharkCatalog.byId(it.sharkId),
                    x = it.worldX.toFloat(),
                    y = it.worldY.toFloat(),
                    targetX = it.worldX.toFloat(),
                    targetY = it.worldY.toFloat(),
                    heading = it.heading.toFloat(),
                    score = it.score,
                    isFriend = it.userId in friendUserIds
                )
            }
        engine.syncRemoteHunters(remotes)
    }

    // Periodically broadcast our hunter position online (every 2.2s)
    LaunchedEffect(engine, currentUserId) {
        while (true) {
            delay(2200L)
            if (!engine.isGameOver) {
                onSyncPresence(
                    shark,
                    engine.playerX,
                    engine.playerY,
                    engine.heading,
                    engine.score,
                    if (engine.isPaused) "LOBBY" else "HUNTING"
                )
            }
        }
    }

    // 60fps simulation loop
    LaunchedEffect(engine) {
        var lastNanos = 0L
        var hudTimer = 0f
        while (true) {
            val now = withFrameNanos { it }
            if (lastNanos == 0L) {
                lastNanos = now
                continue
            }
            val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
            lastNanos = now
            engine.update(dt)
            frameTick += 1
            hudTimer += dt
            if (hudTimer >= 0.08f || engine.isGameOver) {
                hudTimer = 0f
                hud = engine.hudState(onlineHunters.size.coerceAtLeast(1))
            }
            if (engine.isGameOver && !savedGameOver) {
                savedGameOver = true
                onRunFinished(shark, engine.score, engine.coinsEarned, engine.gemsEarned, engine.kills)
                onSyncPresence(shark, engine.playerX, engine.playerY, engine.heading, engine.score, "LOBBY")
            }
        }
    }

    val namePaint = remember {
        Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(4f, 0f, 2f, android.graphics.Color.BLACK)
        }
    }
    val popupPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(5f, 0f, 2f, android.graphics.Color.BLACK)
        }
    }
    val tagPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            textSize = 21f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Box(modifier = modifier.fillMaxSize().background(AbyssDeep)) {
        // Subtle HD ocean parallax artwork behind live Canvas
        AsyncImage(
            model = R.drawable.img_arena_bg,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = selectedMap.bgAlpha
        )

        // Live 60fps Game World Canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(engine) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (down.position.x < size.width * 0.68f && !engine.isPaused && !engine.isGameOver) {
                            joyActive = true
                            joyOriginX = down.position.x
                            joyOriginY = down.position.y
                            joyKnobX = down.position.x
                            joyKnobY = down.position.y
                            val maxRadius = 115f
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) break
                                val dx = change.position.x - joyOriginX
                                val dy = change.position.y - joyOriginY
                                val dist = hypot(dx, dy).coerceAtLeast(0.001f)
                                val clamped = dist.coerceAtMost(maxRadius)
                                joyKnobX = joyOriginX + (dx / dist) * clamped
                                joyKnobY = joyOriginY + (dy / dist) * clamped
                                engine.joyX = (dx / maxRadius).coerceIn(-1f, 1f)
                                engine.joyY = (dy / maxRadius).coerceIn(-1f, 1f)
                                change.consume()
                            }
                            joyActive = false
                            engine.joyX = 0f
                            engine.joyY = 0f
                        }
                    }
                }
        ) {
            // Read frameTick so Canvas invalidates every frame
            val tick = frameTick
            if (tick < 0) return@Canvas

            val shakeX = if (engine.screenShake > 0.2f) (Random.nextFloat() - 0.5f) * engine.screenShake * 1.4f else 0f
            val shakeY = if (engine.screenShake > 0.2f) (Random.nextFloat() - 0.5f) * engine.screenShake * 1.4f else 0f

            val zoom = (1.02f - (shark.bodyScale - 0.88f) * 0.22f).coerceIn(0.76f, 1.05f)
            val camLeft = engine.cameraX - (size.width / 2f) / zoom + shakeX
            val camTop = engine.cameraY - (size.height / 2f) / zoom + shakeY

            // Dynamic map-themed sky & ocean depth backdrop
            val screenSurfaceY = (engine.surfaceY - camTop) * zoom
            if (screenSurfaceY > 0f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(selectedMap.skyTop, selectedMap.skyMid, selectedMap.skyHorizon),
                        startY = 0f,
                        endY = screenSurfaceY
                    ),
                    size = Size(size.width, screenSurfaceY)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFF59D), selectedMap.accentColor.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(size.width * 0.72f, screenSurfaceY * 0.35f),
                        radius = 165f
                    ),
                    radius = 165f,
                    center = Offset(size.width * 0.72f, screenSurfaceY * 0.35f)
                )
            }

            val waterTop = screenSurfaceY.coerceAtLeast(0f)
            val depthRatio = ((engine.cameraY - engine.surfaceY) / 1500f).coerceIn(0f, 1f)
            val topColor = if (engine.goldRushTimer > 0f) Color(0x88FFD54F)
            else selectedMap.waterTop.copy(alpha = (selectedMap.waterTop.alpha + depthRatio * 0.22f).coerceAtMost(0.95f))
            val bottomColor = selectedMap.waterBottom
            drawRect(
                brush = Brush.verticalGradient(listOf(topColor, bottomColor), startY = waterTop, endY = size.height),
                topLeft = Offset(0f, waterTop),
                size = Size(size.width, (size.height - waterTop).coerceAtLeast(0f))
            )

            // Volumetric map-themed god rays
            for (r in 0 until 7) {
                val rayX = (r * size.width / 6f) + sin(engine.timeSec * 0.75f + r) * 50f
                val rayPath = Path().apply {
                    moveTo(rayX - 30f, waterTop)
                    lineTo(rayX + 64f, waterTop)
                    lineTo(rayX + 210f, size.height)
                    lineTo(rayX - 42f, size.height)
                    close()
                }
                drawPath(
                    rayPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            if (engine.goldRushTimer > 0f) Color(0x44FFD54F) else selectedMap.rayColor,
                            Color.Transparent
                        ),
                        startY = waterTop,
                        endY = size.height * 0.88f
                    )
                )
            }

            // World-space transform
            withTransform({
                scale(scaleX = zoom, scaleY = zoom, pivot = Offset.Zero)
                translate(-camLeft, -camTop)
            }) {
                // Animated infinite surface wave ribbon & foam
                val wavePath = Path().apply {
                    val startX = camLeft - 120f
                    val endX = camLeft + size.width / zoom + 120f
                    moveTo(startX, engine.surfaceY)
                    var wx = startX
                    while (wx <= endX) {
                        val wy = engine.surfaceY + sin(wx * 0.022f + engine.timeSec * 3.8f) * 9f
                        lineTo(wx, wy)
                        wx += 32f
                    }
                }
                drawPath(wavePath, color = selectedMap.waveFoam, style = Stroke(width = 7f, cap = StrokeCap.Round))

                // Underwater cities, sunken ships, domes, piers & lighthouses behind the action
                for (lm in engine.landmarks) {
                    if (lm.x < camLeft - lm.width - 120f || lm.x > camLeft + size.width / zoom + lm.width + 120f) continue
                    drawLandmark(lm, selectedMap, engine.timeSec)
                }

                // Infinite map-themed ocean floor anchored to camera
                val floorStartX = camLeft - 140f
                val floorWidth = size.width / zoom + 280f
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(selectedMap.floorTop, selectedMap.floorBottom),
                        startY = engine.worldHeight - 130f,
                        endY = engine.worldHeight
                    ),
                    topLeft = Offset(floorStartX, engine.worldHeight - 110f),
                    size = Size(floorWidth, 240f)
                )

                // Swaying kelp / coral / magma plumes
                for (sw in engine.seaweeds) {
                    if (sw.x < camLeft - 80f || sw.x > camLeft + size.width / zoom + 80f) continue
                    val p = Path().apply {
                        moveTo(sw.x, engine.worldHeight - 85f)
                        val segH = sw.height / sw.segments
                        for (s in 1..sw.segments) {
                            val sway = sin(engine.timeSec * 2.2f + sw.phase + s * 0.7f) * (12f * s / sw.segments)
                            lineTo(sw.x + sway, engine.worldHeight - 85f - segH * s)
                        }
                    }
                    drawPath(p, color = sw.color, style = Stroke(width = 9f, cap = StrokeCap.Round))
                }

                // Ambient map particles (bubbles / embers / ice crystals / stardust)
                for (b in engine.bubbles) {
                    if (b.x < camLeft - 20f || b.x > camLeft + size.width / zoom + 20f) continue
                    drawCircle(selectedMap.particleColor.copy(alpha = 0.34f), radius = b.radius, center = Offset(b.x, b.y))
                }

                // Power shockwaves & plasma beams
                for (w in engine.powerWaves) {
                    val alpha = (w.life / w.maxLife).coerceIn(0f, 1f)
                    if (w.isBeam) {
                        val endX = w.x + cos(w.angle) * w.radius
                        val endY = w.y + sin(w.angle) * w.radius
                        drawLine(
                            color = w.color.copy(alpha = alpha * 0.85f),
                            start = Offset(w.x, w.y),
                            end = Offset(endX, endY),
                            strokeWidth = 54f * alpha,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = Color.White.copy(alpha = alpha),
                            start = Offset(w.x, w.y),
                            end = Offset(endX, endY),
                            strokeWidth = 18f * alpha,
                            cap = StrokeCap.Round
                        )
                    } else {
                        drawCircle(
                            color = w.color.copy(alpha = alpha * 0.22f),
                            radius = w.radius,
                            center = Offset(w.x, w.y)
                        )
                        drawCircle(
                            color = w.color.copy(alpha = alpha * 0.9f),
                            radius = w.radius,
                            center = Offset(w.x, w.y),
                            style = Stroke(width = 10f * alpha)
                        )
                    }
                }

                // Remote live online hunters swimming in the shared ocean!
                for (remote in engine.remoteHunters) {
                    drawShark(
                        spec = remote.shark,
                        centerX = remote.x,
                        centerY = remote.y,
                        headingRad = remote.heading,
                        scale = remote.shark.bodyScale * 0.88f,
                        swimPhase = engine.timeSec * 8f,
                        jawOpen = 0.2f,
                        alphaOverride = 0.88f,
                        spriteBitmap = sharkSprites[remote.shark.id]
                    )
                    namePaint.color = if (remote.isFriend) android.graphics.Color.rgb(0, 230, 118) else android.graphics.Color.WHITE
                    drawContext.canvas.nativeCanvas.drawText(
                        remote.name,
                        remote.x,
                        remote.y - 54f * remote.shark.bodyScale,
                        namePaint
                    )
                }

                // Prey & Hazards
                for (prey in engine.preys) {
                    if (prey.x < camLeft - 140f || prey.x > camLeft + size.width / zoom + 140f) continue
                    drawPrey(prey, engine.timeSec, sharkSprites)
                }

                // Player HD Shark!
                drawShark(
                    spec = shark,
                    centerX = engine.playerX,
                    centerY = engine.playerY,
                    headingRad = engine.heading,
                    scale = shark.bodyScale,
                    swimPhase = engine.swimPhase,
                    jawOpen = engine.jawOpen,
                    isBoosting = (engine.isBoostingInput && engine.boost > 5f) || engine.goldRushTimer > 0f,
                    isGoldRush = engine.goldRushTimer > 0f,
                    isInvulnerable = engine.invulnTimer > 0f,
                    spriteBitmap = sharkSprites[shark.id]
                )

                // Floating animated Player Tag above the shark
                val isGoldenTag = activeTagKey == "CREADOR" || (isCreator && activeTagKey.isBlank())
                val tagLabel = RankCatalog.formatTag(activeTagKey, profile.displayName, isCreator)
                val playerTagX = engine.playerX
                val floatBob = sin(engine.timeSec * 3.4f) * 4.5f
                val playerTagY = engine.playerY - 68f * shark.bodyScale + floatBob
                val pillHalfW = (tagPaint.measureText(tagLabel) / 2f + 18f).coerceAtLeast(56f)
                val pillH = 29f

                if (isGoldenTag) {
                    val pulse = 0.6f + 0.4f * sin(engine.timeSec * 5.2f)
                    val shimmerX = playerTagX - pillHalfW + ((engine.timeSec * 120f) % (pillHalfW * 2.8f)) - 30f

                    // Golden radial halo behind tag
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFD54F).copy(alpha = 0.36f * pulse),
                                Color(0xFFFFAB00).copy(alpha = 0.14f * pulse),
                                Color.Transparent
                            ),
                            center = Offset(playerTagX, playerTagY - pillH * 0.4f),
                            radius = pillHalfW * 1.45f
                        ),
                        radius = pillHalfW * 1.45f,
                        center = Offset(playerTagX, playerTagY - pillH * 0.4f)
                    )

                    // Shimmering gold pill
                    val goldBrush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFC98A00),
                            Color(0xFFFFD54F),
                            Color(0xFFFFFDE7),
                            Color(0xFFFFB300),
                            Color(0xFFC98A00)
                        ),
                        start = Offset(shimmerX - 45f, playerTagY - pillH),
                        end = Offset(shimmerX + 45f, playerTagY)
                    )
                    drawRoundRect(
                        brush = goldBrush,
                        topLeft = Offset(playerTagX - pillHalfW, playerTagY - pillH),
                        size = Size(pillHalfW * 2f, pillH),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(pillH / 2f, pillH / 2f)
                    )
                    drawRoundRect(
                        color = Color(0xFFFFF176).copy(alpha = 0.7f + 0.3f * pulse),
                        topLeft = Offset(playerTagX - pillHalfW, playerTagY - pillH),
                        size = Size(pillHalfW * 2f, pillH),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(pillH / 2f, pillH / 2f),
                        style = Stroke(width = 2.4f)
                    )

                    // Orbiting twinkling golden 4-point sparkles
                    for (si in 0 until 4) {
                        val angle = engine.timeSec * 2.1f + si * (PI.toFloat() / 2f)
                        val sx = playerTagX + cos(angle) * (pillHalfW + 10f)
                        val sy = (playerTagY - pillH * 0.5f) + sin(angle) * (pillH * 0.72f)
                        val twinkle = 4f + 3.2f * ((sin(engine.timeSec * 7.5f + si * 2f) + 1f) * 0.5f)
                        val starPath = Path().apply {
                            moveTo(sx, sy - twinkle)
                            lineTo(sx + twinkle * 0.28f, sy - twinkle * 0.28f)
                            lineTo(sx + twinkle, sy)
                            lineTo(sx + twinkle * 0.28f, sy + twinkle * 0.28f)
                            lineTo(sx, sy + twinkle)
                            lineTo(sx - twinkle * 0.28f, sy + twinkle * 0.28f)
                            lineTo(sx - twinkle, sy)
                            lineTo(sx - twinkle * 0.28f, sy - twinkle * 0.28f)
                            close()
                        }
                        drawPath(starPath, color = Color(0xFFFFF59D).copy(alpha = 0.85f))
                    }

                    tagPaint.color = android.graphics.Color.rgb(45, 25, 0)
                    tagPaint.clearShadowLayer()
                    drawContext.canvas.nativeCanvas.drawText(
                        tagLabel,
                        playerTagX,
                        playerTagY - 7.5f,
                        tagPaint
                    )
                } else {
                    val accent = RankCatalog.tagColor(activeTagKey, isCreator)
                    drawRoundRect(
                        color = AbyssDeep.copy(alpha = 0.72f),
                        topLeft = Offset(playerTagX - pillHalfW, playerTagY - pillH),
                        size = Size(pillHalfW * 2f, pillH),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(pillH / 2f, pillH / 2f)
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(playerTagX - pillHalfW, playerTagY - pillH),
                        size = Size(pillHalfW * 2f, pillH),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(pillH / 2f, pillH / 2f),
                        style = Stroke(width = 1.8f)
                    )
                    tagPaint.color = accent.toArgb()
                    tagPaint.setShadowLayer(2f, 0f, 1f, android.graphics.Color.BLACK)
                    drawContext.canvas.nativeCanvas.drawText(
                        tagLabel,
                        playerTagX,
                        playerTagY - 7.5f,
                        tagPaint
                    )
                    if (!RankCatalog.tagIncludesName(activeTagKey, isCreator)) {
                        namePaint.color = android.graphics.Color.WHITE
                        drawContext.canvas.nativeCanvas.drawText(
                            profile.displayName,
                            playerTagX,
                            playerTagY + 21f,
                            namePaint
                        )
                    }
                }

                // Particles
                for (pt in engine.particles) {
                    val a = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                    drawCircle(pt.color.copy(alpha = a), radius = pt.radius * a, center = Offset(pt.x, pt.y))
                }

                // Floating reward/damage popups
                for (ft in engine.floatingTexts) {
                    val a = ((ft.life / ft.maxLife).coerceIn(0f, 1f) * 255).toInt()
                    popupPaint.color = ft.color.toArgb()
                    popupPaint.alpha = a
                    popupPaint.textSize = 28f * ft.scale
                    drawContext.canvas.nativeCanvas.drawText(ft.text, ft.x, ft.y, popupPaint)
                }
            }

            // Damage red screen vignette
            if (hud.damageFlash > 0.02f) {
                drawRect(
                    brush = Brush.radialGradient(
                        listOf(Color.Transparent, CoralDanger.copy(alpha = hud.damageFlash * 0.45f)),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = maxOf(size.width, size.height) * 0.72f
                    ),
                    size = size
                )
            }

            // Arcade speed lines during Turbo or Gold Rush!
            if (engine.isBoostingInput || engine.goldRushTimer > 0f) {
                val lineColor = if (engine.goldRushTimer > 0f) SunGold.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.22f)
                for (sl in 0 until 8) {
                    val sy = ((sl * 97f + engine.timeSec * 380f) % size.height)
                    val sx = ((sl * 211f + engine.timeSec * 920f) % size.width)
                    drawLine(lineColor, Offset(sx, sy), Offset(sx + 68f, sy), strokeWidth = 2.6f, cap = StrokeCap.Round)
                }
            }

            // Player-centered infinite Mini-Radar (±3600px range)
            val radarW = 204f
            val radarH = 56f
            val radarX = (size.width - radarW) / 2f
            val radarY = 18f
            val radarHalfSpan = 3600f
            val radarMinX = engine.playerX - radarHalfSpan
            val radarSpan = radarHalfSpan * 2f

            drawRoundRect(
                color = AbyssDeep.copy(alpha = 0.72f),
                topLeft = Offset(radarX, radarY),
                size = Size(radarW, radarH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
            )
            drawRoundRect(
                color = selectedMap.accentColor.copy(alpha = 0.65f),
                topLeft = Offset(radarX, radarY),
                size = Size(radarW, radarH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f),
                style = Stroke(width = 1.6f)
            )
            for (lm in engine.landmarks) {
                val rel = (lm.x - radarMinX) / radarSpan
                if (rel !in 0f..1f) continue
                val lx = radarX + rel * radarW
                val ly = if (lm.isSurface) radarY + 8f else radarY + radarH - 12f
                drawRect(
                    color = selectedMap.cityWindow.copy(alpha = 0.38f),
                    topLeft = Offset(lx - 2f, ly),
                    size = Size(4f, if (lm.isSurface) 4f else 10f)
                )
            }
            for (prey in engine.preys) {
                if (prey.type == PreyType.TREASURE_CHEST || prey.type == PreyType.SUNKEN_CARGO || prey.type == PreyType.GEM_FISH) {
                    val rel = (prey.x - radarMinX) / radarSpan
                    if (rel !in 0f..1f) continue
                    val rx = radarX + rel * radarW
                    val ry = radarY + (prey.y / engine.worldHeight).coerceIn(0f, 1f) * radarH
                    drawCircle(
                        color = if (prey.type == PreyType.GEM_FISH) GemAmethyst else SunGold,
                        radius = 2.8f,
                        center = Offset(rx, ry)
                    )
                }
            }
            for (rh in engine.remoteHunters) {
                val rel = ((rh.x - radarMinX) / radarSpan).coerceIn(0.02f, 0.98f)
                val rx = radarX + rel * radarW
                val ry = radarY + (rh.y / engine.worldHeight).coerceIn(0f, 1f) * radarH
                drawCircle(
                    color = if (rh.isFriend) EmeraldHealth else BioCyan,
                    radius = if (rh.isFriend) 4.4f else 3.5f,
                    center = Offset(rx, ry)
                )
            }
            val pry = radarY + (engine.playerY / engine.worldHeight).coerceIn(0f, 1f) * radarH
            drawCircle(color = Color.White, radius = 4.2f, center = Offset(radarX + radarW / 2f, pry))

            // Floating Virtual Joystick visual
            if (joyActive) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = 115f,
                    center = Offset(joyOriginX, joyOriginY)
                )
                drawCircle(
                    color = BioCyan.copy(alpha = 0.55f),
                    radius = 115f,
                    center = Offset(joyOriginX, joyOriginY),
                    style = Stroke(width = 3.5f)
                )
                drawCircle(
                    color = BioCyan.copy(alpha = 0.85f),
                    radius = 44f,
                    center = Offset(joyKnobX, joyKnobY)
                )
            }
        }

        // Top HUD Overlay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Vital Bars
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    HudMiniBar("VIDA", hud.hp / hud.maxHp, EmeraldHealth, CoralDanger)
                    HudMiniBar("TURBO", hud.boost / hud.maxBoost, BioCyan, BioCyan)
                    HudMiniBar(
                        if (hud.goldRushActive) "¡FIEBRE DORADA!" else "FIEBRE",
                        hud.goldRushCharge / 100f,
                        SunGold,
                        PlasmaOrange
                    )
                }

                Spacer(Modifier.width(12.dp))

                // Score & Rewards Cluster
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatCompactNumber(hud.score),
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
                        color = Color.White
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        CurrencyPill(value = hud.coinsEarned, isGem = false)
                        CurrencyPill(value = hud.gemsEarned, isGem = true)
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        if (gameMode != OnlineGameMode.CLASSIC || activeRoomName != null) {
                            Surface(
                                color = gameMode.accent.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, gameMode.accent.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = activeRoomName?.take(14) ?: gameMode.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                    color = gameMode.accent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (hud.combo > 1) {
                            Text(
                                text = "COMBO x${hud.combo}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SunGold
                            )
                        }
                        Text(
                            text = "${hud.activeZoneName} • Prof ${hud.depthMeters}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = BioCyan
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VoiceMicButton(
                        micEnabled = micEnabled,
                        isModMuted = isModMuted,
                        voiceLevel = voiceLevel,
                        onClick = onToggleMic,
                        testTag = "game_mic_button"
                    )
                    IconButton(
                        onClick = {
                            engine.isPaused = !engine.isPaused
                            soundEffects.setMusicPaused(engine.isPaused)
                            hud = engine.hudState(onlineHunters.size.coerceAtLeast(1))
                        },
                        modifier = Modifier.testTag("game_pause_button")
                    ) {
                        Surface(
                            color = AbyssDeep.copy(alpha = 0.72f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, BioCyan.copy(alpha = 0.5f))
                        ) {
                            Icon(
                                imageVector = if (hud.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                contentDescription = stringResource(R.string.nav_pause),
                                tint = Color.White,
                                modifier = Modifier.padding(8.dp).size(20.dp)
                            )
                        }
                    }
                }
            }

            if (activeSpeakers.isNotEmpty()) {
                VoiceTalkingPill(
                    speakers = activeSpeakers,
                    modifier = Modifier.align(Alignment.End)
                )
            }

            // Active Power Banner
            AnimatedVisibility(
                visible = hud.activePowerBanner != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Surface(
                    color = shark.power.color.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.5.dp, shark.power.color)
                ) {
                    Text(
                        text = hud.activePowerBanner ?: "",
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 18.sp),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Bottom-right Action Controls: PODER & TURBO
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(end = 18.dp, bottom = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // Superpower Button with radial charge ring
            val powerReady = hud.powerCharge >= 100f
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(72.dp)
                    .testTag("game_power_button")
                    .pointerInput(engine) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            engine.triggerPower()
                            waitForUpOrCancellation()
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(color = AbyssDeep.copy(alpha = 0.78f))
                    drawArc(
                        color = Color.White.copy(alpha = 0.16f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 6f)
                    )
                    drawArc(
                        color = if (powerReady) shark.power.color else shark.power.color.copy(alpha = 0.55f),
                        startAngle = -90f,
                        sweepAngle = (hud.powerCharge / 100f) * 360f,
                        useCenter = false,
                        style = Stroke(width = 6.5f, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = stringResource(R.string.action_power),
                        tint = if (powerReady) shark.power.color else Color.White.copy(alpha = 0.55f),
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = if (powerReady) "PODER" else "${hud.powerCharge.toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = if (powerReady) Color.White else TextSecondary
                    )
                }
            }

            // Hold-to-Turbo Button
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(84.dp)
                    .testTag("game_turbo_button")
                    .pointerInput(engine) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            engine.isBoostingInput = true
                            waitForUpOrCancellation()
                            engine.isBoostingInput = false
                        }
                    }
            ) {
                Surface(
                    color = if (engine.isBoostingInput) BioCyan else AbyssDeep.copy(alpha = 0.8f),
                    shape = CircleShape,
                    border = BorderStroke(2.5.dp, BioCyan),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FlashOn,
                            contentDescription = stringResource(R.string.action_turbo),
                            tint = if (engine.isBoostingInput) AbyssDeep else BioCyan,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = stringResource(R.string.action_turbo),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (engine.isBoostingInput) AbyssDeep else Color.White
                        )
                    }
                }
            }
        }

        // Control hint pill on bottom-left (fades once player uses joystick)
        if (!joyActive && engine.timeSec < 6f && !hud.isPaused && !hud.isGameOver) {
            Surface(
                color = AbyssDeep.copy(alpha = 0.6f),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(start = 18.dp, bottom = 36.dp)
            ) {
                Text(
                    text = "Desliza para nadar",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // Pause Overlay
        if (hud.isPaused && !hud.isGameOver) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AbyssDeep.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = OceanCard,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.5.dp, BioCyan.copy(alpha = 0.6f)),
                    modifier = Modifier.padding(24.dp).fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("PAUSA", style = MaterialTheme.typography.displaySmall, color = Color.White)
                        Text(
                            text = "${shark.name}  •  ${hud.kills} presas",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondary
                        )
                        Button(
                            onClick = {
                                engine.isPaused = false
                                soundEffects.setMusicPaused(false)
                                hud = engine.hudState(onlineHunters.size.coerceAtLeast(1))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BioCyan, contentColor = AbyssDeep),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp)
                        ) {
                            Text(stringResource(R.string.nav_resume), style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onExitToHub,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(stringResource(R.string.nav_menu), color = Color.White, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Game Over Results Card
        if (hud.isGameOver) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AbyssDeep.copy(alpha = 0.80f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = OceanCard,
                    shape = RoundedCornerShape(26.dp),
                    border = BorderStroke(1.8.dp, SunGold.copy(alpha = 0.7f)),
                    modifier = Modifier.padding(20.dp).fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "¡FIN DE LA CAZA!",
                            style = MaterialTheme.typography.headlineMedium,
                            color = SunGold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = formatCompactNumber(hud.score) + " PTS",
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp),
                            color = Color.White
                        )
                        Text(
                            text = "${hud.kills} presas cazadas  •  Guardado online",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EmeraldHealth
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(vertical = 6.dp)
                        ) {
                            Surface(
                                color = AbyssDeep.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SunGold.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = SunGold, modifier = Modifier.size(20.dp))
                                    Text("+${hud.coinsEarned}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                }
                            }
                            Surface(
                                color = AbyssDeep.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, GemAmethyst.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.Diamond, contentDescription = null, tint = GemAmethyst, modifier = Modifier.size(20.dp))
                                    Text("+${hud.gemsEarned}", style = MaterialTheme.typography.titleMedium, color = Color.White)
                                }
                            }
                        }

                        Button(
                            onClick = { restartSeed += 1 },
                            colors = ButtonDefaults.buttonColors(containerColor = SunGold, contentColor = AbyssDeep),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("retry_hunt_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.nav_retry), style = MaterialTheme.typography.labelLarge)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenShop,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Filled.Storefront, contentDescription = null, tint = BioCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.nav_sharks), color = Color.White, style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp))
                            }
                            OutlinedButton(
                                onClick = onExitToHub,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(stringResource(R.string.nav_menu), color = Color.White, style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudMiniBar(
    label: String,
    progress: Float,
    color: Color,
    lowColor: Color
) {
    val activeColor = if (progress < 0.28f) lowColor else color
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
            color = Color.White,
            modifier = Modifier.width(66.dp),
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(9.dp)
                .clip(RoundedCornerShape(50))
                .background(AbyssDeep.copy(alpha = 0.72f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(9.dp)
                    .clip(RoundedCornerShape(50))
                    .background(activeColor)
            )
        }
    }
}
