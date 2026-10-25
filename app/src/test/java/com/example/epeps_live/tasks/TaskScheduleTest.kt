package com.example.epeps_live.tasks

import com.example.epeps_live.tasks.data.IntervalUnit
import com.example.epeps_live.tasks.data.Task
import com.example.epeps_live.tasks.data.TaskKind
import com.example.epeps_live.tasks.domain.TaskSchedule
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class TaskScheduleTest {

    private fun d(month: Int, day: Int, year: Int = 2026) = LocalDate.of(year, month, day)

    // Oct 19 2026 is a Monday, Oct 24 a Saturday, Oct 31 a Saturday.
    private val monday = d(10, 19)
    private val saturday = d(10, 24)

    private fun weekly(weekday: Int = 6, interval: Int = 1, due: LocalDate = saturday) =
        Task(name = "t", kind = TaskKind.WEEKLY, weekday = weekday, interval = interval, dueDate = due)

    private fun monthly(day: Int, interval: Int = 1, due: LocalDate) =
        Task(name = "t", kind = TaskKind.MONTHLY, dayOfMonth = day, interval = interval, dueDate = due)

    private fun afterLast(interval: Int, unit: IntervalUnit, due: LocalDate = monday, lastDone: LocalDate? = null) =
        Task(name = "t", kind = TaskKind.AFTER_LAST, interval = interval, unit = unit, dueDate = due, lastDone = lastDone)

    @Test
    fun testDatesAreRealWeekdays() {
        assertEquals(DayOfWeek.MONDAY, monday.dayOfWeek)
        assertEquals(DayOfWeek.SATURDAY, saturday.dayOfWeek)
        assertEquals(DayOfWeek.SATURDAY, d(10, 31).dayOfWeek)
    }

    // ---- first due date ----

    @Test
    fun initialDue_weekly_isTheNextChosenWeekday() {
        assertEquals(saturday, TaskSchedule.initialDue(weekly(), monday))
        assertEquals(saturday, TaskSchedule.initialDue(weekly(), saturday)) // today counts
        assertEquals(d(10, 31), TaskSchedule.initialDue(weekly(), d(10, 25)))
    }

    @Test
    fun initialDue_monthly_isTheNextChosenDay() {
        assertEquals(d(10, 25), TaskSchedule.initialDue(monthly(25, due = monday), monday))
        assertEquals(d(11, 10), TaskSchedule.initialDue(monthly(10, due = monday), monday))
        assertEquals(d(10, 25), TaskSchedule.initialDue(monthly(25, due = monday), d(10, 25)))
    }

    @Test
    fun initialDue_monthly_dayThirtyOneUsesTheLastDayOfShortMonths() {
        assertEquals(d(11, 30), TaskSchedule.initialDue(monthly(31, due = monday), d(11, 5)))
        assertEquals(d(2, 28, 2027), TaskSchedule.initialDue(monthly(31, due = monday), d(2, 1, 2027)))
    }

    @Test
    fun initialDue_afterLast_countsFromTodayWhenNeverDone() {
        assertEquals(d(11, 18), TaskSchedule.initialDue(afterLast(30, IntervalUnit.DAYS), monday))
    }

    @Test
    fun initialDue_afterLast_countsFromTheKnownLastDone() {
        val task = afterLast(2, IntervalUnit.WEEKS, lastDone = d(10, 1))
        assertEquals(d(10, 15), TaskSchedule.initialDue(task, monday)) // already in the past: overdue
    }

    // ---- weekly: next due after doing it ----

    @Test
    fun nextDue_weekly_onTime() {
        assertEquals(d(10, 31), TaskSchedule.nextDue(weekly(), doneOn = saturday))
    }

    @Test
    fun nextDue_weekly_earlyStillUsesUpThatOccurrence() {
        assertEquals(d(10, 31), TaskSchedule.nextDue(weekly(), doneOn = d(10, 22)))
    }

    @Test
    fun nextDue_weekly_lateGoesToTheNextOccurrenceAfterToday() {
        assertEquals(d(10, 31), TaskSchedule.nextDue(weekly(), doneOn = d(10, 26)))
    }

    @Test
    fun nextDue_weekly_muchLateSkipsEveryMissedOccurrence() {
        val task = weekly(due = d(10, 3))
        assertEquals(d(10, 31), TaskSchedule.nextDue(task, doneOn = d(10, 25)))
    }

    @Test
    fun nextDue_weekly_everyTwoWeeks() {
        assertEquals(d(11, 7), TaskSchedule.nextDue(weekly(interval = 2), doneOn = saturday))
        assertEquals(d(11, 7), TaskSchedule.nextDue(weekly(interval = 2), doneOn = d(10, 26)))
    }

    // ---- monthly ----

    @Test
    fun nextDue_monthly_onTimeEarlyAndLate() {
        val task = monthly(1, due = d(10, 1))
        assertEquals(d(11, 1), TaskSchedule.nextDue(task, doneOn = d(10, 1)))
        assertEquals(d(11, 1), TaskSchedule.nextDue(task, doneOn = d(9, 28)))
        assertEquals(d(11, 1), TaskSchedule.nextDue(task, doneOn = d(10, 25)))
    }

    @Test
    fun nextDue_monthly_dayThirtyOneFollowsTheMonthLength() {
        val january = monthly(31, due = d(1, 31, 2027))
        assertEquals(d(2, 28, 2027), TaskSchedule.nextDue(january, doneOn = d(1, 31, 2027)))
        val february = monthly(31, due = d(2, 28, 2027))
        assertEquals(d(3, 31, 2027), TaskSchedule.nextDue(february, doneOn = d(2, 28, 2027)))
    }

    @Test
    fun nextDue_monthly_everyThreeMonthsAcrossTheNewYear() {
        val task = monthly(15, interval = 3, due = d(10, 15))
        assertEquals(d(1, 15, 2027), TaskSchedule.nextDue(task, doneOn = d(10, 15)))
    }

    @Test
    fun nextDue_monthly_decemberRollsIntoJanuary() {
        val task = monthly(1, due = d(12, 1))
        assertEquals(d(1, 1, 2027), TaskSchedule.nextDue(task, doneOn = d(12, 1)))
    }

    // ---- counted from the last time ----

    @Test
    fun nextDue_afterLast_countsFromTheDayItWasDone_earlyOrLate() {
        val task = afterLast(30, IntervalUnit.DAYS, due = d(10, 24))
        assertEquals(d(11, 21), TaskSchedule.nextDue(task, doneOn = d(10, 22))) // early
        assertEquals(d(11, 25), TaskSchedule.nextDue(task, doneOn = d(10, 26))) // late
    }

    @Test
    fun nextDue_afterLast_weeksAndMonths() {
        assertEquals(d(11, 5), TaskSchedule.nextDue(afterLast(2, IntervalUnit.WEEKS), doneOn = d(10, 22)))
        assertEquals(d(2, 28, 2027), TaskSchedule.nextDue(afterLast(1, IntervalUnit.MONTHS), doneOn = d(1, 31, 2027)))
    }

    @Test
    fun weekdayOnOrAfter_handlesEveryDay() {
        (1..7).forEach { target ->
            val result = TaskSchedule.weekdayOnOrAfter(monday, target)
            assertEquals(target, result.dayOfWeek.value)
            assertEquals(true, !result.isBefore(monday) && result.isBefore(monday.plusDays(7)))
        }
    }
}
