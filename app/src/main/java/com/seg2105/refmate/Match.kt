package com.seg2105.refmate

enum class Phase { BEFORE, FIRST_HALF, HALF_TIME, SECOND_HALF, FULL_TIME }

enum class Team { HOME, AWAY }

enum class EventType(val icon: String, val title: String) {
    GOAL("⚽", "Goal"),
    YELLOW("🟨", "Yellow card"),
    RED("🟥", "Red card"),
    SUB("🔁", "Sub")
}

data class Match(
    val id: Long = 0,
    val home: String,
    val away: String,
    val date: String,
    val field: String,
    val ageGroup: String,
    val halfMinutes: Int,
    val halfTimeMinutes: Int,
    var phase: Phase = Phase.BEFORE,
    var phaseStartedAt: Long = 0L,     // real date and time, so it survives a restart
    var stoppageStartedAt: Long = 0L,  // 0 means no stoppage right now
    var lostMs: Long = 0L,
    var alerted: Boolean = false,
    var feeCents: Int = 0,
    var paid: Boolean = false,
    val kickoff: String = "",          // like 18:30, or empty when not set
    var warned: Boolean = false        // true once the 2 minute warning was given
) {
    fun teamName(team: Team) = if (team == Team.HOME) home else away

    fun isLive() = phase != Phase.BEFORE && phase != Phase.FULL_TIME
}

data class MatchEvent(
    val id: Long = 0,
    val matchId: Long,
    val type: EventType,
    val team: Team,
    val minute: String,        // like 23, 45+2 or HT
    val player: String,        // for a sub, the player going off
    val playerOn: String = "",
    val reason: String = ""
)
