package com.seg2105.refmate

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeasonTest {

    private fun match(id: Long, phase: Phase, feeCents: Int, paid: Boolean) = Match(
        id = id, home = "Lions", away = "Eagles", date = "2026-12-25", field = "",
        ageGroup = "U12", halfMinutes = 35, halfTimeMinutes = 5,
        phase = phase, feeCents = feeCents, paid = paid
    )

    private fun event(matchId: Long, type: EventType) = MatchEvent(
        matchId = matchId, type = type, team = Team.HOME, minute = "5", player = "9"
    )

    @Test
    fun onlyFinishedMatchesCount() {
        val matches = listOf(
            match(1, Phase.FULL_TIME, 3550, true),
            match(2, Phase.FULL_TIME, 4000, false),
            match(3, Phase.FIRST_HALF, 9900, false)
        )
        val events = listOf(
            event(1, EventType.GOAL), event(2, EventType.YELLOW),
            event(2, EventType.RED), event(3, EventType.GOAL)
        )
        assertEquals(SeasonTotals(2, 7550, 4000, 1, 1, 1), seasonTotals(matches, events))
    }

    @Test
    fun moneyIsShownRight() {
        assertEquals("$35.05", money(3505))
        assertEquals("$0.00", money(0))
    }

    @Test
    fun moneyIsReadRight() {
        assertEquals(3500, parseMoney("35"))
        assertEquals(3550, parseMoney("$35.5"))
        assertEquals(3505, parseMoney("35,05"))
        assertNull(parseMoney(""))
        assertNull(parseMoney("-5"))
        assertNull(parseMoney("1.234"))
    }

    @Test
    fun everyAgeGroupHasTimesAndPay() {
        assertTrue(londonAgeGroups.all { it.halfMinutes in 1..60 && it.halfTimeMinutes in 1..30 })
        assertTrue(londonAgeGroups.all { it.payCents > 0 })
    }

    @Test
    fun teamListAcceptsNumbersWithOrWithoutNames() {
        val list = parseTeamList(Team.HOME, "10 Alex\n\n#07 Sam Lee\n 4 \n12. Kim")
        assertNull(list.problem)
        assertEquals(listOf("4", "7", "10", "12"), list.players.map { it.number })
        assertEquals("4\n7 Sam Lee\n10 Alex\n12 Kim", teamListText(Team.HOME, list.players))
        assertEquals("#7 Sam Lee", playerLabel(Team.HOME, "7", list.players))
        assertEquals("#7", playerLabel(Team.AWAY, "7", list.players))
    }

    @Test
    fun teamListExplainsMistakes() {
        assertTrue(parseTeamList(Team.HOME, "Sam").problem!!.contains("Sam"))
        assertTrue(parseTeamList(Team.HOME, "7 Sam\n07 Kim").problem!!.contains("twice"))
        assertTrue(parseTeamList(Team.HOME, "123 Sam").problem != null)
    }
}
