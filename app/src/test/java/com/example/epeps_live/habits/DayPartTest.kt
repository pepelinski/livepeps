package com.example.epeps_live.habits

import com.example.epeps_live.habits.data.Habit
import com.example.epeps_live.habits.data.HabitMode
import com.example.epeps_live.habits.domain.DayPart
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DayPartTest {
    private fun habit(enabled: Boolean, minutes: Int) = Habit(
        name = "h", question = "q", mode = HabitMode.DO, createdAt = LocalDate.of(2026, 12, 28),
        reminderEnabled = enabled, reminderMinutes = minutes,
    )

    @Test
    fun partOfDayFollowsTheReminderTime() {
        assertEquals(DayPart.MORNING, DayPart.of(habit(true, 5 * 60 + 10)))
        assertEquals(DayPart.MORNING, DayPart.of(habit(true, 9 * 60 + 59)))
        assertEquals(DayPart.MIDDAY, DayPart.of(habit(true, 10 * 60)))
        assertEquals(DayPart.MIDDAY, DayPart.of(habit(true, 16 * 60 + 59)))
        assertEquals(DayPart.EVENING, DayPart.of(habit(true, 17 * 60)))
        assertEquals(DayPart.EVENING, DayPart.of(habit(true, 20 * 60 + 45)))
    }

    @Test
    fun aHabitWithoutAReminderIsAnytime() {
        assertEquals(DayPart.ANYTIME, DayPart.of(habit(false, 7 * 60)))
    }
}
