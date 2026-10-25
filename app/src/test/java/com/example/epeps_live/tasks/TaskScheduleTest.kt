package com.example.epeps_live.tasks

import com.example.epeps_live.tasks.data.IntervalUnit
import com.example.epeps_live.tasks.data.Task
import com.example.epeps_live.tasks.data.TaskKind
import com.example.epeps_live.tasks.domain.TaskSchedule
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

class TaskScheduleTest {

    private fun at(month: Int, day: Int, hour: Int = 18, minute: Int = 0, year: Int = 2026) =
        LocalDateTime.of(year, month, day, hour, minute)

    private fun d(month: Int, day: Int, year: Int = 2026) = LocalDate.of(year, month, day)

    // Oct 19 2026 is a Monday, Oct 24 a Saturday, Oct 31 a Saturday. Tasks are due at 18:00 unless said otherwise.
    private val saturday = d(10, 24)

    private fun weekly(weekday: Int = 6, interval: Int = 1, due: LocalDate = saturday) =
        Task(name = "t", kind = TaskKind.WEEKLY, weekday = weekday, interval = interval, dueDate = due)

    private fun monthly(day: Int, interval: Int = 1, due: LocalDate) =
        Task(name = "t", kind = TaskKind.MONTHLY, dayOfMonth = day, interval = interval, dueDate = due)

    private fun afterLast(interval: Int, unit: IntervalUnit, lastDone: LocalDate? = null, due: LocalDate = d(10, 19)) =
        Task(name = "t", kind = TaskKind.AFTER_LAST, interval = interval, unit = unit, dueDate = due, lastDone = lastDone)

    @Test
    fun testDatesAreRealWeekdays() {
        assertEquals(DayOfWeek.MONDAY, d(10, 19).dayOfWeek)
        assertEquals(DayOfWeek.SATURDAY, saturday.dayOfWeek)
        assertEquals(DayOfWeek.SATURDAY, d(10, 31).dayOfWeek)
    }

    @Test
    fun dueAt_isTheDateAtTheTasksTime() {
        assertEquals(at(10, 24, 18, 0), TaskSchedule.dueAt(weekly()))
        assertEquals(at(10, 24, 7, 30), TaskSchedule.dueAt(weekly().copy(dueMinutes = 7 * 60 + 30)))
    }

    // ---- first due moment ----

    @Test
    fun initialDue_weekly_isTheNextChosenWeekdayAtTheDueTime() {
        assertEquals(at(10, 24), TaskSchedule.initialDue(weekly(), at(10, 19, 10)))
        assertEquals(at(10, 31), TaskSchedule.initialDue(weekly(), at(10, 25, 10)))
    }

    @Test
    fun initialDue_weekly_todayCountsOnlyIfTheTimeHasNotPassed() {
        assertEquals(at(10, 24), TaskSchedule.initialDue(weekly(), at(10, 24, 10)))
        assertEquals(at(10, 31), TaskSchedule.initialDue(weekly(), at(10, 24, 19)))
    }

    @Test
    fun initialDue_monthly() {
        val base = monthly(25, due = d(10, 19))
        assertEquals(at(10, 25), TaskSchedule.initialDue(base, at(10, 19, 10)))
        assertEquals(at(11, 10), TaskSchedule.initialDue(monthly(10, due = d(10, 19)), at(10, 19, 10)))
        assertEquals(at(11, 25), TaskSchedule.initialDue(base, at(10, 25, 19))) // the 25th's time has passed
    }

    @Test
    fun initialDue_monthly_dayThirtyOneUsesTheLastDayOfShortMonths() {
        assertEquals(at(11, 30), TaskSchedule.initialDue(monthly(31, due = d(10, 19)), at(11, 5, 10)))
        assertEquals(at(2, 28, year = 2027), TaskSchedule.initialDue(monthly(31, due = d(10, 19)), at(2, 1, 10, year = 2027)))
    }

    @Test
    fun initialDue_afterLast_inDays_countsFromTodayWhenNeverDone() {
        assertEquals(at(11, 18), TaskSchedule.initialDue(afterLast(30, IntervalUnit.DAYS), at(10, 19, 10)))
    }

    @Test
    fun initialDue_afterLast_inDays_countsFromTheKnownLastDone() {
        val task = afterLast(2, IntervalUnit.WEEKS, lastDone = d(10, 1))
        assertEquals(at(10, 15), TaskSchedule.initialDue(task, at(10, 19, 10))) // already in the past: overdue
    }

    @Test
    fun initialDue_afterLast_inHours_isExactFromNow() {
        assertEquals(at(10, 28, 18, 20), TaskSchedule.initialDue(afterLast(72, IntervalUnit.HOURS), at(10, 25, 18, 20)))
    }

    // ---- weekly: next due after doing it ----

