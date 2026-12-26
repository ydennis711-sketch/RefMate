package com.seg2105.refmate

import java.math.BigDecimal

// Adding up a season. No Android code here, so it is easy to test.

data class SeasonTotals(
    val matches: Int,
    val earnedCents: Int,
    val owedCents: Int,
    val goals: Int,
    val yellows: Int,
    val reds: Int
)

// Only finished matches count
fun seasonTotals(matches: List<Match>, events: List<MatchEvent>): SeasonTotals {
    val finished = matches.filter { it.phase == Phase.FULL_TIME }
    val ids = finished.map { it.id }.toSet()
    val counted = events.filter { it.matchId in ids }
    return SeasonTotals(
        matches = finished.size,
        earnedCents = finished.sumOf { it.feeCents },
        owedCents = finished.filter { !it.paid }.sumOf { it.feeCents },
        goals = counted.count { it.type == EventType.GOAL },
        yellows = counted.count { it.type == EventType.YELLOW },
        reds = counted.count { it.type == EventType.RED }
    )
}

// Money is kept in cents, because decimals like 0.1 + 0.2 don't add up exactly
fun money(cents: Int): String = "$%d.%02d".format(cents / 100, cents % 100)

// Turns 35 or 35.50 into cents. Null means it isn't a valid amount.
fun parseMoney(text: String): Int? {
    val clean = text.trim().removePrefix("$").replace(',', '.')
    val amount = clean.toBigDecimalOrNull() ?: return null
    if (amount < BigDecimal.ZERO || amount > BigDecimal(9999) || amount.scale() > 2) return null
    return amount.movePointRight(2).toInt()
}
