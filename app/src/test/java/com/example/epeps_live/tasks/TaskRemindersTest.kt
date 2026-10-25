package com.example.epeps_live.tasks

import com.example.epeps_live.tasks.data.Task
import com.example.epeps_live.tasks.domain.TaskReminders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class TaskRemindersTest {

    private val due = LocalDate.of(2026, 10, 31)

    private fun task(offsets: String = "0,1", enabled: Boolean = true, minutes: Int = 9 * 60, dueDate: LocalDate = due) =
        Task(name = "t", dueDate = dueDate, reminderEnabled = enabled, reminderMinutes = minutes, reminderOffsets = offsets)

    private fun at(day: Int, hour: Int, month: Int = 10) = LocalDateTime.of(2026, month, day, hour, 0)

    @Test
    fun parseAndFormat_roundTrip() {
        assertEquals(setOf(0, 1, 7), TaskReminders.parse("7, 0,1"))
        assertEquals("0,1,7", TaskReminders.format(setOf(7, 0, 1)))
    }

    @Test
    fun parse_ignoresJunkAndNegatives() {
        assertEquals(setOf(2), TaskReminders.parse("x,-3, 2,,"))
        assertEquals(emptySet<Int>(), TaskReminders.parse(""))
    }

    @Test
    fun next_isTheEarliestStepStillAhead() {
        // steps: 7 days before (Oct 24), 1 day before (Oct 30), on the day (Oct 31), all at 09:00
        val t = task("0,1,7")
        assertEquals(at(24, 9), TaskReminders.next(at(20, 12), t))
    }

    @Test
    fun next_movesOnAsStepsPass() {
        val t = task("0,1,7")
        assertEquals(at(30, 9), TaskReminders.next(at(24, 10), t))
        assertEquals(at(31, 9), TaskReminders.next(at(30, 10), t))
    }

    @Test
    fun next_isStrictlyAfterNow() {
        val t = task("0")
        assertNull(TaskReminders.next(at(31, 9), t))
        assertEquals(at(31, 9), TaskReminders.next(at(31, 8), t))
    }

    @Test
    fun next_isNullWhenEveryStepHasPassed_soOverdueTasksStayQuiet() {
        assertNull(TaskReminders.next(at(31, 12), task("0,1,7")))
        assertNull(TaskReminders.next(at(5, 12, month = 11), task("0,1,7")))
    }

    @Test
    fun next_isNullWhenOffOrWithoutSteps() {
        assertNull(TaskReminders.next(at(1, 0), task(enabled = false)))
        assertNull(TaskReminders.next(at(1, 0), task(offsets = "")))
    }

    @Test
    fun next_usesTheChosenTimeOfDay() {
        assertEquals(LocalDateTime.of(2026, 10, 31, 18, 30), TaskReminders.next(at(20, 12), task("0", minutes = 18 * 60 + 30)))
    }

    @Test
    fun next_followsTheDueDateWhenItMovesForward() {
        // done: the task is now due a week later, so the reminders move with it
        val moved = task("0,1", dueDate = LocalDate.of(2026, 11, 7))
        assertEquals(LocalDateTime.of(2026, 11, 6, 9, 0), TaskReminders.next(at(31, 12), moved))
    }

    @Test
    fun summary_readsNaturally() {
        assertEquals("Off", TaskReminders.summary(task(enabled = false)))
        assertEquals("09:00, on the day, 1 day before", TaskReminders.summary(task("0,1")))
        assertEquals("18:30, 3 days before, 1 week before", TaskReminders.summary(task("7,3", minutes = 18 * 60 + 30)))
    }

    private fun hourTask(hours: String, offsets: String = "") =
        Task(name = "t", dueDate = due, dueMinutes = 18 * 60, reminderEnabled = true, reminderOffsets = offsets, reminderHours = hours)

    @Test
    fun hourSteps_countBackFromTheDueMoment() {
        // due Oct 31 18:00: 24 h before = Oct 30 18:00, 6 h before = 12:00 on the day, 0 = 18:00
        val t = hourTask("24,6,0")
        assertEquals(at(30, 18), TaskReminders.next(at(29, 8), t))
        assertEquals(at(31, 12), TaskReminders.next(at(30, 19), t))
        assertEquals(at(31, 18), TaskReminders.next(at(31, 13), t))
        assertNull(TaskReminders.next(at(31, 19), t))
    }

    @Test
    fun hourSteps_mixWithDaySteps() {
        val t = hourTask("6", offsets = "0") // day step at 09:00 on the day, hour step at 12:00
        assertEquals(at(31, 9), TaskReminders.next(at(30, 12), t))
        assertEquals(at(31, 12), TaskReminders.next(at(31, 10), t))
    }

    @Test
    fun shouldNotify_forAnHourStepJustPassed_butNotForAnUnrelatedMoment() {
        val t = hourTask("6")
        assertEquals(true, TaskReminders.shouldNotify(LocalDateTime.of(2026, 10, 31, 12, 2), t))
        assertEquals(false, TaskReminders.shouldNotify(LocalDateTime.of(2026, 10, 31, 14, 0), t))
        assertEquals(false, TaskReminders.shouldNotify(at(30, 12), t))
    }

    @Test
    fun shouldNotify_stillHonoursDaySteps() {
        assertEquals(true, TaskReminders.shouldNotify(at(31, 9), task("0")))
        assertEquals(false, TaskReminders.shouldNotify(at(29, 9), task("0")))
    }

    @Test
    fun summary_mentionsHourSteps() {
        assertEquals("24 hours before, 6 hours before", TaskReminders.summary(hourTask("6,24")))
        assertEquals("09:00, on the day; 1 hour before", TaskReminders.summary(hourTask("1", offsets = "0")))
    }

    @Test
    fun labels() {
        assertEquals("On the day", TaskReminders.label(0))
        assertEquals("1 day before", TaskReminders.label(1))
        assertEquals("3 days before", TaskReminders.label(3))
        assertEquals("1 week before", TaskReminders.label(7))
        assertEquals("2 weeks before", TaskReminders.label(14))
    }
}
