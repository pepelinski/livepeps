package com.example.epeps_live.habits.reminders

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

class ReviewTimeTest {

    private val sunday = LocalDate.of(2026, 10, 25)
    private val seven = 19 * 60

    private fun at(date: LocalDate, hour: Int, minute: Int = 0): LocalDateTime = date.atTime(hour, minute)

    @Test
    fun testDateIsReallyASunday() {
        assertEquals(DayOfWeek.SUNDAY, sunday.dayOfWeek)
    }

    @Test
    fun neverReviewed_nextIsTheComingSunday() {
        val next = ReviewTime.next(at(sunday.minusDays(6), 10), seven, DayOfWeek.SUNDAY, 7, null)
        assertEquals(at(sunday, 19), next)
    }

    @Test
    fun sameDayBeforeTime_firesToday() {
        assertEquals(at(sunday, 19), ReviewTime.next(at(sunday, 18), seven, DayOfWeek.SUNDAY, 7, null))
    }

    @Test
    fun sameDayAfterTime_waitsAWeek() {
        assertEquals(at(sunday.plusDays(7), 19), ReviewTime.next(at(sunday, 20), seven, DayOfWeek.SUNDAY, 7, null))
    }

    @Test
    fun weekly_countsFromLastReview() {
        val next = ReviewTime.next(at(sunday.plusDays(1), 9), seven, DayOfWeek.SUNDAY, 7, sunday)
        assertEquals(at(sunday.plusDays(7), 19), next)
    }

    @Test
    fun everyTwoWeeks_skipsTheNextSunday() {
        val next = ReviewTime.next(at(sunday.plusDays(1), 9), seven, DayOfWeek.SUNDAY, 14, sunday)
        assertEquals(at(sunday.plusDays(14), 19), next)
    }

    @Test
    fun monthly_landsOnTheNextChosenWeekdayAfterThirtyDays() {
        // Oct 25 + 30 days is Tuesday Nov 24, so the next Sunday is Nov 29
        val next = ReviewTime.next(at(sunday.plusDays(1), 9), seven, DayOfWeek.SUNDAY, 30, sunday)
        assertEquals(at(LocalDate.of(2026, 11, 29), 19), next)
    }
}
