package com.example.epeps_live.tasks.domain

import com.example.epeps_live.tasks.data.IntervalUnit
import com.example.epeps_live.tasks.data.Task
import com.example.epeps_live.tasks.data.TaskKind
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth

/**
 * The due-moment rules, pure and tested. A task stores its current due date and time; this works out the first one
 * for a new or re-scheduled task and the next one after the task is done. Every due moment is a date plus the task's
 * time of day, except for tasks counted in hours, which are exact to the minute from the moment they were done.
 */
object TaskSchedule {

    fun timeOf(minutes: Int): LocalTime = LocalTime.of(minutes / 60, minutes % 60)

    /** The moment the task is due now. */
    fun dueAt(task: Task): LocalDateTime = LocalDateTime.of(task.dueDate, timeOf(task.dueMinutes))

    /** The first due moment of a task that is new or whose schedule was just changed. */
    fun initialDue(task: Task, now: LocalDateTime): LocalDateTime {
        val time = timeOf(task.dueMinutes)
        return when (task.kind) {
            TaskKind.WEEKLY -> firstAfter(now, time) { weekdayOnOrAfter(it, task.weekday) }
            TaskKind.MONTHLY -> firstAfter(now, time) { dayOfMonthOnOrAfter(it, task.dayOfMonth) }
            TaskKind.AFTER_LAST ->
                if (task.unit == IntervalUnit.HOURS) now.plusHours(task.interval.toLong())
                // Counting starts from the last time it was done, or from today when that is not known.
                else LocalDateTime.of(addInterval(task.lastDone ?: now.toLocalDate(), task), time)
        }
    }

    /**
     * The due moment after the task was done at [doneAt].
     *
     * Fixed schedules (weekly, monthly) move to the next occurrence after whichever is later, the date it was due or
     * the day it was done: doing it early still uses up the occurrence it was early for, and doing it late skips the
     * occurrences that already passed. A task counted from the last time starts counting again from [doneAt]: in hours
     * to the minute, in days, weeks or months from that day at the task's due time.
     */
    fun nextDue(task: Task, doneAt: LocalDateTime): LocalDateTime {
        val doneOn = doneAt.toLocalDate()
        val time = timeOf(task.dueMinutes)
        val base = if (task.dueDate.isAfter(doneOn)) task.dueDate else doneOn
        return when (task.kind) {
            TaskKind.WEEKLY ->
                LocalDateTime.of(weekdayOnOrAfter(base.plusDays(1), task.weekday).plusWeeks((task.interval - 1).toLong()), time)
            TaskKind.MONTHLY -> {
                val first = dayOfMonthOnOrAfter(base.plusDays(1), task.dayOfMonth)
                LocalDateTime.of(dayInMonth(YearMonth.from(first).plusMonths((task.interval - 1).toLong()), task.dayOfMonth), time)
            }
            TaskKind.AFTER_LAST ->
                if (task.unit == IntervalUnit.HOURS) doneAt.plusHours(task.interval.toLong())
                else LocalDateTime.of(addInterval(doneOn, task), time)
        }
    }

    /** The first occurrence strictly after [now]: today's counts only if its time has not passed yet. */
    private fun firstAfter(now: LocalDateTime, time: LocalTime, next: (LocalDate) -> LocalDate): LocalDateTime {
        var date = next(now.toLocalDate())
        if (!LocalDateTime.of(date, time).isAfter(now)) date = next(date.plusDays(1))
        return LocalDateTime.of(date, time)
    }

    private fun addInterval(date: LocalDate, task: Task): LocalDate = when (task.unit) {
        IntervalUnit.HOURS -> date.plusDays(task.interval / 24L) // not used: hours are added to the exact moment
        IntervalUnit.DAYS -> date.plusDays(task.interval.toLong())
        IntervalUnit.WEEKS -> date.plusWeeks(task.interval.toLong())
        IntervalUnit.MONTHS -> date.plusMonths(task.interval.toLong())
    }

    /** The first date on or after [date] that falls on [isoWeekday] (1 = Monday ... 7 = Sunday). */
    fun weekdayOnOrAfter(date: LocalDate, isoWeekday: Int): LocalDate =
        date.plusDays(((isoWeekday - date.dayOfWeek.value + 7) % 7).toLong())

    /** The first date on or after [date] on day [day] of a month; a short month uses its last day. */
    fun dayOfMonthOnOrAfter(date: LocalDate, day: Int): LocalDate {
        val thisMonth = dayInMonth(YearMonth.from(date), day)
        return if (thisMonth >= date) thisMonth else dayInMonth(YearMonth.from(date).plusMonths(1), day)
    }

    private fun dayInMonth(month: YearMonth, day: Int): LocalDate = month.atDay(minOf(day, month.lengthOfMonth()))
}
