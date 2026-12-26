package com.seg2105.refmate

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchRulesTest {

    private val match = Match(
        id = 1, home = "Lions", away = "Eagles", date = "2026-12-25",
        field = "Field 3", ageGroup = "U15 and older", halfMinutes = 45, halfTimeMinutes = 5
    )

    private fun event(type: EventType, team: Team, player: String = "9") =
        MatchEvent(matchId = 1, type = type, team = team, minute = "10", player = player)

    @Test
    fun minuteStartsAtOne() {
        assertEquals("1", minuteLabel(Phase.FIRST_HALF, 0, 45))
        assertEquals("23", minuteLabel(Phase.FIRST_HALF, 22 * 60_000L + 5_000, 45))
        assertEquals("45", minuteLabel(Phase.FIRST_HALF, 45 * 60_000L - 1, 45))
    }

    @Test
    fun addedTimeUsesAPlus() {
        assertEquals("45+1", minuteLabel(Phase.FIRST_HALF, 45 * 60_000L, 45))
        assertEquals("90+3", minuteLabel(Phase.SECOND_HALF, 47 * 60_000L, 45))
    }

    @Test
    fun secondHalfCarriesOn() {
        assertEquals("46", minuteLabel(Phase.SECOND_HALF, 0, 45))
        assertEquals("HT", minuteLabel(Phase.HALF_TIME, 60_000, 45))
    }

    @Test
    fun scoreOnlyCountsGoals() {
        val events = listOf(
            event(EventType.GOAL, Team.HOME), event(EventType.GOAL, Team.HOME),
            event(EventType.GOAL, Team.AWAY), event(EventType.YELLOW, Team.AWAY)
        )
        assertEquals("Lions 2 - 1 Eagles", scoreLine(match, events))
    }

    @Test
    fun secondYellowNeedsSamePlayerAndTeam() {
        val first = listOf(event(EventType.YELLOW, Team.HOME, "7"))
        assertTrue(isSecondYellow(event(EventType.YELLOW, Team.HOME, "7"), first))
        assertFalse(isSecondYellow(event(EventType.YELLOW, Team.AWAY, "7"), first))
        assertFalse(isSecondYellow(event(EventType.YELLOW, Team.HOME, "8"), first))
        assertFalse(isSecondYellow(event(EventType.RED, Team.HOME, "7"), first))
    }

    @Test
    fun reportListsEverything() {
        val sub = MatchEvent(
            matchId = 1, type = EventType.SUB, team = Team.AWAY, minute = "HT",
            player = "4", playerOn = "12"
        )
        val card = event(EventType.RED, Team.HOME, "7").copy(reason = "Violent conduct")
        val report = reportText(match, listOf(card, sub), listOf(Player(Team.AWAY, "4", "Kim Roy")))
        assertTrue(report.startsWith("Lions 0 - 0 Eagles"))
        assertTrue(report.contains("Field: Field 3"))
        assertTrue(report.contains("10'  🟥 Red card  Lions  #7 (Violent conduct)"))
        assertTrue(report.contains("HT  🔁 Sub  Eagles  #4 Kim Roy off, #12 on"))
    }
}
