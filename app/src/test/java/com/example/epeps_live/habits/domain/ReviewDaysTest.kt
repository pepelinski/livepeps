package com.example.epeps_live.habits.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReviewDaysTest {

    private fun d(day: Int): LocalDate = LocalDate.of(2026, 10, day)
    private val longAgo = d(1).minusDays(100)

    @Test
    fun listsUnansweredDaysOfTheWindowUpToYesterday() {
        // today 20, window 7: days 13..19; 15 and 17 are answered
        val open = ReviewDays.open(longAgo, setOf(d(15), d(17)), d(20), 7)
        assertEquals(listOf(13, 14, 16, 18, 19).map(::d), open)
    }

    @Test
    fun todayIsNeverIncluded() {
        assertTrue(d(20) !in ReviewDays.open(longAgo, emptySet(), d(20), 7))
    }

    @Test
    fun daysBeforeTheHabitExistedAreSkipped() {
        val open = ReviewDays.open(d(17), emptySet(), d(20), 7)
        assertEquals(listOf(17, 18, 19).map(::d), open)
    }

    @Test
    fun habitCreatedTodayHasNothingToReview() {
        assertTrue(ReviewDays.open(d(20), emptySet(), d(20), 7).isEmpty())
    }

    @Test
    fun monthlyWindowLooksBackThirtyDays() {
        assertEquals(30, ReviewDays.open(longAgo, emptySet(), d(31), 30).size)
    }

    @Test
    fun fullyAnsweredWindowIsEmpty() {
        val answered = (13..19).map(::d).toSet()
        assertTrue(ReviewDays.open(longAgo, answered, d(20), 7).isEmpty())
    }
}
