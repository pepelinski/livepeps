package com.example.epeps_live.habits.domain

import com.example.epeps_live.habits.data.HabitMode.AVOID
import com.example.epeps_live.habits.data.HabitMode.DO
import com.example.epeps_live.habits.data.Outcome
import com.example.epeps_live.habits.data.Outcome.FAILURE
import com.example.epeps_live.habits.data.Outcome.SUCCESS
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StreakCalculatorTest {

    private fun d(day: Int): LocalDate = LocalDate.of(2026, 10, day)

    private fun doStats(start: Int, today: Int, vararg answers: Pair<Int, Outcome>) =
        StreakCalculator.calculate(DO, d(start), answers.associate { d(it.first) to it.second }, d(today))

    private fun avoidStats(start: Int, today: Int, vararg answers: Pair<Int, Outcome>) =
        StreakCalculator.calculate(AVOID, d(start), answers.associate { d(it.first) to it.second }, d(today))

    // ---- DO habits ----

    @Test
    fun do_noAnswers_isZero() {
        val s = doStats(1, 10)
        assertEquals(0, s.currentStreak)
        assertEquals(0, s.bestStreak)
        assertEquals(9, s.unansweredDays)
    }

    @Test
    fun do_consecutiveSuccesses_buildStreak() {
        val s = doStats(1, 4, 1 to SUCCESS, 2 to SUCCESS, 3 to SUCCESS, 4 to SUCCESS)
        assertEquals(4, s.currentStreak)
        assertEquals(4, s.bestStreak)
        assertEquals(4, s.totalSuccess)
    }

    @Test
    fun do_unansweredDayDoesNotBreakStreak() {
        val s = doStats(1, 5, 1 to SUCCESS, 2 to SUCCESS, 4 to SUCCESS, 5 to SUCCESS)
        assertEquals(4, s.currentStreak)
        assertEquals(1, s.unansweredDays)
    }

    @Test
    fun do_failureResetsCurrentButKeepsBest() {
        val s = doStats(1, 7, 1 to SUCCESS, 2 to SUCCESS, 3 to SUCCESS, 4 to FAILURE, 5 to SUCCESS)
        assertEquals(1, s.currentStreak)
        assertEquals(3, s.bestStreak)
        assertEquals(1, s.totalFailure)
    }

    @Test
    fun do_failureToday_currentIsZero() {
        val s = doStats(1, 3, 1 to SUCCESS, 2 to SUCCESS, 3 to FAILURE)
        assertEquals(0, s.currentStreak)
        assertEquals(2, s.bestStreak)
    }

    @Test
    fun do_finishedRunsAreListedForLeaderboard() {
        val s = doStats(1, 8, 1 to SUCCESS, 2 to SUCCESS, 3 to FAILURE, 4 to SUCCESS, 5 to FAILURE, 6 to SUCCESS)
        assertEquals(listOf(2, 1, 1), s.runs.map { it.length })
        assertEquals(listOf(false, false, true), s.runs.map { it.running })
    }

    @Test
    fun do_futureEntriesAreIgnored() {
        val s = doStats(1, 2, 1 to SUCCESS, 5 to SUCCESS)
        assertEquals(1, s.currentStreak)
    }

    // ---- AVOID habits ----

    @Test
    fun avoid_unansweredDaysCountAsClean() {
        // started day 1, nothing answered, today is day 10 and still open: days 1..9 are clean
        val s = avoidStats(1, 10)
        assertEquals(9, s.currentStreak)
    }

    @Test
    fun avoid_todayCountsOnceAnsweredClean() {
        val s = avoidStats(1, 10, 10 to SUCCESS)
        assertEquals(10, s.currentStreak)
    }

    @Test
    fun avoid_createdToday_isZeroUntilAnswered() {
        assertEquals(0, avoidStats(10, 10).currentStreak)
        assertEquals(1, avoidStats(10, 10, 10 to SUCCESS).currentStreak)
    }

    @Test
    fun avoid_slipResetsCounterAndRemembersBest() {
        // clean days 1..4, slip on day 5, then 6..9 clean and today (10) open
        val s = avoidStats(1, 10, 5 to FAILURE)
        assertEquals(4, s.currentStreak) // days 6..9
        assertEquals(4, s.bestStreak)    // days 1..4 ties, still 4
        assertEquals(1, s.totalFailure)
    }

    @Test
    fun avoid_slipToday_currentIsZero() {
        val s = avoidStats(1, 10, 10 to FAILURE)
        assertEquals(0, s.currentStreak)
        assertEquals(9, s.bestStreak)
    }

    @Test
    fun avoid_bestComesFromEarlierRun() {
        // clean 1..6, slip 7, clean 8..9, today 10 open
        val s = avoidStats(1, 10, 7 to FAILURE)
        assertEquals(2, s.currentStreak)
        assertEquals(6, s.bestStreak)
    }

    @Test
    fun avoid_backToBackSlipsMakeNoEmptyRun() {
        val s = avoidStats(1, 5, 2 to FAILURE, 3 to FAILURE)
        assertEquals(listOf(1, 1), s.runs.map { it.length }) // day 1, then day 4
    }
}
