package com.example.data

import kotlin.random.Random

const val CREATOR_EMAIL = "solweywolfmusic@gmail.com"

data class ParsedPromoCode(
    val displayCode: String,
    val codeKey: String,
    val rewardType: String, // "COINS" or "GEMS"
    val amount: Long
)

data class ParsedDarIdCommand(
    val targetIdentifier: String,
    val coins: Long,
    val gems: Long
)

object CodeParser {
    private val promoRegex = Regex("^([A-Za-z0-9\\-_]{3,36})=([1-9][0-9]{0,7})(coins|coin|gemas|gema|gems|gem)$", RegexOption.IGNORE_CASE)

    fun toCodeKey(displayCode: String): String {
        return displayCode.trim()
            .uppercase()
            .replace("=", "__EQ__")
            .replace(Regex("[^A-Z0-9_\\-]"), "")
            .take(120)
    }

    fun parsePromoCode(rawInput: String): ParsedPromoCode? {
        val trimmed = rawInput.trim().replace(" ", "")
        val match = promoRegex.matchEntire(trimmed) ?: return null
        val prefix = match.groupValues[1]
        val amountStr = match.groupValues[2]
        val unitRaw = match.groupValues[3].lowercase()
        val amount = amountStr.toLongOrNull() ?: return null
        if (amount !in 1L..50_000_000L) return null
        val rewardType = if (unitRaw.startsWith("gem")) "GEMS" else "COINS"
        val normalizedUnit = if (rewardType == "GEMS") "gemas" else "coins"
        val displayCode = "$prefix=$amount$normalizedUnit"
        return ParsedPromoCode(
            displayCode = displayCode,
            codeKey = toCodeKey(displayCode),
            rewardType = rewardType,
            amount = amount
        )
    }

    fun generateRandomCode(rewardType: String, amount: Long): String {
        val safeAmount = amount.coerceIn(1L, 50_000_000L)
        val unit = if (rewardType == "GEMS") "gemas" else "coins"
        val letters = "abcdefghijklmnopqrstuvwxyz"
        val upper = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        val part1 = "${upper[Random.nextInt(upper.length)]}${letters[Random.nextInt(letters.length)]}${Random.nextInt(10, 99)}"
        val part2 = "${Random.nextInt(100, 999)}"
        val part3 = (1..3).map { letters[Random.nextInt(letters.length)] }.joinToString("")
        return "$part1-$part2-$part3=$safeAmount$unit"
    }

    // Parses e.g. "DAR_ID:yoserNOOB cantidad: 2000coins, 200gemas"
    fun parseDarIdCommand(rawInput: String): ParsedDarIdCommand? {
        val text = rawInput.trim()
        val targetMatch = Regex("DAR_ID\\s*:\\s*([^\\s,]+)", RegexOption.IGNORE_CASE).find(text)
            ?: return null
        val target = targetMatch.groupValues[1].trim()
        if (target.isEmpty()) return null

        val coinsMatch = Regex("(\\d+)\\s*(coins|coin|monedas|moneda)", RegexOption.IGNORE_CASE).find(text)
        val gemsMatch = Regex("(\\d+)\\s*(gemas|gema|gems|gem)", RegexOption.IGNORE_CASE).find(text)
        val coins = (coinsMatch?.groupValues?.get(1)?.toLongOrNull() ?: 0L).coerceIn(0L, 50_000_000L)
        val gems = (gemsMatch?.groupValues?.get(1)?.toLongOrNull() ?: 0L).coerceIn(0L, 50_000_000L)
        if (coins == 0L && gems == 0L) return null

        return ParsedDarIdCommand(targetIdentifier = target, coins = coins, gems = gems)
    }
}
