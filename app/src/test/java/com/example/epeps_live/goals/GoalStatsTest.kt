package com.example.epeps_live.goals

import com.example.epeps_live.goals.domain.GoalStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class GoalStatsTest {
    // 2026-10-26 is a Monday.
    private val monday = LocalDate.of(2026, 10, 26)

    @Test
    fun weekStart_isMonday() {
        assertEquals(monday, GoalStats.weekStart(monday.plusDays(6)))
        assertEquals(monday, GoalStats.weekStart(monday))
    }

    @Test
    fun progress_countsThisWeekOnly() {
        val dates = listOf(monday, monday.plusDays(2), monday.minusDays(1))
        val p = GoalStats.progress(3, dates, monday.minusWeeks(5), monday.plusDays(3))
        assertEquals(2, p.done)
        assertFalse(p.met)
        assertEquals(0, p.weeksInARow)
    }

    @Test
    fun streak_countsMetWeeksInARowAndStopsAtAMiss() {
        fun week(offset: Long, n: Int) = (0 until n).map { monday.minusWeeks(offset).plusDays(it.toLong()) }
        val dates = week(1, 3) + week(2, 3) + week(3, 2) + week(4, 3)
        val p = GoalStats.progress(3, dates, monday.minusWeeks(10), monday.plusDays(1))
        assertEquals(2, p.weeksInARow) // weeks -1 and -2; week -3 missed
    }

    @Test
    fun streak_includesCurrentWeekOnceMet() {
        val dates = (0..2).map { monday.plusDays(it.toLong()) } + (0..2).map { monday.minusWeeks(1).plusDays(it.toLong()) }
        val p = GoalStats.progress(3, dates, monday.minusWeeks(3), monday.plusDays(2))
        assertEquals(2, p.weeksInARow)
        assertTrue(p.met)
        assertTrue(p.doneToday)
    }

    @Test
    fun streak_doesNotLookBeforeCreation() {
        val dates = (0..2).map { monday.minusWeeks(1).plusDays(it.toLong()) }
        val p = GoalStats.progress(3, dates, monday.minusWeeks(1), monday.plusDays(1))
        assertEquals(1, p.weeksInARow)
    }

    @Test
    fun bestStreak_isTheLongestRunOfMetWeeks() {
        fun week(offset: Long, n: Int) = (0 until n).map { monday.minusWeeks(offset).plusDays(it.toLong()) }
        // weeks -6..-4 met (3), -3 missed, -2 and -1 met (2); current week not yet met
        val dates = week(6, 3) + week(5, 3) + week(4, 3) + week(2, 3) + week(1, 3)
        assertEquals(3, GoalStats.bestStreak(3, dates, monday.minusWeeks(8), monday.plusDays(1)))
        // once the current week is met the recent run grows to 3, tying the old one
        assertEquals(3, GoalStats.bestStreak(3, dates + week(0, 3), monday.minusWeeks(8), monday.plusDays(2)))
        assertEquals(0, GoalStats.bestStreak(3, emptyList(), monday.minusWeeks(2), monday))
    }

    @Test
    fun atRisk_dependsOnSlackLeft() {
        val friday = monday.plusDays(4) // 3 days left
        assertTrue(GoalStats.atRisk(3, 0, friday))
        assertTrue(GoalStats.atRisk(3, 1, friday))
        assertFalse(GoalStats.atRisk(3, 2, friday))
        assertFalse(GoalStats.atRisk(3, 3, friday))
        assertFalse(GoalStats.atRisk(3, 0, monday))
        assertTrue(GoalStats.atRisk(1, 0, monday.plusDays(6)))
    }

    @Test
    fun nextNudge_isStrictlyInTheFutureOnTheRightWeekday() {
        val friday1700 = 17 * 60
        val thursday = LocalDateTime.of(2026, 10, 29, 12, 0)
        assertEquals(LocalDateTime.of(2026, 10, 30, 17, 0), GoalStats.nextNudge(thursday, 5, friday1700))
        val fridayLate = LocalDateTime.of(2026, 10, 30, 18, 0)
        assertEquals(LocalDateTime.of(2026, 11, 6, 17, 0), GoalStats.nextNudge(fridayLate, 5, friday1700))
        val exactly = LocalDateTime.of(2026, 10, 30, 17, 0)
        assertEquals(LocalDateTime.of(2026, 11, 6, 17, 0), GoalStats.nextNudge(exactly, 5, friday1700))
    }
}

