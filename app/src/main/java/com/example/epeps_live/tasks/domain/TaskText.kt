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

/**
 * How a task is doing, which also decides its colour: green while there is time, amber in the last day before it is
 * due, red once it is overdue.
 */
enum class Urgency { OVERDUE, SOON, LATER }

/** The words shown for a task: how it repeats, and how far away it is. */
object TaskText {
    /** A task counts as "soon" in the last this-many hours before it is due. */
    const val SOON_HOURS = 24L

    /**
     * Up to this many hours away (or overdue) the distance is counted in hours, beyond it in days. A task set to
     * "72 hours" therefore reads "72 h" straight after it is started, not "3 days" for the first minute.
     */
    const val HOURS_LIMIT = 72L

    fun daysUntil(due: LocalDate, today: LocalDate): Long = ChronoUnit.DAYS.between(today, due)

    fun urgency(dueAt: LocalDateTime, now: LocalDateTime): Urgency = when {
        dueAt.isBefore(now) -> Urgency.OVERDUE
        ChronoUnit.MINUTES.between(now, dueAt) <= SOON_HOURS * 60 -> Urgency.SOON
        else -> Urgency.LATER
    }

    private enum class Kind { NOW, AMOUNT, OVERDUE, DATE }

    private class Described(val kind: Kind, val text: String)

    private fun describe(dueAt: LocalDateTime, now: LocalDateTime, locale: Locale): Described {
        val minutes = ChronoUnit.MINUTES.between(now, dueAt)
        val away = abs(minutes)
        val later = minutes >= 0
        return when {
            away == 0L -> Described(Kind.NOW, "now")
            away < 60 -> if (later) Described(Kind.AMOUNT, "$away min") else Described(Kind.OVERDUE, "overdue by $away min")
            away < (HOURS_LIMIT + 1) * 60 -> {
                val hours = away / 60
                if (later) Described(Kind.AMOUNT, "$hours h") else Described(Kind.OVERDUE, "overdue by $hours h")
            }
            else -> {
                val days = daysUntil(dueAt.toLocalDate(), now.toLocalDate())
                when {
                    days < 0 -> Described(Kind.OVERDUE, "overdue by ${-days} days")
                    days < 14 -> Described(Kind.AMOUNT, "$days days")
                    else -> Described(Kind.DATE, dueAt.toLocalDate().format(DateTimeFormatter.ofPattern("d MMM", locale)))
                }
            }
        }
    }

    /**
     * The short form for lists and the widget, where the colour already says what it is about: "25 min", "30 h",
     * "5 days", "8 Nov" (from two weeks away), "overdue by 5 h". Up to 72 hours it is counted in hours, under an
     * hour in minutes.
     */
    fun due(dueAt: LocalDateTime, now: LocalDateTime, locale: Locale = Locale.getDefault()): String =
        describe(dueAt, now, locale).text

    /** The same as a sentence, for a notification with no colour around it: "Due in 30 h", "Overdue by 5 h". */
    fun dueSentence(dueAt: LocalDateTime, now: LocalDateTime, locale: Locale = Locale.getDefault()): String {
        val described = describe(dueAt, now, locale)
        return when (described.kind) {
            Kind.NOW -> "Due now"
            Kind.AMOUNT -> "Due in ${described.text}"
            Kind.DATE -> "Due ${described.text}"
            Kind.OVERDUE -> described.text.replaceFirstChar { it.uppercase() }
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
