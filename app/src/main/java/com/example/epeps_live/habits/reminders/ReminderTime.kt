package com.example.epeps_live.habits.reminders

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Pure reminder-time logic. Days are a bitmask: bit 0 = Monday ... bit 6 = Sunday. */
object ReminderTime {
    const val ALL_DAYS = 0b1111111
    private const val WEEKDAYS = 0b0011111
    private const val WEEKENDS = 0b1100000
    private val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    /** Tapering steps, left to right on the slider: minimum days between reminders. */
    val TAPER_DAYS = listOf(1, 2, 3, 7, 14, 30, 60, 90)

    fun taperLabel(days: Int): String = when (days) {
        1 -> "Every selected day"
        2 -> "Every 2nd day"
        3 -> "Every 3rd day"
        7 -> "Once a week"
        14 -> "Every 2 weeks"
        30 -> "Once a month"
        60 -> "Every 2 months"
        90 -> "Every 3 months"
        else -> "Every $days days"
    }

    /**
     * The next moment strictly after [now] that matches the time of day and a selected weekday.
     * With [intervalDays] > 1 it also waits until that many days have passed since [lastReminder];
     * the next selected weekday on or after that date is used.
     */
    fun next(
        now: LocalDateTime,
        minutes: Int,
        daysMask: Int,
        intervalDays: Int = 1,
        lastReminder: LocalDate? = null,
    ): LocalDateTime? {
        if (daysMask and ALL_DAYS == 0) return null
        val time = LocalTime.of(minutes / 60, minutes % 60)
        val today = now.toLocalDate()
        val earliest = if (intervalDays > 1 && lastReminder != null) lastReminder.plusDays(intervalDays.toLong()) else today
        val start = if (earliest.isAfter(today)) earliest else today
        for (offset in 0L..7L) {
            val date = start.plusDays(offset)
            val bit = date.dayOfWeek.value - 1
            if ((daysMask shr bit) and 1 == 0) continue
            val candidate = LocalDateTime.of(date, time)
            if (candidate.isAfter(now)) return candidate
        }
        return null
    }

    fun describe(minutes: Int, daysMask: Int, intervalDays: Int = 1): String {
        val time = "%02d:%02d".format(minutes / 60, minutes % 60)
        val days = when (val mask = daysMask and ALL_DAYS) {
            0 -> "no days selected"
            ALL_DAYS -> "every day"
            WEEKDAYS -> "weekdays"
            WEEKENDS -> "weekends"
            else -> dayNames.filterIndexed { i, _ -> (mask shr i) and 1 == 1 }.joinToString(", ")
        }
        val taper = if (intervalDays > 1) " (${taperLabel(intervalDays).lowercase()})" else ""
        return "$time, $days$taper"
    }
}
