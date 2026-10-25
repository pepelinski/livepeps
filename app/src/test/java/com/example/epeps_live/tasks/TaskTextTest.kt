package com.example.epeps_live.tasks

import com.example.epeps_live.tasks.data.IntervalUnit
import com.example.epeps_live.tasks.data.Task
import com.example.epeps_live.tasks.data.TaskKind
import com.example.epeps_live.tasks.domain.TaskText
import com.example.epeps_live.tasks.domain.Urgency
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale

class TaskTextTest {

    private val now = LocalDateTime.of(2026, 10, 25, 12, 0)
    private val en = Locale.ENGLISH

    private fun due(offsetMinutes: Long) = TaskText.due(now.plusMinutes(offsetMinutes), now, en)
    private fun sentence(offsetMinutes: Long) = TaskText.dueSentence(now.plusMinutes(offsetMinutes), now, en)
    private fun hours(h: Long) = h * 60

    // ---- short form: no "due in" ----

    @Test
    fun shortForm_underAnHourCountsMinutes() {
        assertEquals("now", due(0))
        assertEquals("25 min", due(25))
        assertEquals("59 min", due(59))
        assertEquals("overdue by 25 min", due(-25))
    }

    @Test
    fun shortForm_under72HoursCountsHours() {
        assertEquals("1 h", due(60))
        assertEquals("5 h", due(hours(5)))
        assertEquals("30 h", due(hours(30)))
        assertEquals("71 h", due(hours(72) - 1))
        assertEquals("overdue by 1 h", due(-60))
        assertEquals("overdue by 5 h", due(-hours(5)))
        assertEquals("overdue by 71 h", due(-(hours(72) - 1)))
    }

    @Test
    fun shortForm_hoursAreRoundedDown() {
        assertEquals("2 h", due(hours(2) + 59))
        assertEquals("overdue by 2 h", due(-(hours(2) + 59)))
    }

    @Test
    fun shortForm_exactly72HoursStillReadsAsHours() {
        // a task set to "72 hours" must not say "3 days" in the first minute
        assertEquals("72 h", due(hours(72)))
        assertEquals("72 h", due(hours(72) + 30))
        assertEquals("overdue by 72 h", due(-hours(72)))
    }

    @Test
    fun shortForm_beyond73HoursCountsDays() {
        assertEquals("3 days", due(hours(73)))
        assertEquals("5 days", due(hours(5 * 24)))
        assertEquals("13 days", due(hours(13 * 24)))
        assertEquals("overdue by 3 days", due(-hours(73)))
        assertEquals("overdue by 5 days", due(-hours(5 * 24)))
    }

    @Test
    fun shortForm_farFutureShowsTheDate() {
        assertEquals("8 Nov", due(hours(14 * 24)))
        assertEquals("25 Dec", due(hours(61 * 24)))
    }

    @Test
    fun shortForm_neverContainsDueIn() {
        listOf(0L, 25, hours(5), hours(72), hours(5 * 24), hours(30 * 24), -25, -hours(5)).forEach { offset ->
            val text = due(offset)
            assertEquals("\"$text\" should not start with \"due\"", false, text.startsWith("due"))
            assertEquals("\"$text\" should not contain \"due in\"", false, text.contains("due in"))
        }
    }

    // ---- sentence form for notifications ----

    @Test
    fun sentenceForm_keepsTheFullWording() {
        assertEquals("Due now", sentence(0))
        assertEquals("Due in 25 min", sentence(25))
        assertEquals("Due in 30 h", sentence(hours(30)))
        assertEquals("Due in 5 days", sentence(hours(5 * 24)))
        assertEquals("Due 8 Nov", sentence(hours(14 * 24)))
        assertEquals("Overdue by 5 h", sentence(-hours(5)))
        assertEquals("Overdue by 4 days", sentence(-hours(4 * 24)))
    }

    // ---- urgency, which decides the colour ----

    @Test
    fun urgency_greenAmberRed() {
        fun u(offsetMinutes: Long) = TaskText.urgency(now.plusMinutes(offsetMinutes), now)
        assertEquals(Urgency.OVERDUE, u(-1))
        assertEquals(Urgency.OVERDUE, u(-hours(5)))
        assertEquals(Urgency.SOON, u(0))                 // due right now is not overdue yet
        assertEquals(Urgency.SOON, u(hours(5)))
        assertEquals(Urgency.SOON, u(hours(24)))         // the last day counts
        assertEquals(Urgency.LATER, u(hours(24) + 1))
        assertEquals(Urgency.LATER, u(hours(72)))
        assertEquals(Urgency.LATER, u(hours(30 * 24)))
    }

    @Test
    fun urgency_aTaskDueEarlierTodayIsOverdue() {
        assertEquals(Urgency.OVERDUE, TaskText.urgency(LocalDateTime.of(2026, 10, 25, 9, 0), now))
    }

    // ---- how it repeats ----

    @Test
    fun scheduleText_weekly() {
        val weekly = Task(name = "t", kind = TaskKind.WEEKLY, weekday = 6, interval = 1, dueDate = LocalDate.of(2026, 10, 25))
        assertEquals("Every week on Saturday", TaskText.schedule(weekly, en))
        assertEquals("Every 2 weeks on Saturday", TaskText.schedule(weekly.copy(interval = 2), en))
    }

    @Test
    fun scheduleText_monthly() {
        val monthly = Task(name = "t", kind = TaskKind.MONTHLY, dayOfMonth = 1, interval = 1, dueDate = LocalDate.of(2026, 10, 25))
        assertEquals("Every month on the 1st", TaskText.schedule(monthly, en))
        assertEquals("Every 3 months on the 22nd", TaskText.schedule(monthly.copy(interval = 3, dayOfMonth = 22), en))
    }

    @Test
    fun scheduleText_afterLast_includingHours() {
        val task = Task(name = "t", kind = TaskKind.AFTER_LAST, interval = 30, unit = IntervalUnit.DAYS, dueDate = LocalDate.of(2026, 10, 25))
        assertEquals("30 days after last done", TaskText.schedule(task, en))
        assertEquals("1 week after last done", TaskText.schedule(task.copy(interval = 1, unit = IntervalUnit.WEEKS), en))
        assertEquals("2 months after last done", TaskText.schedule(task.copy(interval = 2, unit = IntervalUnit.MONTHS), en))
        assertEquals("72 hours after last done", TaskText.schedule(task.copy(interval = 72, unit = IntervalUnit.HOURS), en))
        assertEquals("1 hour after last done", TaskText.schedule(task.copy(interval = 1, unit = IntervalUnit.HOURS), en))
    }

    @Test
    fun ordinals() {
        val expected = mapOf(
            1 to "1st", 2 to "2nd", 3 to "3rd", 4 to "4th", 11 to "11th", 12 to "12th", 13 to "13th",
            21 to "21st", 22 to "22nd", 23 to "23rd", 31 to "31st",
        )
        expected.forEach { (n, text) -> assertEquals(text, TaskText.ordinal(n)) }
    }
}
