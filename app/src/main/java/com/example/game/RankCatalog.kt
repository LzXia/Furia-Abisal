package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.CustomMapRecord

object RankCatalog {
    data class RankTier(
        val key: String,
        val title: String,
        val minKills: Long,
        val color: Color
    )

    val tiers: List<RankTier> = listOf(
        RankTier("NOVATO", "Novato", 0L, Color(0xFF90A4AE)),
        RankTier("CAZADOR", "Cazador", 25L, Color(0xFF29B6F6)),
        RankTier("DEPREDADOR", "Depredador", 100L, Color(0xFF00E676)),
        RankTier("ALFA", "Alfa del Arrecife", 300L, Color(0xFFFFD54F)),
        RankTier("TERROR", "Terror Abisal", 750L, Color(0xFFFF7043)),
        RankTier("LEYENDA", "Leyenda Oceánica", 1500L, Color(0xFFE040FB)),
        RankTier("DIOS", "Dios de los Mares", 3500L, Color(0xFFFFEA00))
    )

    fun currentRank(totalKills: Long): RankTier =
        tiers.lastOrNull { totalKills >= it.minKills } ?: tiers.first()

    fun nextRank(totalKills: Long): RankTier? =
        tiers.firstOrNull { totalKills < it.minKills }

    fun progressToNext(totalKills: Long): Float {
        val cur = currentRank(totalKills)
        val next = nextRank(totalKills) ?: return 1f
        val span = (next.minKills - cur.minKills).coerceAtLeast(1L).toFloat()
        return ((totalKills - cur.minKills).toFloat() / span).coerceIn(0f, 1f)
    }

    /** Formats dynamic player tags without Solwey; CREADOR/ADMIN embed the player's current name. */
    fun formatTag(tagKey: String, displayName: String, isCreator: Boolean = false): String {
        val cleanName = displayName.trim().ifBlank { "LzSunsh" }
        return when {
            tagKey == "CREADOR" || (isCreator && tagKey.isBlank()) -> "Creador:$cleanName"
            tagKey == "ADMIN" -> "Admin:@$cleanName"
            tagKey == "FAN" -> "FAN"
            tagKey == "PRO" -> "PRO"
            tagKey == "VIP" -> "VIP"
            tagKey == "ABISAL" -> "ABISAL"
            tagKey == "CLAN" -> "CLAN"
            tagKey == "CAZADOR" -> "CAZADOR"
            else -> if (isCreator) "Creador:$cleanName" else "FAN"
        }
    }

    /** True when the formatted tag pill already contains the player's display name. */
    fun tagIncludesName(tagKey: String, isCreator: Boolean = false): Boolean =
        tagKey == "CREADOR" || tagKey == "ADMIN" || (isCreator && tagKey.isBlank())

    fun tagColor(tagKey: String, isCreator: Boolean = false): Color = when {
        tagKey == "CREADOR" || (isCreator && tagKey.isBlank()) -> Color(0xFFFFD54F)
        tagKey == "ADMIN" -> Color(0xFFFF5252)
        tagKey == "VIP" -> Color(0xFFE040FB)
        tagKey == "PRO" -> Color(0xFF00E5FF)
        tagKey == "ABISAL" -> Color(0xFF18FFFF)
        tagKey == "CLAN" -> Color(0xFF69F0AE)
        tagKey == "CAZADOR" -> Color(0xFFFFAB40)
        else -> Color(0xFF80D8FF)
    }

    val PUBLIC_TAGS = listOf("FAN", "PRO", "CAZADOR", "VIP", "ABISAL", "CLAN")
    val MOD_TAGS = listOf("ADMIN") + PUBLIC_TAGS
    val CREATOR_TAGS = listOf("CREADOR", "ADMIN") + PUBLIC_TAGS

    fun allowedTags(isCreator: Boolean, isModerator: Boolean): List<String> = when {
        isCreator -> CREATOR_TAGS
        isModerator -> MOD_TAGS
        else -> PUBLIC_TAGS
    }
}

object CustomMapConverter {
    enum class ThemePreset(
        val key: String,
        val label: String,
        val previewColor: Color
    ) {
        TURQUOISE("coral_reef", "Turquesa", Color(0xFF00E5FF)),
        VOLCANIC("volcanic_bay", "Volcán", Color(0xFFFF7043)),
        ABYSS("abyss_trench", "Neón Abisal", Color(0xFF18FFFF)),
        ARCTIC("arctic_glacier", "Ártico", Color(0xFF80D8FF)),
        COSMIC("cosmic_atlantis", "Atlántida", Color(0xFFE040FB)),
        EMERALD("emerald_lagoon", "Esmeralda", Color(0xFF00E676))
    }

    fun toOceanMapSpec(record: CustomMapRecord): OceanMapSpec {
        val base = when (record.themePreset) {
            "emerald_lagoon" -> MapCatalog.allMaps.first().copy(
                skyTop = Color(0xFF00695C),
                skyMid = Color(0xFF26A69A),
                skyHorizon = Color(0xFFB2DFDB),
                waterTop = Color(0x9900BFA5),
                waterBottom = Color(0xE802201C),
                rayColor = Color(0x3069F0AE),
                waveFoam = Color(0xFFE0F2F1),
                floorTop = Color(0xFF0B3B31),
                floorBottom = Color(0xFF031712),
                weedColors = listOf(Color(0xFF00E676), Color(0xFF1DE9B6), Color(0xFF00BFA5)),
                accentColor = Color(0xFF00E676),
                particleColor = Color(0xAAB9F6CA),
                cityPrimary = Color(0xFF0A2E26),
                cityWindow = Color(0xFF69F0AE)
            )
            else -> MapCatalog.byId(record.themePreset)
        }
        return base.copy(
            id = "custom_${record.docId}",
            name = record.name.ifBlank { "Mi Mapa" },
            subtitle = "Mapa de ${record.creatorName}",
            coinCost = 0L,
            goldMultiplier = record.goldMultiplier.toFloat().coerceIn(1.0f, 3.5f),
            gemMultiplier = if (record.goldMultiplier >= 2.2) 2 else 1,
            dangerBoost = record.dangerBoost.toFloat().coerceIn(0.8f, 1.9f),
            cityZoneName = record.name.ifBlank { "Ciudad Propia" }
        )
    }
}

enum class OnlineGameMode(val key: String, val label: String, val description: String, val accent: Color) {
    CLASSIC("CLASICO", "Clásico", "Caza libre en océano infinito", Color(0xFF00E5FF)),
    GOLD_RUSH("FIEBRE_ORO", "Fiebre de Oro", "Oro x1.2 y fiebre dorada rápida", Color(0xFFFFD54F)),
    SURVIVAL("SUPERVIVENCIA", "Supervivencia", "Más peligro, puntos x2", Color(0xFFFF5252)),
    FRIENDS_ONLY("SOLO_AMIGOS", "Solo Amigos", "Sala privada para tu grupo", Color(0xFF00E676));

    companion object {
        fun fromKey(key: String): OnlineGameMode =
            entries.firstOrNull { it.key == key } ?: CLASSIC
    }
}
