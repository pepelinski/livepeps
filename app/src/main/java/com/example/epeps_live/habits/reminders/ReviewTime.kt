package com.example.epeps_live.habits.reminders

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

object ReviewTime {
    /** Slider steps, left to right: weekly up to monthly. Also how far back a review looks. */
    val INTERVALS = listOf(7, 14, 30)

    fun intervalLabel(days: Int): String = when (days) {
        7 -> "Every week"
        14 -> "Every 2 weeks"
        30 -> "Every month"
        else -> "Every $days days"
    }

    /**
     * The next review: on [dayOfWeek] at [minutes], at least [intervalDays] after [lastReview],
     * and strictly after [now].
     */
    fun next(
        now: LocalDateTime,
        minutes: Int,
        dayOfWeek: DayOfWeek,
        intervalDays: Int,
        lastReview: LocalDate?,
    ): LocalDateTime {
        val time = LocalTime.of(minutes / 60, minutes % 60)
        val today = now.toLocalDate()
        val earliest = lastReview?.plusDays(intervalDays.toLong()) ?: today
        val start = if (earliest.isAfter(today)) earliest else today
        for (offset in 0L..14L) {
            val date = start.plusDays(offset)
            if (date.dayOfWeek != dayOfWeek) continue
            val candidate = LocalDateTime.of(date, time)
            if (candidate.isAfter(now)) return candidate
        }
        error("unreachable: a weekday always occurs within 14 days")
    }
}
