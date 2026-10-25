package com.example.epeps_live.habits

import com.example.epeps_live.habits.data.Habit
import com.example.epeps_live.habits.data.HabitMode
import com.example.epeps_live.habits.data.effectiveIntervalDays
import com.example.epeps_live.habits.reminders.ReminderFade
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ReminderFadeTest {
    @Test
    fun intervalFor_followsTheStreakSteps() {
        assertEquals(1, ReminderFade.intervalFor(0))
        assertEquals(1, ReminderFade.intervalFor(13))
        assertEquals(3, ReminderFade.intervalFor(14))
        assertEquals(3, ReminderFade.intervalFor(29))
        assertEquals(7, ReminderFade.intervalFor(30))
        assertEquals(14, ReminderFade.intervalFor(60))
        assertEquals(30, ReminderFade.intervalFor(90))
        assertEquals(30, ReminderFade.intervalFor(500))
    }

    private fun habit(fade: Boolean, manual: Int, faded: Int) = Habit(
        name = "h", question = "q", mode = HabitMode.DO, createdAt = LocalDate.of(2026, 1, 1),
        reminderIntervalDays = manual, reminderFade = fade, fadeIntervalDays = faded,
    )

    @Test
    fun effectiveInterval_isTheLargerOfManualAndFade_andIgnoresFadeWhenOff() {
        assertEquals(7, habit(fade = true, manual = 1, faded = 7).effectiveIntervalDays())
        assertEquals(14, habit(fade = true, manual = 14, faded = 3).effectiveIntervalDays())
        assertEquals(1, habit(fade = false, manual = 1, faded = 7).effectiveIntervalDays())
        assertEquals(2, habit(fade = false, manual = 2, faded = 30).effectiveIntervalDays())
    }

    @Test
    fun describe_listsEveryStep() {
        assertEquals(
            "from 14 days: every 3rd day, from 30 days: once a week, from 60 days: every 2 weeks, from 90 days: once a month",
            ReminderFade.describe(),
        )
    }
}
