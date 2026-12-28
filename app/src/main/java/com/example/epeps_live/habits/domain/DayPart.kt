package com.example.epeps_live.habits.domain

import com.example.epeps_live.habits.data.Habit

/**
 * The part of the day a habit belongs to, taken from its reminder time, so the Habits tab can follow the day: morning
 * routine first, then midday, then the evening. A habit without a reminder is "Anytime". [colorIndex] is a palette
 * index (-1 = none).
 */
enum class DayPart(val label: String, val colorIndex: Int) {
    MORNING("Morning", 14),
    MIDDAY("Midday", 9),
    EVENING("Evening", 3),
    ANYTIME("Anytime", -1),
    ;

    companion object {
        /** Before 10:00 is morning, until 17:00 midday, after that evening. */
        fun of(habit: Habit): DayPart = when {
            !habit.reminderEnabled -> ANYTIME
            habit.reminderMinutes < 10 * 60 -> MORNING
            habit.reminderMinutes < 17 * 60 -> MIDDAY
            else -> EVENING
        }
    }
}
