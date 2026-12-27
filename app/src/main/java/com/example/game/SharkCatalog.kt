package com.example.game

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.R

enum class SharkRarity(val key: String, val label: String, val color: Color) {
    COMUN("COMUN", "COMÚN", Color(0xFF4FC3F7)),
    RARO("RARO", "RARO", Color(0xFF00E676)),
    EPICO("EPICO", "ÉPICO", Color(0xFFE040FB)),
    LEGENDARIO("LEGENDARIO", "LEGENDARIO", Color(0xFFFF9100)),
    MITICO("MITICO", "MÍTICO", Color(0xFFFFD54F));

    companion object {
        fun fromKey(raw: String): SharkRarity =
            entries.firstOrNull { it.key == raw } ?: COMUN
    }
}

enum class SharkPowerType(val title: String, val description: String, val color: Color) {
    SONIC_WAVE(
        "Onda Sónica",
        "Aturde y atrae peces cercanos para un festín rápido.",
        Color(0xFF00E5FF)
    ),
    LIGHTNING_STORM(
        "Tormenta Eléctrica",
        "Relámpagos en cadena que electrocutan presas alrededor.",
        Color(0xFF80D8FF)
    ),
    GOLD_FRENZY(
        "Frenesí Dorado",
        "Convierte presas cercanas en oro puro y restaura vida.",
        Color(0xFFFFD54F)
    ),
    ALPHA_LUNGE(
        "Embestida Alfa",
        "Carga invulnerable brutal que destroza barcos y tiburones.",
        Color(0xFFFF5252)
    ),
    VENOM_CLOUD(
        "Nube Tóxica",
        "Libera ácido que disuelve submarinos y enemigos pesados.",
        Color(0xFF76FF03)
    ),
    SPECTRAL_PORTAL(
        "Portal Espectral",
        "Atraviesa minas sin daño e imanta monedas y gemas.",
        Color(0xFF18FFFF)
    ),
    MAGMA_ERUPTION(
        "Erupción Magma",
        "Onda volcánica gigante que arrasa todo a tu alrededor.",
        Color(0xFFFF6D00)
    ),
    PLASMA_BEAM(
        "Rayo Plasma",
        "Haz cibernético frontal que desintegra presas y botes.",
        Color(0xFFFF4081)
    ),
    FROST_BLIZZARD(
        "Ventisca Abisal",
        "Congela amenazas cercanas y regenera gran cantidad de vida.",
        Color(0xFF40C4FF)
    ),
    COSMIC_NOVA(
        "Nova Cósmica",
        "Vórtice gravitacional que devora todo con bonus x3 gemas.",
        Color(0xFFE040FB)
    )
}

enum class SharkSilhouette {
    CLASSIC,
    HAMMERHEAD,
    TIGER,
    GREAT_WHITE,
    SAWSHARK,
    GHOST,
    MEGALODON,
    CYBER_KRAKEN,
    FROST_HYDRA,
    COSMIC_DRAGON
}

data class SharkSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val rarity: SharkRarity,
    val silhouette: SharkSilhouette,
    val tier: Int, // 1..6 determines what hazards/enemies you can chomp safely
    val baseHp: Float,
    val baseDamage: Float,
    val baseSpeed: Float,
    val baseBoost: Float,
    val goldMultiplier: Float,
    val bodyScale: Float,
    val coinCost: Long,
    val gemCost: Long,
    val power: SharkPowerType,
    val primaryColor: Color,
    val secondaryColor: Color,
    val bellyColor: Color,
    val accentColor: Color,
    val glowColor: Color,
    @DrawableRes val spriteRes: Int,
    @DrawableRes val cardBannerRes: Int? = null
) {
    fun effectiveHp(biteLvl: Int, boostLvl: Int): Float =
        baseHp * (1f + (biteLvl - 1) * 0.08f + (boostLvl - 1) * 0.04f)

    fun effectiveDamage(biteLvl: Int): Float =
        baseDamage * (1f + (biteLvl - 1) * 0.14f)

    fun effectiveSpeed(speedLvl: Int): Float =
        baseSpeed * (1f + (speedLvl - 1) * 0.08f)

    fun effectiveBoost(boostLvl: Int): Float =
        baseBoost * (1f + (boostLvl - 1) * 0.12f)

    fun upgradeCost(currentLevel: Int): Long =
        ((150L + tier * 180L) * currentLevel * currentLevel) / 2L
}

