package com.example.game

import androidx.compose.ui.graphics.Color

enum class PreyType(
    val minTier: Int,
    val radius: Float,
    val hp: Float,
    val damage: Float,
    val score: Long,
    val coins: Long,
    val gems: Long,
    val heal: Float,
    val speed: Float,
    val label: String
) {
    TROPICAL_FISH(1, 16f, 10f, 0f, 25L, 8L, 0L, 4f, 110f, "Pez"),
    CLOWN_FISH(1, 14f, 10f, 0f, 20L, 7L, 0L, 3.5f, 95f, "Pez Payaso"),
    GOLD_FISH(1, 18f, 12f, 0f, 65L, 30L, 0L, 6f, 145f, "Pez Oro"),
    GEM_FISH(1, 20f, 15f, 0f, 140L, 25L, 2L, 12f, 175f, "Pez Gema"),
    TURTLE(1, 24f, 25f, 0f, 70L, 22L, 0L, 10f, 65f, "Tortuga"),
    SWIMMER(1, 22f, 18f, 0f, 90L, 28L, 0L, 14f, 70f, "Bañista"),
    SEAGULL(1, 19f, 14f, 0f, 110L, 35L, 0L, 11f, 130f, "Gaviota"),
    DIVER(2, 24f, 35f, 7f, 135L, 45L, 0L, 15f, 80f, "Buzo"),
    BARRACUDA(2, 26f, 45f, 10f, 150L, 48L, 0L, 16f, 210f, "Barracuda"),
    ANGLER_FISH(2, 28f, 55f, 12f, 190L, 65L, 0L, 20f, 100f, "Pez Linterna"),
    JELLYFISH(3, 25f, 40f, 14f, 160L, 50L, 0L, 8f, 48f, "Medusa"),
    BOAT(3, 52f, 95f, 10f, 320L, 110L, 0L, 22f, 95f, "Bote"),
    JET_SKI(2, 34f, 60f, 8f, 240L, 85L, 0L, 18f, 220f, "Moto Acuática"),
    RIVAL_SHARK(3, 42f, 110f, 18f, 380L, 125L, 0L, 28f, 185f, "Tiburón Rival"),
    GIANT_SQUID(4, 48f, 150f, 20f, 520L, 175L, 0L, 34f, 130f, "Calamar Gigante"),
    SUBMARINE(4, 62f, 220f, 24f, 680L, 240L, 0L, 36f, 120f, "Submarino"),
    MINE(5, 24f, 60f, 28f, 120L, 40L, 0L, 0f, 12f, "Mina"),
    TREASURE_CHEST(1, 28f, 10f, 0f, 400L, 180L, 0L, 20f, 0f, "Cofre"),
    CRAB(1, 20f, 18f, 0f, 85L, 28L, 0L, 12f, 85f, "Cangrejo"),
    MANTA_RAY(2, 34f, 60f, 8f, 210L, 70L, 0L, 18f, 145f, "Mantarraya"),
    ORCA(4, 52f, 160f, 22f, 590L, 200L, 0L, 38f, 210f, "Orca"),
    HELICOPTER(3, 46f, 100f, 14f, 460L, 165L, 0L, 26f, 170f, "Helicóptero"),
    SUNKEN_CARGO(1, 30f, 15f, 0f, 340L, 150L, 0L, 16f, 0f, "Caja Hundida")
}

enum class LandmarkKind {
    CITY_TOWER,
    GLASS_DOME,
    SUNKEN_SHIP,
    TEMPLE_ARCH,
    HARBOR_PIER,
    LIGHTHOUSE,
    VOLCANO_VENT,
    CORAL_CASTLE
}

class WorldLandmark(
    val kind: LandmarkKind,
    val x: Float,
    val baseY: Float,
    val width: Float,
    val height: Float,
    val seed: Int,
    val isSurface: Boolean = false
)

class PreyEntity(
    val id: Int,
    val type: PreyType,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var hp: Float = type.hp,
    var phase: Float = 0f,
    var facingRight: Boolean = true,
    var stunnedTimer: Float = 0f,
    var golden: Boolean = false
)

class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var color: Color,
    var life: Float,
    var maxLife: Float,
    var gravity: Float = 0f
)

class FloatingText(
    var x: Float,
    var y: Float,
    var vy: Float,
    val text: String,
    val color: Color,
    val scale: Float = 1f,
    var life: Float = 0.85f,
    val maxLife: Float = 0.85f
)

class Bubble(
    var x: Float,
    var y: Float,
    var radius: Float,
    var speed: Float,
    var wobblePhase: Float
)

class Seaweed(
    val x: Float,
    val height: Float,
    val segments: Int,
    val phase: Float,
    val color: Color
)

class PowerWave(
    var x: Float,
    var y: Float,
    var radius: Float,
    val maxRadius: Float,
    val color: Color,
    var life: Float,
    val maxLife: Float,
    val isBeam: Boolean = false,
    val angle: Float = 0f
)

class RemoteHunterRender(
    val userId: String,
    val name: String,
    val shark: SharkSpec,
    var x: Float,
    var y: Float,
    var targetX: Float,
    var targetY: Float,
    var heading: Float,
    var score: Long,
    val isFriend: Boolean = false
)

data class HudState(
    val hp: Float = 100f,
    val maxHp: Float = 100f,
    val boost: Float = 100f,
    val maxBoost: Float = 100f,
    val powerCharge: Float = 0f, // 0..100
    val goldRushCharge: Float = 0f, // 0..100
    val goldRushActive: Boolean = false,
    val score: Long = 0L,
    val coinsEarned: Long = 0L,
    val gemsEarned: Long = 0L,
    val kills: Int = 0,
    val combo: Int = 1,
    val depthMeters: Int = 0,
    val isGameOver: Boolean = false,
    val isPaused: Boolean = false,
    val activePowerBanner: String? = null,
    val damageFlash: Float = 0f,
    val onlineCount: Int = 1,
    val activeZoneName: String = ""
)
