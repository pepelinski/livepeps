package com.example.epeps_live.tasks.domain

import com.example.epeps_live.tasks.data.IntervalUnit
import com.example.epeps_live.tasks.data.Task
import com.example.epeps_live.tasks.data.TaskKind
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

/** How urgent a task is, for ordering and colouring. */
enum class Urgency { OVERDUE, TODAY, SOON, LATER }

/** The words shown for a task: how it repeats, and how far away it is. */
object TaskText {
    private const val SOON_DAYS = 3L

    /**
     * Up to this many hours away (or overdue) the distance is counted in hours, beyond it in days. A task set to
     * "72 hours" therefore reads "due in 72 h" straight after it is started, not "3 days" for the first minute.
     */
    const val HOURS_LIMIT = 72L

    fun daysUntil(due: LocalDate, today: LocalDate): Long = ChronoUnit.DAYS.between(today, due)

    fun urgency(dueAt: LocalDateTime, now: LocalDateTime): Urgency {
        val days = daysUntil(dueAt.toLocalDate(), now.toLocalDate())
        return when {
            dueAt.isBefore(now) -> Urgency.OVERDUE
            days == 0L -> Urgency.TODAY
            days <= SOON_DAYS -> Urgency.SOON
            else -> Urgency.LATER
        }
    }

    /**
     * How far away the due moment is. Under 72 hours it is counted precisely: "due in 30 h", "due in 25 min",
     * "overdue by 5 h". Beyond that it is days: "due in 5 days", "overdue by 4 days", and a date once it is two weeks
     * or more away.
     */
    fun due(dueAt: LocalDateTime, now: LocalDateTime, locale: Locale = Locale.getDefault()): String {
        val minutes = ChronoUnit.MINUTES.between(now, dueAt)
        val away = abs(minutes)
        val later = minutes >= 0
        return when {
            away == 0L -> "due now"
            away < 60 -> if (later) "due in $away min" else "overdue by $away min"
            away < (HOURS_LIMIT + 1) * 60 -> {
                val hours = away / 60
                if (later) "due in $hours h" else "overdue by $hours h"
            }
            else -> {
                val days = daysUntil(dueAt.toLocalDate(), now.toLocalDate())
                when {
                    days < 0 -> "overdue by ${-days} days"
                    days < 14 -> "due in $days days"
                    else -> "due " + dueAt.toLocalDate().format(DateTimeFormatter.ofPattern("d MMM", locale))
                }
            }
        }
    }

    /** "Every week on Saturday", "Every 3 months on the 15th", "72 hours after last done". */
    fun schedule(task: Task, locale: Locale = Locale.getDefault()): String = when (task.kind) {
        TaskKind.WEEKLY -> {
            val day = DayOfWeek.of(task.weekday).getDisplayName(TextStyle.FULL, locale)
            (if (task.interval == 1) "Every week" else "Every ${task.interval} weeks") + " on $day"
        }
        TaskKind.MONTHLY ->
            (if (task.interval == 1) "Every month" else "Every ${task.interval} months") + " on the ${ordinal(task.dayOfMonth)}"
        TaskKind.AFTER_LAST -> {
            val unit = when (task.unit) {
                IntervalUnit.HOURS -> "hour"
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
