package com.example.epeps_live.tasks.domain

import com.example.epeps_live.tasks.data.IntervalUnit
import com.example.epeps_live.tasks.data.Task
import com.example.epeps_live.tasks.data.TaskKind
import java.time.LocalDate
import java.time.YearMonth

/**
 * The due-date rules, pure and tested. A task stores its current due date; this works out the first one for a
 * new or re-scheduled task and the next one after the task is done.
 */
object TaskSchedule {

    /** The first due date of a task that is new or whose schedule was just changed. */
    fun initialDue(task: Task, today: LocalDate): LocalDate = when (task.kind) {
        TaskKind.WEEKLY -> weekdayOnOrAfter(today, task.weekday)
        TaskKind.MONTHLY -> dayOfMonthOnOrAfter(today, task.dayOfMonth)
        // Counting starts from the last time it was done, or from today when that is not known.
        TaskKind.AFTER_LAST -> addInterval(task.lastDone ?: today, task)
    }

    /**
     * The due date after the task was done on [doneOn].
     *
     * Fixed schedules (weekly, monthly) move to the next occurrence after whichever is later, the date it was due or
     * the day it was done: doing it early still uses up the occurrence it was early for, and doing it late skips the
     * occurrences that already passed. A task counted from the last time starts counting again from [doneOn].
     */
    fun nextDue(task: Task, doneOn: LocalDate): LocalDate {
        val base = if (task.dueDate.isAfter(doneOn)) task.dueDate else doneOn
        return when (task.kind) {
            TaskKind.WEEKLY -> weekdayOnOrAfter(base.plusDays(1), task.weekday).plusWeeks((task.interval - 1).toLong())
            TaskKind.MONTHLY -> {
                val first = dayOfMonthOnOrAfter(base.plusDays(1), task.dayOfMonth)
                dayInMonth(YearMonth.from(first).plusMonths((task.interval - 1).toLong()), task.dayOfMonth)
            }
            TaskKind.AFTER_LAST -> addInterval(doneOn, task)
        }
    }

    private fun addInterval(date: LocalDate, task: Task): LocalDate = when (task.unit) {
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
