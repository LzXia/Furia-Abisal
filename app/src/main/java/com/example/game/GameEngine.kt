package com.example.game

import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class GameEngine(
    val spec: SharkSpec,
    val map: OceanMapSpec,
    private val biteLevel: Int,
    private val speedLevel: Int,
    private val boostLevel: Int,
    private val soundEffects: SoundEffects,
    private val cityDensity: String = "MEDIA",
    val gameMode: OnlineGameMode = OnlineGameMode.CLASSIC
) {
    val worldHeight = 2600f
    val surfaceY = 300f
    private val chunkSize = 1800f

    val maxHp: Float = spec.effectiveHp(biteLevel, boostLevel)
    val maxBoost: Float = spec.effectiveBoost(boostLevel)
    val damage: Float = spec.effectiveDamage(biteLevel)
    val baseSpeed: Float = spec.effectiveSpeed(speedLevel)

    var playerX = 1800f
    var playerY = 660f
    var playerVx = 120f
    var playerVy = 0f
    var heading = 0f
    var swimPhase = 0f
    var jawOpen = 0.1f

    var hp = maxHp
    var boost = maxBoost
    var powerCharge = 35f
    var goldRushCharge = 0f
    var goldRushTimer = 0f
    var invulnTimer = 0f
    var powerBannerTimer = 0f
    var powerBannerText: String? = null
    var damageFlash = 0f
    var screenShake = 0f
    var timeSec = 0f

    var score = 0L
    var coinsEarned = 0L
    var gemsEarned = 0L
    var kills = 0
    var combo = 1
    var comboTimer = 0f

    var isPaused = false
    var isGameOver = false
    var isBoostingInput = false
    var joyX = 0f
    var joyY = 0f

    var cameraX = playerX
    var cameraY = playerY

    private var nextId = 1
    private var spawnTimer = 0f
    private var gemFishTimer = 300f // 1 special purple gem fish every 5 minutes
    private val modeDangerMult = if (gameMode == OnlineGameMode.SURVIVAL) 1.35f else 1.0f
    private val modeGoldMult = if (gameMode == OnlineGameMode.GOLD_RUSH) 1.18f else 1.0f
    private val modeScoreMult = if (gameMode == OnlineGameMode.SURVIVAL) 2.0f else 1.0f
    private var hungerDrainPerSec = (2.35f + spec.tier * 0.50f) * map.dangerBoost * modeDangerMult

    private val loadedChunks = mutableSetOf<Int>()
    private val landmarkChunkMap = mutableMapOf<WorldLandmark, Int>()
    private val seaweedChunkMap = mutableMapOf<Seaweed, Int>()
    private var lastPlayerChunk = Int.MIN_VALUE

    val preys = mutableListOf<PreyEntity>()
    val particles = mutableListOf<Particle>()
    val floatingTexts = mutableListOf<FloatingText>()
    val bubbles = mutableListOf<Bubble>()
    val seaweeds = mutableListOf<Seaweed>()
    val landmarks = mutableListOf<WorldLandmark>()
    val powerWaves = mutableListOf<PowerWave>()
    val remoteHunters = mutableListOf<RemoteHunterRender>()

    init {
        repeat(95) {
            bubbles.add(
                Bubble(
                    x = playerX + (Random.nextFloat() - 0.5f) * 3400f,
                    y = surfaceY + Random.nextFloat() * (worldHeight - surfaceY),
                    radius = 2f + Random.nextFloat() * 5.8f,
                    speed = 28f + Random.nextFloat() * 64f,
                    wobblePhase = Random.nextFloat() * 6.28f
                )
            )
        }

        ensureChunksAround(playerX)

        repeat(78) { spawnRandomPrey() }
        // Place guaranteed exciting loot & city life right near start
        preys.add(PreyEntity(nextId++, PreyType.TREASURE_CHEST, playerX + 340f, surfaceY + 460f, 0f, 0f))
        preys.add(PreyEntity(nextId++, PreyType.SUNKEN_CARGO, playerX + 540f, worldHeight - 130f, 0f, 0f))
        preys.add(PreyEntity(nextId++, PreyType.GOLD_FISH, playerX + 220f, surfaceY + 190f, 110f, 0f))
        preys.add(PreyEntity(nextId++, PreyType.SWIMMER, playerX - 240f, surfaceY + 8f, 65f, 0f))
        preys.add(PreyEntity(nextId++, PreyType.HELICOPTER, playerX + 320f, surfaceY - 140f, 150f, 0f))
        soundEffects.playSharkCall(spec)
    }

    /** Generates infinite ocean chunks deterministically left & right around playerX. */
    private fun ensureChunksAround(worldX: Float) {
        val currentChunk = floor(worldX / chunkSize).toInt()
        if (currentChunk == lastPlayerChunk) return
        lastPlayerChunk = currentChunk

        for (chunkIdx in (currentChunk - 2)..(currentChunk + 2)) {
            if (chunkIdx !in loadedChunks) {
                loadedChunks.add(chunkIdx)
                generateChunk(chunkIdx)
            }
        }

        // Prune chunks far behind the camera to keep memory tiny & 60fps locked
        val staleChunks = loadedChunks.filter { abs(it - currentChunk) > 4 }.toSet()
        if (staleChunks.isNotEmpty()) {
            loadedChunks.removeAll(staleChunks)
            landmarks.removeAll { lm -> (landmarkChunkMap[lm] ?: currentChunk) in staleChunks }
            landmarkChunkMap.entries.removeAll { it.value in staleChunks }
            seaweeds.removeAll { sw -> (seaweedChunkMap[sw] ?: currentChunk) in staleChunks }
            seaweedChunkMap.entries.removeAll { it.value in staleChunks }
        }
    }

    private fun generateChunk(chunkIdx: Int) {
        val rng = Random(chunkIdx.toLong() * 73856093L + map.id.hashCode().toLong() * 19349663L)
        val chunkStartX = chunkIdx * chunkSize
        val weedPalette = map.weedColors

        // Generate swaying kelp/coral flora across the chunk
        var wx = chunkStartX + 40f
        while (wx < chunkStartX + chunkSize) {
            val sw = Seaweed(
                x = wx,
                height = 95f + rng.nextFloat() * 165f,
                segments = 5,
                phase = rng.nextFloat() * 6.28f,
                color = weedPalette[rng.nextInt(weedPalette.size)]
            )
            seaweeds.add(sw)
            seaweedChunkMap[sw] = chunkIdx
            wx += 95f + rng.nextFloat() * 125f
        }

        // Scale architectural density by custom map cityDensity preset
        val landmarkCount = when (cityDensity) {
            "BAJA" -> 1 + rng.nextInt(2)
            "METROPOLIS" -> 4 + rng.nextInt(2)
            else -> 2 + rng.nextInt(2)
        }
        val floorKinds = listOf(
            LandmarkKind.CITY_TOWER,
            LandmarkKind.GLASS_DOME,
            LandmarkKind.SUNKEN_SHIP,
            LandmarkKind.TEMPLE_ARCH,
            LandmarkKind.CORAL_CASTLE,
            LandmarkKind.VOLCANO_VENT
        )

        for (i in 0 until landmarkCount) {
            val lx = chunkStartX + 140f + i * ((chunkSize - 280f) / landmarkCount.coerceAtLeast(1)) +
                rng.nextFloat() * 140f
            val isSurface = rng.nextFloat() < 0.24f
            val lm = if (isSurface) {
                if (rng.nextBoolean()) {
                    WorldLandmark(LandmarkKind.LIGHTHOUSE, lx, surfaceY, 78f, 225f, abs(chunkIdx * 17 + i), isSurface = true)
                } else {
                    WorldLandmark(LandmarkKind.HARBOR_PIER, lx, surfaceY, 520f, 40f, abs(chunkIdx * 19 + i), isSurface = true)
                }
            } else {
                val kind = floorKinds[rng.nextInt(floorKinds.size)]
                val (w, h) = when (kind) {
                    LandmarkKind.CITY_TOWER -> (125f + rng.nextFloat() * 45f) to (390f + rng.nextFloat() * 300f)
                    LandmarkKind.GLASS_DOME -> (300f + rng.nextFloat() * 90f) to (180f + rng.nextFloat() * 40f)
                    LandmarkKind.SUNKEN_SHIP -> (260f + rng.nextFloat() * 50f) to (205f + rng.nextFloat() * 30f)
                    LandmarkKind.TEMPLE_ARCH -> (240f + rng.nextFloat() * 50f) to (270f + rng.nextFloat() * 55f)
                    LandmarkKind.CORAL_CASTLE -> (290f + rng.nextFloat() * 45f) to (335f + rng.nextFloat() * 55f)
                    else -> (230f + rng.nextFloat() * 45f) to (250f + rng.nextFloat() * 40f)
                }
                WorldLandmark(kind, lx, worldHeight - 95f, w, h, abs(chunkIdx * 31 + i))
            }
            landmarks.add(lm)
            landmarkChunkMap[lm] = chunkIdx
        }

        // Seed bonus treasures / cargo boxes when exploring new chunks!
        if (rng.nextFloat() < 0.65f) {
            val treasureType = if (rng.nextBoolean()) PreyType.TREASURE_CHEST else PreyType.SUNKEN_CARGO
            preys.add(
                PreyEntity(
                    id = nextId++,
                    type = treasureType,
                    x = chunkStartX + 220f + rng.nextFloat() * (chunkSize - 440f),
                    y = worldHeight - 132f,
                    vx = 0f,
                    vy = 0f
                )
            )
        }
    }

    fun syncRemoteHunters(hunters: List<RemoteHunterRender>) {
        remoteHunters.clear()
        remoteHunters.addAll(hunters)
    }

    fun triggerPower() {
        if (isPaused || isGameOver || powerCharge < 100f) return
        powerCharge = 0f
        powerBannerText = "¡${spec.power.title.uppercase()}!"
        powerBannerTimer = 1.9f
        screenShake = 14f
        soundEffects.playPower()

        when (spec.power) {
            SharkPowerType.SONIC_WAVE -> {
                powerWaves.add(PowerWave(playerX, playerY, 40f, 440f, spec.power.color, 0.7f, 0.7f))
                preys.filter { dist(it.x, it.y, playerX, playerY) < 420f && it.type.minTier <= spec.tier + 1 }.forEach { p ->
                    p.stunnedTimer = 3.0f
                    val ang = atan2(playerY - p.y, playerX - p.x)
                    p.vx += cos(ang) * 240f
                    p.vy += sin(ang) * 240f
                }
            }
            SharkPowerType.LIGHTNING_STORM -> {
                powerWaves.add(PowerWave(playerX, playerY, 30f, 490f, spec.power.color, 0.65f, 0.65f))
                val targets = preys.filter { dist(it.x, it.y, playerX, playerY) < 480f }
                targets.forEach { consumePrey(it, bonusMult = 1.5f) }
                preys.removeAll(targets.toSet())
            }
            SharkPowerType.GOLD_FRENZY -> {
                powerWaves.add(PowerWave(playerX, playerY, 30f, 450f, Color(0xFFFFD54F), 0.7f, 0.7f))
                hp = (hp + maxHp * 0.30f).coerceAtMost(maxHp)
                preys.filter { dist(it.x, it.y, playerX, playerY) < 460f }.forEach { it.golden = true }
                floatingTexts.add(FloatingText(playerX, playerY - 40f, -70f, "+ORO Y VIDA!", Color(0xFFFFD54F), 1.3f))
            }
            SharkPowerType.ALPHA_LUNGE -> {
                invulnTimer = 3.2f
                boost = maxBoost
                playerVx = cos(heading) * baseSpeed * 2.2f
                playerVy = sin(heading) * baseSpeed * 2.2f
                powerWaves.add(PowerWave(playerX, playerY, 30f, 320f, Color(0xFFFF5252), 0.55f, 0.55f))
            }
            SharkPowerType.VENOM_CLOUD -> {
                powerWaves.add(PowerWave(playerX, playerY, 50f, 520f, Color(0xFF76FF03), 0.9f, 0.9f))
                val targets = preys.filter { dist(it.x, it.y, playerX, playerY) < 460f }
                targets.forEach { consumePrey(it, bonusMult = 1.8f) }
                preys.removeAll(targets.toSet())
            }
            SharkPowerType.SPECTRAL_PORTAL -> {
                invulnTimer = 4.0f
                powerWaves.add(PowerWave(playerX, playerY, 40f, 480f, Color(0xFF18FFFF), 0.85f, 0.85f))
                coinsEarned += (90 * spec.goldMultiplier * modeGoldMult).toLong()
                floatingTexts.add(FloatingText(playerX, playerY - 45f, -75f, "+ESCUDO ESPECTRAL!", Color(0xFF18FFFF), 1.3f))
            }
            SharkPowerType.MAGMA_ERUPTION -> {
                invulnTimer = 2.6f
                powerWaves.add(PowerWave(playerX, playerY, 50f, 580f, Color(0xFFFF6D00), 0.8f, 0.8f))
                val targets = preys.filter { dist(it.x, it.y, playerX, playerY) < 550f }
                targets.forEach { consumePrey(it, bonusMult = 2.0f) }
                preys.removeAll(targets.toSet())
                spawnBurst(playerX, playerY, Color(0xFFFFAB00), 28)
            }
            SharkPowerType.PLASMA_BEAM -> {
                powerWaves.add(PowerWave(playerX, playerY, 60f, 680f, Color(0xFFFF4081), 0.65f, 0.65f, isBeam = true, angle = heading))
                val targets = preys.filter { dist(it.x, it.y, playerX, playerY) < 620f }
                targets.forEach { consumePrey(it, bonusMult = 2.2f) }
                preys.removeAll(targets.toSet())
            }
            SharkPowerType.FROST_BLIZZARD -> {
                hp = (hp + maxHp * 0.45f).coerceAtMost(maxHp)
                powerWaves.add(PowerWave(playerX, playerY, 40f, 560f, Color(0xFF80D8FF), 0.9f, 0.9f))
                preys.filter { dist(it.x, it.y, playerX, playerY) < 540f }.forEach { it.stunnedTimer = 5f }
                floatingTexts.add(FloatingText(playerX, playerY - 45f, -65f, "+CURACIÓN!", Color(0xFF80D8FF), 1.3f))
            }
            SharkPowerType.COSMIC_NOVA -> {
                invulnTimer = 3.5f
                hp = maxHp
                powerWaves.add(PowerWave(playerX, playerY, 60f, 700f, Color(0xFFE040FB), 0.95f, 0.95f))
                val targets = preys.filter { dist(it.x, it.y, playerX, playerY) < 680f }
                targets.forEach { consumePrey(it, bonusMult = 2.0f) }
                preys.removeAll(targets.toSet())
                floatingTexts.add(FloatingText(playerX, playerY - 50f, -80f, "¡NOVA CÓSMICA!", Color(0xFFE040FB), 1.4f))
            }
        }
    }

    fun update(dtRaw: Float) {
        if (isPaused || isGameOver) return
        val dt = dtRaw.coerceIn(0.001f, 0.05f)
        timeSec += dt

        if (invulnTimer > 0f) invulnTimer -= dt
        if (damageFlash > 0f) damageFlash = (damageFlash - dt * 2.5f).coerceAtLeast(0f)
        if (screenShake > 0f) screenShake = (screenShake - dt * 28f).coerceAtLeast(0f)
        if (powerBannerTimer > 0f) {
            powerBannerTimer -= dt
            if (powerBannerTimer <= 0f) powerBannerText = null
        }
        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) combo = 1
        }
        if (goldRushTimer > 0f) {
            goldRushTimer -= dt
            boost = maxBoost
            if (goldRushTimer <= 0f) goldRushCharge = 0f
        }

        val inAir = playerY < surfaceY
        val isBoosting = (isBoostingInput && boost > 5f) || goldRushTimer > 0f || invulnTimer > 0f
        if (isBoosting && goldRushTimer <= 0f && invulnTimer <= 0f) {
            boost = (boost - 34f * dt).coerceAtLeast(0f)
        } else {
            boost = (boost + 18f * dt).coerceAtMost(maxBoost)
        }

        val joyMag = hypot(joyX, joyY).coerceAtMost(1f)
        val targetSpeed = if (isBoosting) baseSpeed * 1.68f else baseSpeed * (0.45f + 0.55f * joyMag)

        if (!inAir) {
            if (joyMag > 0.08f) {
                val desiredVx = (joyX / joyMag) * targetSpeed
                val desiredVy = (joyY / joyMag) * targetSpeed
                val accel = if (isBoosting) 9.5f else 6.8f
                playerVx += (desiredVx - playerVx) * (accel * dt).coerceAtMost(1f)
                playerVy += (desiredVy - playerVy) * (accel * dt).coerceAtMost(1f)
            } else {
                playerVx *= (1f - 1.6f * dt).coerceAtLeast(0f)
                playerVy *= (1f - 2.0f * dt).coerceAtLeast(0f)
                if (hypot(playerVx, playerVy) < 90f) {
                    playerVx += cos(heading) * 140f * dt
                }
            }
        } else {
            playerVy += 680f * dt
        }

        val prevInAir = playerY < surfaceY
        playerX += playerVx * dt
        playerY += playerVy * dt

        // INFINITE HORIZONTAL OCEAN! No left/right walls; keep vertical sky/floor bounds.
        if (playerY < -240f) { playerY = -240f; playerVy = 120f }
        if (playerY > worldHeight - 90f) { playerY = worldHeight - 90f; playerVy = -abs(playerVy) * 0.4f }

        // Keep infinite ocean chunks generated seamlessly around the shark
        ensureChunksAround(playerX)

        if ((playerY < surfaceY) != prevInAir) {
            spawnBurst(playerX, surfaceY, Color(0xFFE0F7FA), 14)
            soundEffects.playSplash()
        }

        if (hypot(playerVx, playerVy) > 25f) {
            heading = atan2(playerVy, playerVx)
        }
        swimPhase += dt * (if (isBoosting) 16f else 8.5f)

        val lookAheadX = cos(heading) * 75f
        val lookAheadY = sin(heading) * 40f
        cameraX += (playerX + lookAheadX - cameraX) * (5.2f * dt).coerceAtMost(1f)
        cameraY += (playerY + lookAheadY - cameraY) * (5.2f * dt).coerceAtMost(1f)

        val depthMult = if (playerY > 1400f) 1.2f else 1f
        hp -= (hungerDrainPerSec + timeSec * 0.015f) * depthMult * dt

        var closePrey = false
        val biteRadius = 56f * spec.bodyScale + (if (isBoosting) 14f else 0f)
        val consumed = mutableListOf<PreyEntity>()

        for (prey in preys) {
            prey.phase += dt * 2.5f
            if (prey.stunnedTimer > 0f) {
                prey.stunnedTimer -= dt
            } else {
                updatePreyMovement(prey, dt)
            }
            val d = dist(prey.x, prey.y, playerX, playerY)
            if (d < biteRadius + 95f && prey.type != PreyType.MINE) {
                closePrey = true
            }
            if (d < biteRadius + prey.type.radius) {
                val canEat = spec.tier >= prey.type.minTier || goldRushTimer > 0f || invulnTimer > 0f
                if (canEat) {
                    consumed.add(prey)
                    consumePrey(prey, bonusMult = 1f)
                } else if (invulnTimer <= 0f) {
                    val dmg = prey.type.damage * modeDangerMult
                    hp -= dmg
                    invulnTimer = 0.75f
                    damageFlash = 0.85f
                    screenShake = 12f
                    soundEffects.playHit()
                    floatingTexts.add(
                        FloatingText(playerX, playerY - 35f, -55f, "-${dmg.toInt()} HP", Color(0xFFFF5252), 1.15f)
                    )
                    val pushAng = atan2(playerY - prey.y, playerX - prey.x)
                    playerVx += cos(pushAng) * 280f
                    playerVy += sin(pushAng) * 280f
                    if (prey.type == PreyType.MINE) {
                        consumed.add(prey)
                        spawnBurst(prey.x, prey.y, Color(0xFFFF6D00), 20)
                    }
                }
            }
        }
        preys.removeAll(consumed.toSet())
        // Prune prey far away from the player in the endless ocean (keep purple gem fish farther)
        preys.removeAll { it.type != PreyType.GEM_FISH && abs(it.x - playerX) > 4500f }
        preys.removeAll { it.type == PreyType.GEM_FISH && abs(it.x - playerX) > 6500f }

        jawOpen += ((if (closePrey || consumed.isNotEmpty()) 1f else 0.08f) - jawOpen) * (12f * dt).coerceAtMost(1f)

        // Wrap ambient bubbles endlessly around cameraX
        for (b in bubbles) {
            b.y -= b.speed * dt
            b.x += sin(timeSec * 2f + b.wobblePhase) * 14f * dt
            if (b.x < cameraX - 1800f) b.x += 3600f
            if (b.x > cameraX + 1800f) b.x -= 3600f
            if (b.y < surfaceY) {
                b.y = worldHeight - 40f
                b.x = cameraX + (Random.nextFloat() - 0.5f) * 3400f
            }
        }

        val pIt = particles.iterator()
        while (pIt.hasNext()) {
            val p = pIt.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vy += p.gravity * dt
            p.life -= dt
            if (p.life <= 0f) pIt.remove()
        }

        val tIt = floatingTexts.iterator()
        while (tIt.hasNext()) {
            val t = tIt.next()
            t.y += t.vy * dt
            t.life -= dt
            if (t.life <= 0f) tIt.remove()
        }

        val wIt = powerWaves.iterator()
        while (wIt.hasNext()) {
            val w = wIt.next()
            w.radius += (w.maxRadius - w.radius) * 6.5f * dt
            w.life -= dt
            if (w.life <= 0f) wIt.remove()
        }

        for (h in remoteHunters) {
            h.x += (h.targetX - h.x) * (3.5f * dt).coerceAtMost(1f)
            h.y += (h.targetY - h.y) * (3.5f * dt).coerceAtMost(1f)
        }

        spawnTimer += dt
        if (spawnTimer > 0.28f && preys.size < 95) {
            spawnTimer = 0f
            spawnRandomPrey()
        }

        // Rare purple gem fish: strictly 1 every 5 minutes (300s)
        gemFishTimer -= dt
        if (gemFishTimer <= 0f) {
            val hasGemFish = preys.any { it.type == PreyType.GEM_FISH }
            if (!hasGemFish) {
                val side = if (Random.nextBoolean()) 1f else -1f
                val gx = playerX + side * (320f + Random.nextFloat() * 320f)
                val gy = surfaceY + 180f + Random.nextFloat() * 580f
                val dir = if (side > 0f) -1f else 1f
                preys.add(PreyEntity(nextId++, PreyType.GEM_FISH, gx, gy, dir * PreyType.GEM_FISH.speed, 0f))
                powerBannerText = "¡PEZ MORADO DE GEMAS!"
                powerBannerTimer = 2.6f
                soundEffects.playGem()
            }
            gemFishTimer = 300f
        }

        if (hp <= 0f) {
            hp = 0f
            isGameOver = true
        }
    }

    private fun updatePreyMovement(prey: PreyEntity, dt: Float) {
        prey.x += prey.vx * dt
        prey.y += prey.vy * dt

        when (prey.type) {
            PreyType.SWIMMER, PreyType.BOAT, PreyType.JET_SKI -> {
                prey.y = surfaceY + if (prey.type == PreyType.BOAT) -6f else 6f
            }
            PreyType.SEAGULL -> {
                prey.y = (surfaceY - 125f + sin(timeSec * 2f + prey.phase) * 35f).coerceIn(50f, surfaceY - 50f)
            }
            PreyType.HELICOPTER -> {
                prey.y = (surfaceY - 155f + sin(timeSec * 1.4f + prey.phase) * 28f).coerceIn(60f, surfaceY - 85f)
            }
            PreyType.CRAB -> {
                prey.y = worldHeight - 108f
                prey.vy = 0f
            }
            PreyType.TREASURE_CHEST, PreyType.SUNKEN_CARGO -> {
                prey.vx = 0f
                prey.vy = 0f
            }
            else -> {
                if (prey.y < surfaceY + 45f) { prey.y = surfaceY + 45f; prey.vy = abs(prey.vy) }
                if (prey.y > worldHeight - 85f) { prey.y = worldHeight - 85f; prey.vy = -abs(prey.vy) }
            }
        }
        if (abs(prey.vx) > 5f) prey.facingRight = prey.vx > 0f
    }

    private fun consumePrey(prey: PreyEntity, bonusMult: Float) {
        kills += 1
        combo = (combo + 1).coerceAtMost(12)
        comboTimer = 2.8f

        val rushMult = if (goldRushTimer > 0f) 1.25f else if (prey.golden) 1.20f else 1f
        val goldMult = spec.goldMultiplier * map.goldMultiplier * modeGoldMult * rushMult * bonusMult
        val earnedScore = (prey.type.score * combo * goldMult * modeScoreMult).toLong()
        val earnedCoins = (prey.type.coins * goldMult).toLong()
        // Only the 5-minute purple gem fish drops gems: weighted 2..5 (mostly 2 or 3)
        val earnedGems = if (prey.type == PreyType.GEM_FISH) {
            val gRoll = Random.nextFloat()
            when {
                gRoll < 0.55f -> 2L
                gRoll < 0.85f -> 3L
                gRoll < 0.97f -> 4L
                else -> 5L
            }
        } else 0L

        score += earnedScore
        coinsEarned += earnedCoins
        gemsEarned += earnedGems
        hp = (hp + prey.type.heal).coerceAtMost(maxHp)
        boost = (boost + 8f).coerceAtMost(maxBoost)
        powerCharge = (powerCharge + 10f).coerceAtMost(100f)

        if (goldRushTimer <= 0f) {
            val rushStep = if (gameMode == OnlineGameMode.GOLD_RUSH) 14f else 8f
            goldRushCharge = (goldRushCharge + rushStep).coerceAtMost(100f)
            if (goldRushCharge >= 100f) {
                goldRushTimer = 7.5f
                powerBannerText = "¡FIEBRE DORADA!"
                powerBannerTimer = 2.2f
                soundEffects.playGoldRush()
            }
        }

        if (earnedGems > 0L) soundEffects.playGem()
        else if (prey.golden || prey.type == PreyType.GOLD_FISH) soundEffects.playCoin()
        else soundEffects.playSharkBite(spec, heavyPrey = prey.type.radius >= 34f)

        screenShake = (screenShake + if (prey.type.radius > 35f) 7f else 3f).coerceAtMost(16f)
        val burstColor = if (prey.golden || goldRushTimer > 0f) Color(0xFFFFD54F) else if (earnedGems > 0L) Color(0xFFE040FB) else Color(0xFF80D8FF)
        spawnBurst(prey.x, prey.y, burstColor, if (prey.type.radius > 35f) 14 else 7)

        val popupText = when {
            earnedGems > 0L -> "+$earnedGems GEMA  +$earnedCoins"
            combo >= 3 -> "x$combo +$earnedCoins"
            else -> "+$earnedCoins"
        }
        val popupColor = if (earnedGems > 0L) Color(0xFFE040FB) else if (combo >= 4) Color(0xFFFFD54F) else Color(0xFFFFFFFF)
        floatingTexts.add(FloatingText(prey.x, prey.y - 18f, -68f, popupText, popupColor, if (earnedGems > 0L) 1.2f else 1.0f))
    }

    private fun spawnBurst(x: Float, y: Float, color: Color, count: Int) {
        if (particles.size > 140) return
        repeat(count) {
            val ang = Random.nextFloat() * 2f * PI.toFloat()
            val spd = 70f + Random.nextFloat() * 220f
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(ang) * spd,
                    vy = sin(ang) * spd,
                    radius = 3f + Random.nextFloat() * 6f,
                    color = color,
                    life = 0.35f + Random.nextFloat() * 0.4f,
                    maxLife = 0.75f,
                    gravity = 90f
                )
            )
        }
    }

    private fun spawnRandomPrey() {
        val roll = Random.nextFloat()
        val type = when {
            roll < 0.17f -> PreyType.TROPICAL_FISH
            roll < 0.29f -> PreyType.CLOWN_FISH
            roll < 0.37f -> PreyType.GOLD_FISH
            roll < 0.44f -> PreyType.TURTLE
            roll < 0.50f -> PreyType.CRAB
            roll < 0.57f -> PreyType.SWIMMER
            roll < 0.62f -> PreyType.SEAGULL
            roll < 0.68f -> PreyType.DIVER
            roll < 0.72f -> PreyType.BARRACUDA
            roll < 0.76f -> PreyType.MANTA_RAY
            roll < 0.80f -> PreyType.ANGLER_FISH
            roll < 0.84f -> PreyType.JELLYFISH
            roll < 0.87f -> PreyType.JET_SKI
            roll < 0.90f -> PreyType.BOAT
            roll < 0.92f -> PreyType.HELICOPTER
            roll < 0.94f -> PreyType.RIVAL_SHARK
            roll < 0.955f -> PreyType.GIANT_SQUID
            roll < 0.968f -> PreyType.ORCA
            roll < 0.98f -> PreyType.SUBMARINE
            roll < 0.988f -> PreyType.MINE
            roll < 0.994f -> PreyType.SUNKEN_CARGO
            else -> PreyType.TREASURE_CHEST
        }
        val side = if (Random.nextBoolean()) 1f else -1f
        val spawnX = playerX + side * (480f + Random.nextFloat() * 2400f)
        val spawnY = when (type) {
            PreyType.SWIMMER, PreyType.BOAT, PreyType.JET_SKI -> surfaceY
            PreyType.SEAGULL -> surfaceY - 125f
            PreyType.HELICOPTER -> surfaceY - 155f
            PreyType.CRAB -> worldHeight - 108f
            PreyType.TREASURE_CHEST, PreyType.SUNKEN_CARGO -> worldHeight - 135f
            PreyType.ANGLER_FISH, PreyType.GIANT_SQUID -> 1500f + Random.nextFloat() * 900f
            PreyType.SUBMARINE, PreyType.MINE, PreyType.RIVAL_SHARK, PreyType.ORCA -> surfaceY + 380f + Random.nextFloat() * 1450f
            else -> surfaceY + 80f + Random.nextFloat() * 1400f
        }
        val dir = if (Random.nextBoolean()) 1f else -1f
        val vy = if (type in listOf(
                PreyType.BOAT, PreyType.JET_SKI, PreyType.SWIMMER, PreyType.SEAGULL,
                PreyType.HELICOPTER, PreyType.CRAB, PreyType.TREASURE_CHEST, PreyType.SUNKEN_CARGO
            )
        ) 0f
        else (Random.nextFloat() - 0.5f) * 35f
        preys.add(PreyEntity(nextId++, type, spawnX, spawnY, dir * type.speed, vy, phase = Random.nextFloat() * 6.28f))
    }

    private fun currentZoneName(): String {
        val sector = floor(playerX / chunkSize).toInt()
        val label = when (abs(sector) % 6) {
            0 -> map.cityZoneName
            1 -> "Faro del Horizonte"
            2 -> "Cementerio Naval"
            3 -> "Metrópolis Abisal"
            4 -> "Fosa Volcánica"
            else -> "Ciudadela Infinita"
        }
        val distMeters = ((playerX - 1800f) / 40f).toInt()
        val prefix = if (distMeters >= 0) "+${distMeters}m" else "${distMeters}m"
        return "$label • $prefix"
    }

    fun hudState(onlineCount: Int): HudState = HudState(
        hp = hp,
        maxHp = maxHp,
        boost = boost,
        maxBoost = maxBoost,
        powerCharge = powerCharge,
        goldRushCharge = goldRushCharge,
        goldRushActive = goldRushTimer > 0f,
        score = score,
        coinsEarned = coinsEarned,
        gemsEarned = gemsEarned,
        kills = kills,
        combo = combo,
        depthMeters = (((playerY - surfaceY).coerceAtLeast(0f)) / 18f).toInt(),
        isGameOver = isGameOver,
        isPaused = isPaused,
        activePowerBanner = powerBannerText,
        damageFlash = damageFlash,
        onlineCount = onlineCount,
        activeZoneName = currentZoneName()
    )

    private fun dist(x1: Float, y1: Float, x2: Float, y2: Float): Float = hypot(x2 - x1, y2 - y1)
}
