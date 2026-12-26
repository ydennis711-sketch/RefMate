package com.seg2105.refmate

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

// Dates and order of matches. No Android code here, so it is easy to test.

const val REMINDER_HOURS = 2L

// Null when no kickoff time was chosen
fun kickoffTime(match: Match): LocalDateTime? {
    if (match.kickoff.isEmpty()) return null
    return LocalDateTime.of(LocalDate.parse(match.date), LocalTime.parse(match.kickoff))
}

// When to remind the ref, or null if there is nothing to remind about
fun reminderTime(match: Match, now: LocalDateTime): LocalDateTime? {
    if (match.phase != Phase.BEFORE) return null
    val remindAt = kickoffTime(match)?.minusHours(REMINDER_HOURS) ?: return null
    return if (remindAt.isAfter(now)) remindAt else null
}

fun whenText(match: Match): String {
    return if (match.kickoff.isEmpty()) match.date else "${match.date} at ${match.kickoff}"
}

// The live match first, then the next games, then finished ones with the newest on top
fun sortForList(matches: List<Match>): List<Match> {
    val live = matches.filter { it.isLive() }
    val upcoming = matches.filter { it.phase == Phase.BEFORE }
        .sortedWith(compareBy({ it.date }, { it.kickoff.ifEmpty { "99:99" } }))
    val finished = matches.filter { it.phase == Phase.FULL_TIME }
        .sortedWith(compareByDescending<Match> { it.date }.thenByDescending { it.id })
    return live + upcoming + finished
}
