package com.example.epeps_live.habits.domain

import com.example.epeps_live.habits.data.Habit

/** Where the day parts end, in minutes after midnight. Set in Settings. */
data class DayPartLimits(val morningEnd: Int = 10 * 60, val middayEnd: Int = 17 * 60)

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
        /** Before the morning limit (10:00 unless changed in Settings) is morning, until the midday limit (17:00) midday, after that evening. */
        fun of(habit: Habit, limits: DayPartLimits = DayPartLimits()): DayPart = when {
            !habit.reminderEnabled -> ANYTIME
            habit.reminderMinutes < limits.morningEnd -> MORNING
            habit.reminderMinutes < limits.middayEnd -> MIDDAY
            else -> EVENING
        }
    }
}
