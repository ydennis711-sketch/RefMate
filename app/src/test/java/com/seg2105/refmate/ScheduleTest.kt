package com.seg2105.refmate

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScheduleTest {

    private fun match(id: Long, date: String, kickoff: String = "", phase: Phase = Phase.BEFORE) =
        Match(
            id = id, home = "Lions", away = "Eagles", date = date, field = "", ageGroup = "U12",
            halfMinutes = 35, halfTimeMinutes = 5, phase = phase, kickoff = kickoff
        )

    @Test
    fun remindsTwoHoursBefore() {
        val now = LocalDateTime.of(2027, 5, 1, 9, 0)
        val game = match(1, "2027-05-01", "18:30")
        assertEquals(LocalDateTime.of(2027, 5, 1, 16, 30), reminderTime(game, now))
        // An early game gets its reminder the day before
        assertEquals(
            LocalDateTime.of(2027, 5, 1, 23, 0),
            reminderTime(match(2, "2027-05-02", "01:00"), now)
        )
    }

    @Test
    fun noReminderWhenThereIsNothingToSay() {
        val now = LocalDateTime.of(2027, 5, 1, 17, 0)
        assertNull(reminderTime(match(1, "2027-05-01", "18:30"), now))
        assertNull(reminderTime(match(2, "2027-05-09"), now))
        assertNull(reminderTime(match(3, "2027-05-09", "18:30", Phase.FULL_TIME), now))
    }

    @Test
    fun listShowsLiveThenNextThenNewest() {
        val sorted = sortForList(
            listOf(
                match(1, "2027-04-01", phase = Phase.FULL_TIME),
                match(2, "2027-05-09", "18:00"),
                match(3, "2027-05-02", "10:00"),
                match(4, "2027-05-02", "09:00"),
                match(5, "2027-04-20", phase = Phase.FULL_TIME),
                match(6, "2027-05-01", phase = Phase.SECOND_HALF),
                match(7, "2027-05-02")
            )
        )
        assertEquals(listOf(6L, 4L, 3L, 7L, 2L, 5L, 1L), sorted.map { it.id })
    }
}
