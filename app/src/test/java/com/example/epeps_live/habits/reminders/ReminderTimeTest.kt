package com.example.epeps_live.habits.reminders

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

class ReminderTimeTest {

    private val monday = LocalDate.of(2026, 10, 19)
    private val eightAm = 8 * 60

    private fun at(date: LocalDate, hour: Int, minute: Int = 0): LocalDateTime = date.atTime(hour, minute)

    @Test
    fun testDateIsReallyAMonday() {
        assertEquals(DayOfWeek.MONDAY, monday.dayOfWeek)
    }

    @Test
    fun laterToday_whenTimeNotPassed() {
        val next = ReminderTime.next(at(monday, 7), eightAm, ReminderTime.ALL_DAYS)
        assertEquals(at(monday, 8), next)
    }

    @Test
    fun tomorrow_whenTimePassed() {
        val next = ReminderTime.next(at(monday, 9), eightAm, ReminderTime.ALL_DAYS)
        assertEquals(at(monday.plusDays(1), 8), next)
    }

    @Test
    fun tomorrow_whenExactlyAtTime() {
        val next = ReminderTime.next(at(monday, 8), eightAm, ReminderTime.ALL_DAYS)
        assertEquals(at(monday.plusDays(1), 8), next)
    }

    @Test
    fun singleDay_wrapsToNextWeek() {
        val mondayOnly = 0b0000001
        val next = ReminderTime.next(at(monday, 9), eightAm, mondayOnly)
        assertEquals(at(monday.plusDays(7), 8), next)
    }

    @Test
    fun weekdays_fridayEveningGoesToMonday() {
        val weekdays = 0b0011111
        val friday = monday.plusDays(4)
        val next = ReminderTime.next(at(friday, 20), eightAm, weekdays)
        assertEquals(at(monday.plusDays(7), 8), next)
    }

    @Test
    fun noDaysSelected_isNull() {
        assertNull(ReminderTime.next(at(monday, 9), eightAm, 0))
    }

    @Test
    fun describe_commonPatterns() {
        assertEquals("08:00, every day", ReminderTime.describe(eightAm, ReminderTime.ALL_DAYS))
        assertEquals("19:30, weekdays", ReminderTime.describe(19 * 60 + 30, 0b0011111))
        assertEquals("08:00, Mon, Thu", ReminderTime.describe(eightAm, 0b0001001))
        assertEquals("08:00, no days selected", ReminderTime.describe(eightAm, 0))
    }
}