    @Test
    fun nextDue_weekly_onTimeEarlyAndLate() {
        assertEquals(at(10, 31), TaskSchedule.nextDue(weekly(), at(10, 24, 17)))
        assertEquals(at(10, 31), TaskSchedule.nextDue(weekly(), at(10, 22, 9)))   // early still uses up that occurrence
        assertEquals(at(10, 31), TaskSchedule.nextDue(weekly(), at(10, 26, 9)))   // late goes to the next one
        assertEquals(at(10, 31), TaskSchedule.nextDue(weekly(), at(10, 24, 20)))  // later the same day, past the time
    }

    @Test
    fun nextDue_weekly_muchLateSkipsEveryMissedOccurrence() {
        assertEquals(at(10, 31), TaskSchedule.nextDue(weekly(due = d(10, 3)), at(10, 25, 9)))
    }

    @Test
    fun nextDue_weekly_everyTwoWeeks() {
        assertEquals(at(11, 7), TaskSchedule.nextDue(weekly(interval = 2), at(10, 24, 9)))
        assertEquals(at(11, 7), TaskSchedule.nextDue(weekly(interval = 2), at(10, 26, 9)))
    }

    // ---- monthly ----

    @Test
    fun nextDue_monthly_onTimeEarlyAndLate() {
        val task = monthly(1, due = d(10, 1))
        assertEquals(at(11, 1), TaskSchedule.nextDue(task, at(10, 1, 9)))
        assertEquals(at(11, 1), TaskSchedule.nextDue(task, at(9, 28, 9)))
        assertEquals(at(11, 1), TaskSchedule.nextDue(task, at(10, 25, 9)))
    }

    @Test
    fun nextDue_monthly_dayThirtyOneFollowsTheMonthLength() {
        assertEquals(at(2, 28, year = 2027), TaskSchedule.nextDue(monthly(31, due = d(1, 31, 2027)), at(1, 31, 9, year = 2027)))
        assertEquals(at(3, 31, year = 2027), TaskSchedule.nextDue(monthly(31, due = d(2, 28, 2027)), at(2, 28, 9, year = 2027)))
    }

    @Test
    fun nextDue_monthly_everyThreeMonthsAcrossTheNewYear() {
        assertEquals(at(1, 15, year = 2027), TaskSchedule.nextDue(monthly(15, interval = 3, due = d(10, 15)), at(10, 15, 9)))
    }

    @Test
    fun nextDue_monthly_decemberRollsIntoJanuary() {
        assertEquals(at(1, 1, year = 2027), TaskSchedule.nextDue(monthly(1, due = d(12, 1)), at(12, 1, 9)))
    }

    // ---- counted from the last time ----

    @Test
    fun nextDue_afterLast_inDays_countsFromTheDayItWasDone() {
        val task = afterLast(30, IntervalUnit.DAYS, due = d(10, 24))
        assertEquals(at(11, 21), TaskSchedule.nextDue(task, at(10, 22, 9)))  // early
        assertEquals(at(11, 25), TaskSchedule.nextDue(task, at(10, 26, 9)))  // late
    }

    @Test
    fun nextDue_afterLast_weeksAndMonths() {
        assertEquals(at(11, 5), TaskSchedule.nextDue(afterLast(2, IntervalUnit.WEEKS), at(10, 22, 9)))
        assertEquals(at(2, 28, year = 2027), TaskSchedule.nextDue(afterLast(1, IntervalUnit.MONTHS), at(1, 31, 9, year = 2027)))
    }

    @Test
    fun nextDue_afterLast_inHours_isExactToTheMinute() {
        val task = afterLast(72, IntervalUnit.HOURS)
        assertEquals(at(10, 28, 18, 20), TaskSchedule.nextDue(task, at(10, 25, 18, 20)))
        assertEquals(at(10, 28, 7, 5), TaskSchedule.nextDue(task, at(10, 25, 7, 5)))
    }

    @Test
    fun nextDue_afterLast_inHours_ignoresTheDueDateAndCountsFromWhenItWasDone() {
        // done long after it was due: the 72 hours start again from the moment it was done
        val overdue = afterLast(72, IntervalUnit.HOURS, due = d(10, 1))
        assertEquals(at(10, 28, 9, 0), TaskSchedule.nextDue(overdue, at(10, 25, 9, 0)))
    }

    @Test
    fun nextDue_afterLast_acrossMidnightKeepsTheMinutes() {
        assertEquals(at(10, 27, 1, 30), TaskSchedule.nextDue(afterLast(26, IntervalUnit.HOURS), at(10, 25, 23, 30)))
    }

    @Test
    fun weekdayOnOrAfter_handlesEveryDay() {
        (1..7).forEach { target ->
            val result = TaskSchedule.weekdayOnOrAfter(d(10, 19), target)
            assertEquals(target, result.dayOfWeek.value)
            assertEquals(true, !result.isBefore(d(10, 19)) && result.isBefore(d(10, 19).plusDays(7)))
        }
    }
}
