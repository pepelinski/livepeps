package com.example.epeps_live.tasks.domain

import com.example.epeps_live.tasks.data.IntervalUnit
import com.example.epeps_live.tasks.data.Task
import com.example.epeps_live.tasks.data.TaskKind
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/** How urgent a task is, for ordering and colouring. */
enum class Urgency { OVERDUE, TODAY, SOON, LATER }

/** The words shown for a task: how it repeats, and how far away it is. */
object TaskText {
    private const val SOON_DAYS = 3L

    fun daysUntil(due: LocalDate, today: LocalDate): Long = ChronoUnit.DAYS.between(today, due)

    fun urgency(due: LocalDate, today: LocalDate): Urgency {
        val days = daysUntil(due, today)
        return when {
            days < 0 -> Urgency.OVERDUE
            days == 0L -> Urgency.TODAY
            days <= SOON_DAYS -> Urgency.SOON
            else -> Urgency.LATER
        }
    }

    /** "overdue by 2 days", "due today", "due tomorrow", "due in 5 days", and a date once it is two weeks away or more. */
    fun due(due: LocalDate, today: LocalDate, locale: Locale = Locale.getDefault()): String {
        val days = daysUntil(due, today)
        return when {
            days < -1 -> "overdue by ${-days} days"
            days == -1L -> "overdue by 1 day"
            days == 0L -> "due today"
            days == 1L -> "due tomorrow"
            days < 14 -> "due in $days days"
            else -> "due " + due.format(DateTimeFormatter.ofPattern("d MMM", locale))
        }
    }

    /** "Every week on Saturday", "Every 3 months on the 15th", "30 days after last done". */
    fun schedule(task: Task, locale: Locale = Locale.getDefault()): String = when (task.kind) {
        TaskKind.WEEKLY -> {
            val day = DayOfWeek.of(task.weekday).getDisplayName(TextStyle.FULL, locale)
            (if (task.interval == 1) "Every week" else "Every ${task.interval} weeks") + " on $day"
        }
        TaskKind.MONTHLY ->
            (if (task.interval == 1) "Every month" else "Every ${task.interval} months") + " on the ${ordinal(task.dayOfMonth)}"
        TaskKind.AFTER_LAST -> {
            val unit = when (task.unit) {
                IntervalUnit.DAYS -> "day"
                IntervalUnit.WEEKS -> "week"
                IntervalUnit.MONTHS -> "month"
            }
            "${task.interval} $unit${if (task.interval == 1) "" else "s"} after last done"
        }
    }

    /** 1 -> "1st", 2 -> "2nd", 11 -> "11th", 22 -> "22nd". */
    fun ordinal(n: Int): String {
        val suffix = when {
            n % 100 in 11..13 -> "th"
            n % 10 == 1 -> "st"
            n % 10 == 2 -> "nd"
            n % 10 == 3 -> "rd"
            else -> "th"
        }
        return "$n$suffix"
    }
}
