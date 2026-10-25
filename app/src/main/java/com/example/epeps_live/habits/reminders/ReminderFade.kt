package com.example.epeps_live.habits.reminders

/**
 * Automatic fading of a habit's reminders: the longer the current streak, the rarer the reminders, because a habit that
 * runs by itself needs fewer prompts. A "no" ends the streak and with it the fading. The result only ever raises the
 * interval set by hand on the frequency slider, never lowers it.
 */
object ReminderFade {
    /** From this many days in a row: at least this many days between reminders. */
    val STEPS = listOf(14 to 3, 30 to 7, 60 to 14, 90 to 30)

    fun intervalFor(currentStreak: Int): Int = STEPS.lastOrNull { currentStreak >= it.first }?.second ?: 1

    /** "From 14 days: every 3rd day, from 30 days: once a week, ..." for the hint under the switch. */
    fun describe(): String = STEPS.joinToString(", ") { (days, interval) ->
        "from $days days: " + ReminderTime.taperLabel(interval).replaceFirstChar { it.lowercase() }
    }
}