object SharkCatalog {
    val allSharks: List<SharkSpec> = listOf(
        SharkSpec(
            id = "reef_hunter",
            name = "Cazador de Arrecife",
            subtitle = "Ágil depredador tropical",
            rarity = SharkRarity.COMUN,
            silhouette = SharkSilhouette.CLASSIC,
            tier = 1,
            baseHp = 110f,
            baseDamage = 28f,
            baseSpeed = 390f,
            baseBoost = 100f,
            goldMultiplier = 1.0f,
            bodyScale = 0.88f,
            coinCost = 0L,
            gemCost = 0L,
            power = SharkPowerType.SONIC_WAVE,
            primaryColor = Color(0xFF2F6F8F),
            secondaryColor = Color(0xFF1A435C),
            bellyColor = Color(0xFFD9F3FF),
            accentColor = Color(0xFF00E5FF),
            glowColor = Color(0x5500E5FF),
            spriteRes = R.drawable.shark_reef_hunter
        ),
        SharkSpec(
            id = "volt_hammer",
            name = "Martillo Voltio",
            subtitle = "Rastreador bioeléctrico",
            rarity = SharkRarity.RARO,
            silhouette = SharkSilhouette.HAMMERHEAD,
            tier = 2,
            baseHp = 165f,
            baseDamage = 44f,
            baseSpeed = 425f,
            baseBoost = 120f,
            goldMultiplier = 1.25f,
            bodyScale = 0.98f,
            coinCost = 1200L,
            gemCost = 0L,
            power = SharkPowerType.LIGHTNING_STORM,
            primaryColor = Color(0xFF1E4C7A),
            secondaryColor = Color(0xFF0F2B4D),
            bellyColor = Color(0xFFCDEEFF),
            accentColor = Color(0xFF40F2FF),
            glowColor = Color(0x7700E5FF),
            spriteRes = R.drawable.shark_volt_hammer
        ),
        SharkSpec(
            id = "crimson_tiger",
            name = "Tigre Carmesí",
            subtitle = "Fiera rayada de sangre caliente",
            rarity = SharkRarity.RARO,
            silhouette = SharkSilhouette.TIGER,
            tier = 2,
            baseHp = 215f,
            baseDamage = 60f,
            baseSpeed = 445f,
            baseBoost = 135f,
            goldMultiplier = 1.4f,
            bodyScale = 1.06f,
            coinCost = 3200L,
            gemCost = 0L,
            power = SharkPowerType.GOLD_FRENZY,
            primaryColor = Color(0xFF7D2E2E),
            secondaryColor = Color(0xFF3E1216),
            bellyColor = Color(0xFFFFE5D4),
            accentColor = Color(0xFFFFB300),
            glowColor = Color(0x66FF9100),
            spriteRes = R.drawable.shark_crimson_tiger
        ),
        SharkSpec(
            id = "alpha_white",
            name = "Gran Blanco Alfa",
            subtitle = "Monarca implacable del océano",
            rarity = SharkRarity.EPICO,
            silhouette = SharkSilhouette.GREAT_WHITE,
            tier = 3,
            baseHp = 310f,
            baseDamage = 88f,
            baseSpeed = 465f,
            baseBoost = 155f,
            goldMultiplier = 1.7f,
            bodyScale = 1.22f,
            coinCost = 7500L,
            gemCost = 15L,
            power = SharkPowerType.ALPHA_LUNGE,
            primaryColor = Color(0xFF4E606E),
            secondaryColor = Color(0xFF212D38),
            bellyColor = Color(0xFFF3F8FC),
            accentColor = Color(0xFF00E5FF),
            glowColor = Color(0x66FFFFFF),
            spriteRes = R.drawable.shark_alpha_white
        ),
        SharkSpec(
            id = "toxic_saw",
            name = "Sierra Tóxico",
            subtitle = "Espada viviente con veneno abisal",
            rarity = SharkRarity.EPICO,
            silhouette = SharkSilhouette.SAWSHARK,
            tier = 4,
            baseHp = 380f,
            baseDamage = 112f,
            baseSpeed = 480f,
            baseBoost = 170f,
            goldMultiplier = 1.95f,
            bodyScale = 1.25f,
            coinCost = 14000L,
            gemCost = 25L,
            power = SharkPowerType.VENOM_CLOUD,
            primaryColor = Color(0xFF214A34),
            secondaryColor = Color(0xFF0F261A),
            bellyColor = Color(0xFFD9FFD6),
            accentColor = Color(0xFF76FF03),
            glowColor = Color(0x7776FF03),
            spriteRes = R.drawable.shark_toxic_saw
        ),
        SharkSpec(
            id = "abyss_ghost",
            name = "Fantasma Abisal",
            subtitle = "Espectro translúcido de la fosa",
            rarity = SharkRarity.EPICO,
            silhouette = SharkSilhouette.GHOST,
            tier = 4,
            baseHp = 440f,
            baseDamage = 128f,
            baseSpeed = 525f,
            baseBoost = 195f,
            goldMultiplier = 2.2f,
            bodyScale = 1.28f,
            coinCost = 24000L,
            gemCost = 40L,
            power = SharkPowerType.SPECTRAL_PORTAL,
            primaryColor = Color(0xFF1F4E68),
            secondaryColor = Color(0xFF0A1D33),
            bellyColor = Color(0xFFB3F8FF),
            accentColor = Color(0xFF18FFFF),
            glowColor = Color(0x8818FFFF),
            spriteRes = R.drawable.shark_abyss_ghost
        ),
        SharkSpec(
            id = "magma_megalodon",
            name = "Megalodón Magma",
            subtitle = "Titán volcánico prehistórico",
            rarity = SharkRarity.LEGENDARIO,
            silhouette = SharkSilhouette.MEGALODON,
            tier = 5,
            baseHp = 640f,
            baseDamage = 185f,
            baseSpeed = 505f,
            baseBoost = 220f,
            goldMultiplier = 2.7f,
            bodyScale = 1.48f,
            coinCost = 45000L,
            gemCost = 70L,
            power = SharkPowerType.MAGMA_ERUPTION,
            primaryColor = Color(0xFF2E2726),
            secondaryColor = Color(0xFF141010),
            bellyColor = Color(0xFFFF7043),
            accentColor = Color(0xFFFFAB00),
            glowColor = Color(0x99FF5722),
            spriteRes = R.drawable.shark_magma_megalodon,
            cardBannerRes = R.drawable.img_shark_megalodon
        ),
        SharkSpec(
            id = "cyber_kraken",
            name = "Ciber-Kraken Rex",
            subtitle = "Criatura biomecánica con tentáculos",
            rarity = SharkRarity.LEGENDARIO,
            silhouette = SharkSilhouette.CYBER_KRAKEN,
            tier = 5,
            baseHp = 790f,
            baseDamage = 235f,
            baseSpeed = 535f,
            baseBoost = 250f,
            goldMultiplier = 3.1f,
            bodyScale = 1.54f,
            coinCost = 78000L,
            gemCost = 110L,
            power = SharkPowerType.PLASMA_BEAM,
            primaryColor = Color(0xFF25324B),
            secondaryColor = Color(0xFF0E1629),
            bellyColor = Color(0xFF8C9EFF),
            accentColor = Color(0xFFFF4081),
            glowColor = Color(0x99FF4081),
            spriteRes = R.drawable.shark_cyber_kraken
        ),
        SharkSpec(
            id = "frost_hydra",
            name = "Hidra de Hielo",
            subtitle = "Bestia glacial de escamas de cristal",
            rarity = SharkRarity.MITICO,
            silhouette = SharkSilhouette.FROST_HYDRA,
            tier = 6,
            baseHp = 980f,
            baseDamage = 290f,
            baseSpeed = 560f,
            baseBoost = 280f,
            goldMultiplier = 3.6f,
            bodyScale = 1.6f,
            coinCost = 120000L,
            gemCost = 160L,
            power = SharkPowerType.FROST_BLIZZARD,
            primaryColor = Color(0xFF1D6296),
            secondaryColor = Color(0xFF0B2E52),
            bellyColor = Color(0xFFE1F5FE),
            accentColor = Color(0xFF80D8FF),
            glowColor = Color(0xAA40C4FF),
            spriteRes = R.drawable.shark_frost_hydra
        ),
        SharkSpec(
            id = "cosmic_dragon",
            name = "Leviatán Cósmico",
            subtitle = "Deidad suprema de la galaxia abisal",
            rarity = SharkRarity.MITICO,
            silhouette = SharkSilhouette.COSMIC_DRAGON,
            tier = 6,
            baseHp = 1350f,
            baseDamage = 390f,
            baseSpeed = 595f,
            baseBoost = 320f,
            goldMultiplier = 4.5f,
            bodyScale = 1.72f,
            coinCost = 200000L,
            gemCost = 250L,
            power = SharkPowerType.COSMIC_NOVA,
            primaryColor = Color(0xFF2B1B5E),
            secondaryColor = Color(0xFF10072B),
            bellyColor = Color(0xFF84FFFF),
            accentColor = Color(0xFFE040FB),
            glowColor = Color(0xBBE040FB),
            spriteRes = R.drawable.shark_cosmic_dragon,
            cardBannerRes = R.drawable.img_creature_leviathan
        )
    )

    fun byId(id: String): SharkSpec =
        allSharks.firstOrNull { it.id == id } ?: allSharks.first()
}
