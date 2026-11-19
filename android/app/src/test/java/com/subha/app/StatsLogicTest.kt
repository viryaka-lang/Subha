package com.subha.app

import com.subha.app.domain.Stats
import com.subha.app.domain.StatsLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StatsLogicTest {
    private fun tap(s: Stats, day: String, times: Int = 1): Stats =
        (1..times).fold(s) { acc, _ -> StatsLogic.record(acc, 1, day) }

    @Test
    fun firstCountStartsStreak() {
        val s = tap(Stats(), "2026-11-19")
        assertEquals(1, s.streak)
        assertEquals(1, s.best)
        assertEquals(1, s.total)
        assertEquals(1, s.history["2026-11-19"])
        assertEquals("2026-11-19", s.lastCountDate)
    }

    @Test
    fun consecutiveDaysExtendStreakAndGapResetsIt() {
        var s = tap(Stats(), "2026-11-17")
        s = tap(s, "2026-11-18", 3)
        assertEquals(2, s.streak)
        s = tap(s, "2026-11-19")
        assertEquals(3, s.streak)
        s = tap(s, "2026-11-22")
        assertEquals(1, s.streak)
        assertEquals(3, s.best)
        assertEquals(6, s.total)
    }

    @Test
    fun streakCrossesMonthAndYearBoundaries() {
        var s = tap(Stats(), "2026-12-31")
        s = tap(s, "2027-01-01")
        assertEquals(2, s.streak)
    }

    @Test
    fun undoingAllOfTodaysCountsRestoresPreviousStreak() {
        var s = tap(Stats(), "2026-11-18")
        s = tap(s, "2026-11-19", 2)
        assertEquals(2, s.streak)
        s = StatsLogic.record(s, -1, "2026-11-19")
        assertEquals(2, s.streak) // one count left today
        s = StatsLogic.record(s, -1, "2026-11-19")
        assertEquals(1, s.streak)
        assertEquals(1, s.best)
        assertEquals("2026-11-18", s.lastCountDate)
        assertNull(s.history["2026-11-19"])
        assertEquals(1, s.total)
        // Counting again the same day re-extends from yesterday.
        s = tap(s, "2026-11-19")
        assertEquals(2, s.streak)
    }

    @Test
    fun undoingTheVeryFirstCountClearsTheStreak() {
        var s = tap(Stats(), "2026-11-19")
        s = StatsLogic.record(s, -1, "2026-11-19")
        assertEquals(0, s.streak)
        assertEquals(0, s.best)
        assertNull(s.lastCountDate)
        assertEquals(0, StatsLogic.displayStreak(s, "2026-11-19"))
    }

    @Test
    fun totalsNeverGoNegative() {
        val s = StatsLogic.record(Stats(), -1, "2026-11-19")
        assertEquals(0, s.total)
        assertNull(s.history["2026-11-19"])
    }

    @Test
    fun displayStreakIsAliveOnlyTodayOrYesterday() {
        val s = Stats(streak = 5, lastCountDate = "2026-11-18")
        assertEquals(5, StatsLogic.displayStreak(s, "2026-11-18"))
        assertEquals(5, StatsLogic.displayStreak(s, "2026-11-19"))
        assertEquals(0, StatsLogic.displayStreak(s, "2026-11-20"))
    }

    @Test
    fun lastCountInTheFutureIsNotShownAndRestartsTheStreak() {
        // Clock moved back: the stored last date is after "today".
        val s = Stats(streak = 7, best = 7, lastCountDate = "2026-11-25")
        assertEquals(0, StatsLogic.displayStreak(s, "2026-11-19"))
        val after = tap(s, "2026-11-19")
        assertEquals(1, after.streak)
        assertEquals(7, after.best)
        assertEquals("2026-11-19", after.lastCountDate)
    }

    @Test
    fun lastDaysListsOldestFirstWithZeros() {
        val s = Stats(history = mapOf("2026-11-19" to 4, "2026-11-17" to 2))
        val days = StatsLogic.lastDays(s, "2026-11-19", 3)
        assertEquals(listOf("2026-11-17" to 2, "2026-11-18" to 0, "2026-11-19" to 4), days)
    }
}
