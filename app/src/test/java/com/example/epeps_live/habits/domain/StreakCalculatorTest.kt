package com.example.epeps_live.habits.domain

import com.example.epeps_live.habits.data.Outcome
import com.example.epeps_live.habits.data.Outcome.FAILURE
import com.example.epeps_live.habits.data.Outcome.SUCCESS
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StreakCalculatorTest {

    private fun d(day: Int): LocalDate = LocalDate.of(2026, 10, day)

    private fun stats(start: Int, today: Int, vararg answers: Pair<Int, Outcome>) =
        StreakCalculator.calculate(d(start), answers.associate { d(it.first) to it.second }, d(today))

    @Test
    fun noAnswers_unansweredDaysCountAsYes() {
        // started day 1, nothing answered, today is day 10 and still open: days 1..9 count
        val s = stats(1, 10)
        assertEquals(9, s.currentStreak)
        assertEquals(9, s.bestStreak)
        assertEquals(9, s.yesDays)
        assertEquals(9, s.unansweredDays)
    }

    @Test
    fun createdToday_isZeroUntilAnswered() {
        assertEquals(0, stats(10, 10).currentStreak)
        assertEquals(1, stats(10, 10, 10 to SUCCESS).currentStreak)
    }

    @Test
    fun todayCountsOnceAnsweredYes() {
        assertEquals(9, stats(1, 10).currentStreak)
        assertEquals(10, stats(1, 10, 10 to SUCCESS).currentStreak)
    }

    @Test
    fun clearedDayInTheMiddleDoesNotBreakOrShrinkTheStreak() {
        // yes on 15, nothing on 16, yes on 17: all three days count
        val s = stats(15, 17, 15 to SUCCESS, 17 to SUCCESS)
        assertEquals(3, s.currentStreak)
        assertEquals(3, s.yesDays)
    }

    @Test
    fun noResetsCurrentAndKeepsBest() {
        // days 1..6 count, no on day 7, then 8..9 count, today (10) still open
        val s = stats(1, 10, 7 to FAILURE)
        assertEquals(2, s.currentStreak)
        assertEquals(6, s.bestStreak)
        assertEquals(1, s.noDays)
    }

    @Test
    fun noToday_currentIsZero() {
        val s = stats(1, 10, 10 to FAILURE)
        assertEquals(0, s.currentStreak)
        assertEquals(9, s.bestStreak)
    }

    @Test
    fun noDaysAreNotCountedAsYesDays() {
        // days 1, 2 and 4 count; day 3 is a no; today is day 5 and still open
        val s = stats(1, 5, 3 to FAILURE)
        assertEquals(3, s.yesDays)
        assertEquals(1, s.currentStreak)
    }

    @Test
    fun backToBackNosMakeNoEmptyRun() {
        val s = stats(1, 5, 2 to FAILURE, 3 to FAILURE)
        assertEquals(listOf(1, 1), s.runs.map { it.length }) // day 1, then day 4
    }

    @Test
    fun runsAreListedForTheOverview() {
        // days 1..2, no on 3, day 4, no on 5, days 6..7, today 8 open
        val s = stats(1, 8, 3 to FAILURE, 5 to FAILURE)
        assertEquals(listOf(2, 1, 2), s.runs.map { it.length })
        assertEquals(listOf(false, false, true), s.runs.map { it.running })
        assertEquals(5, s.yesDays)
    }

    @Test
    fun backFilledAnswersBeforeCreationExtendTheStart() {
        // habit created day 10, but day 5 was answered: counting starts at day 5
        val s = stats(10, 10, 5 to SUCCESS)
        assertEquals(5, s.currentStreak) // days 5..9
    }

    @Test
    fun startDate_isTheEarlierOfCreationAndFirstAnswer() {
        assertEquals(d(10), stats(10, 10).startDate)
        assertEquals(d(5), stats(10, 10, 5 to SUCCESS).startDate)
        assertEquals(d(10), stats(10, 12, 11 to SUCCESS).startDate)
    }

    @Test
    fun futureEntriesAreIgnored() {
        val s = stats(1, 2, 1 to SUCCESS, 5 to FAILURE)
        assertEquals(1, s.currentStreak)
        assertEquals(0, s.noDays)
    }

    @Test
    fun unansweredDaysAreCountedBeforeToday() {
        // days 1..9 before today, two of them answered
        val s = stats(1, 10, 1 to SUCCESS, 2 to FAILURE)
        assertEquals(7, s.unansweredDays)
    }
}
