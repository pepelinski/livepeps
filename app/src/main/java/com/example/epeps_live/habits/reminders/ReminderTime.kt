package com.example.epeps_live.habits.reminders

import java.time.LocalDateTime
import java.time.LocalTime

/** Pure reminder-time logic. Days are a bitmask: bit 0 = Monday ... bit 6 = Sunday. */
object ReminderTime {
    const val ALL_DAYS = 0b1111111
    private const val WEEKDAYS = 0b0011111
    private const val WEEKENDS = 0b1100000
    private val dayNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    /** The next moment strictly after [now] that matches the time of day and a selected weekday. */
    fun next(now: LocalDateTime, minutes: Int, daysMask: Int): LocalDateTime? {
        if (daysMask and ALL_DAYS == 0) return null
        val time = LocalTime.of(minutes / 60, minutes % 60)
        for (offset in 0L..7L) {
            val date = now.toLocalDate().plusDays(offset)
            val bit = date.dayOfWeek.value - 1
            if ((daysMask shr bit) and 1 == 0) continue
            val candidate = LocalDateTime.of(date, time)
            if (candidate.isAfter(now)) return candidate
        }
        return null
    }

    fun describe(minutes: Int, daysMask: Int): String {
        val time = "%02d:%02d".format(minutes / 60, minutes % 60)
        val days = when (val mask = daysMask and ALL_DAYS) {
            0 -> "no days selected"
            ALL_DAYS -> "every day"
            WEEKDAYS -> "weekdays"
            WEEKENDS -> "weekends"
            else -> dayNames.filterIndexed { i, _ -> (mask shr i) and 1 == 1 }.joinToString(", ")
        }
        return "$time, $days"
    }
}
