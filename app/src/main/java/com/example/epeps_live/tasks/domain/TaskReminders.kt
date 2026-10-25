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

    fun parse(csv: String): Set<Int> =
        csv.split(',').mapNotNull { it.trim().toIntOrNull() }.filter { it >= 0 }.toSet()

    fun format(steps: Set<Int>): String = steps.sorted().joinToString(",")

    /** "09:00: on the day, 1 day before", or "Off". */
    fun summary(task: Task): String {
        if (!task.reminderEnabled) return "Off"
        val steps = parse(task.reminderOffsets).sorted()
        if (steps.isEmpty()) return "Off"
        val time = "%02d:%02d".format(task.reminderMinutes / 60, task.reminderMinutes % 60)
        return "$time, " + steps.joinToString(", ") { label(it).replaceFirstChar { c -> c.lowercase() } }
    }

    /**
     * The next moment a reminder is due for [task]: the earliest of its steps, each at the chosen time of day,
     * that is still after [now]. Null when reminders are off, no steps are chosen, or every step has passed
     * (an overdue task gets no further reminders; it is shown as overdue in the list and the widget).
     */
    fun next(now: LocalDateTime, task: Task): LocalDateTime? {
        if (!task.reminderEnabled) return null
        val time = LocalTime.of(task.reminderMinutes / 60, task.reminderMinutes % 60)
        return parse(task.reminderOffsets)
            .map { LocalDateTime.of(task.dueDate.minusDays(it.toLong()), time) }
            .filter { it.isAfter(now) }
            .minOrNull()
    }
}
