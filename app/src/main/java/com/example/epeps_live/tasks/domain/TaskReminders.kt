package com.example.epeps_live.tasks.domain

import com.example.epeps_live.tasks.data.Task
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Reminders for a task come in steps before it is due, chosen per task: "on the day", "1 day before",
 * "1 week before", and so on. Each step is a number of days before the due date, stored as "0,1,7".
 */
object TaskReminders {
    /** The steps offered in the editor, in days before the due date. */
    val CHOICES = listOf(0, 1, 2, 3, 7, 14)

    fun label(daysBefore: Int): String = when (daysBefore) {
        0 -> "On the day"
        1 -> "1 day before"
        7 -> "1 week before"
        14 -> "2 weeks before"
        else -> "$daysBefore days before"
    }

    /** Hour steps offered in the editor: hours before the due moment (0 = when it is due), for tasks counted in hours. */
    val HOUR_CHOICES = listOf(48, 24, 12, 6, 1, 0)

    fun hourLabel(hours: Int): String = when (hours) {
        0 -> "When it is due"
        1 -> "1 hour before"
        else -> "$hours hours before"
    }

    fun parse(csv: String): Set<Int> =
        csv.split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it >= 0 }.toSet()

    fun format(steps: Set<Int>): String = steps.sorted().joinToString(",")

    /** The moments of the hour steps: the due moment minus each chosen number of hours. */
    fun hourMoments(task: Task): List<LocalDateTime> =
        parse(task.reminderHours).map { TaskSchedule.dueAt(task).minusHours(it.toLong()) }

    /**
     * Whether an alarm that fires at [now] should show a notification: today is one of the day steps, or an hour step
     * falls within the last half hour (alarms can arrive a little late).
     */
    fun shouldNotify(now: LocalDateTime, task: Task): Boolean {
        if (!task.reminderEnabled) return false
        val days = TaskText.daysUntil(task.dueDate, now.toLocalDate())
        if (days >= 0 && days.toInt() in parse(task.reminderOffsets)) return true
        return hourMoments(task).any { !it.isAfter(now) && it.isAfter(now.minusMinutes(30)) }
    }

    /** "09:00: on the day, 1 day before; 24 hours before", or "Off". */
    fun summary(task: Task): String {
        if (!task.reminderEnabled) return "Off"
        val steps = parse(task.reminderOffsets).sorted()
        val hours = parse(task.reminderHours).sortedDescending()
        if (steps.isEmpty() && hours.isEmpty()) return "Off"
        val parts = mutableListOf<String>()
        if (steps.isNotEmpty()) {
            val time = "%02d:%02d".format(task.reminderMinutes / 60, task.reminderMinutes % 60)
            parts += "$time, " + steps.joinToString(", ") { label(it).replaceFirstChar { c -> c.lowercase() } }
        }
        if (hours.isNotEmpty()) parts += hours.joinToString(", ") { hourLabel(it).replaceFirstChar { c -> c.lowercase() } }
        return parts.joinToString("; ")
    }

    /**
     * The next moment a reminder is due for [task]: the earliest of its steps, each at the chosen time of day,
     * that is still after [now]. Null when reminders are off, no steps are chosen, or every step has passed
     * (an overdue task gets no further reminders; it is shown as overdue in the list and the widget).
     */
    fun next(now: LocalDateTime, task: Task): LocalDateTime? {
        if (!task.reminderEnabled) return null
        val time = LocalTime.of(task.reminderMinutes / 60, task.reminderMinutes % 60)
        val dayMoments = parse(task.reminderOffsets).map { LocalDateTime.of(task.dueDate.minusDays(it.toLong()), time) }
        return (dayMoments + hourMoments(task)).filter { it.isAfter(now) }.minOrNull()
    }
}

