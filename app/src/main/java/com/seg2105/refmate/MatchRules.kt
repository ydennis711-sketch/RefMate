package com.seg2105.refmate

// Rules with no Android code in them, so they are easy to test

val yellowReasons = listOf(
    "No reason yet", "Unsporting behaviour", "Dissent", "Persistent offences",
    "Delaying the restart", "Not respecting the distance", "Entering or leaving without permission"
)

val redReasons = listOf(
    "No reason yet", "Serious foul play", "Violent conduct", "Biting or spitting",
    "Denying a goal or clear chance", "Offensive language or actions", "Second yellow card"
)

// Soccer counts the minute being played: 0:30 is minute 1, and 1:00 after a 45 is 45+2
fun minuteLabel(phase: Phase, elapsedMs: Long, halfMinutes: Int): String {
    val minute = (elapsedMs / 60_000).toInt() + 1
    val endOfHalf = if (phase == Phase.SECOND_HALF) halfMinutes * 2 else halfMinutes
    return when {
        phase == Phase.HALF_TIME -> "HT"
        minute > halfMinutes -> "$endOfHalf+${minute - halfMinutes}"
        phase == Phase.SECOND_HALF -> "${halfMinutes + minute}"
        else -> "$minute"
    }
}

// The score is counted from the goals, so the two can never disagree
fun goalsFor(team: Team, events: List<MatchEvent>): Int {
    return events.count { it.type == EventType.GOAL && it.team == team }
}

fun scoreLine(match: Match, events: List<MatchEvent>): String {
    return "${match.home} ${goalsFor(Team.HOME, events)} - ${goalsFor(Team.AWAY, events)} ${match.away}"
}

fun isSecondYellow(event: MatchEvent, earlier: List<MatchEvent>): Boolean {
    return event.type == EventType.YELLOW && earlier.any {
        it.type == EventType.YELLOW && it.team == event.team && it.player == event.player
    }
}

// Who and why: #9 Sam Lee (Dissent)
fun eventDetails(event: MatchEvent, players: List<Player>): String {
    val player = if (event.player.isEmpty()) "" else playerLabel(event.team, event.player, players)
    return when {
        event.type == EventType.SUB ->
            "$player off, ${playerLabel(event.team, event.playerOn, players)} on"
        event.reason.isEmpty() -> player
        else -> "$player (${event.reason})"
    }
}

fun eventLine(match: Match, event: MatchEvent, players: List<Player>): String {
    val time = if (event.minute == "HT") "HT" else "${event.minute}'"
    val start = "$time  ${event.type.icon} ${event.type.title}  ${match.teamName(event.team)}"
    return "$start  ${eventDetails(event, players)}".trim()
}

fun reportText(match: Match, events: List<MatchEvent>, players: List<Player>): String {
    val lines = mutableListOf<String>()
    lines.add(scoreLine(match, events))
    lines.add("")
    lines.add("Date: ${match.date}")
    if (match.field.isNotEmpty()) lines.add("Field: ${match.field}")
    lines.add("Age group: ${match.ageGroup}, 2 x ${match.halfMinutes} minutes")
    lines.add("")
    if (events.isEmpty()) lines.add("No goals, cards or subs.")
    events.forEach { lines.add(eventLine(match, it, players)) }
    return lines.joinToString("\n")
}
