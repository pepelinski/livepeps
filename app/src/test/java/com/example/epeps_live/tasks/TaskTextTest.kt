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
    private fun hours(h: Long) = h * 60

    // ---- under an hour: minutes ----

    @Test
    fun dueText_underAnHourCountsMinutes() {
        assertEquals("due now", due(0))
        assertEquals("due in 25 min", due(25))
        assertEquals("due in 59 min", due(59))
        assertEquals("overdue by 25 min", due(-25))
    }

    // ---- under 72 hours: hours ----

    @Test
    fun dueText_under72HoursCountsHours() {
        assertEquals("due in 1 h", due(60))
        assertEquals("due in 5 h", due(hours(5)))
        assertEquals("due in 30 h", due(hours(30)))
        assertEquals("due in 71 h", due(hours(72) - 1))
        assertEquals("overdue by 1 h", due(-60))
        assertEquals("overdue by 5 h", due(-hours(5)))
        assertEquals("overdue by 71 h", due(-(hours(72) - 1)))
    }

    @Test
    fun dueText_exactly72HoursStillReadsAsHours() {
        // a task set to "72 hours" must not say "3 days" in the first minute
        assertEquals("due in 72 h", due(hours(72)))
        assertEquals("due in 72 h", due(hours(72) + 30))
        assertEquals("overdue by 72 h", due(-hours(72)))
    }

    @Test
    fun dueText_hoursAreRoundedDown() {
        assertEquals("due in 2 h", due(hours(2) + 59))
        assertEquals("overdue by 2 h", due(-(hours(2) + 59)))
    }

    // ---- from 72 hours on: days ----

    @Test
    fun dueText_beyond73HoursCountsDays() {
        assertEquals("due in 3 days", due(hours(73)))
        assertEquals("due in 5 days", due(hours(5 * 24)))
        assertEquals("due in 13 days", due(hours(13 * 24)))
        assertEquals("overdue by 3 days", due(-hours(73)))
        assertEquals("overdue by 5 days", due(-hours(5 * 24)))
    }

    @Test
    fun dueText_farFutureShowsTheDate() {
        assertEquals("due 8 Nov", due(hours(14 * 24)))
        assertEquals("due 25 Dec", due(hours(61 * 24)))
    }

    // ---- urgency ----

    @Test
    fun urgency_bands() {
        fun u(offsetMinutes: Long) = TaskText.urgency(now.plusMinutes(offsetMinutes), now)
        assertEquals(Urgency.OVERDUE, u(-1))
        assertEquals(Urgency.OVERDUE, u(-hours(5)))
        assertEquals(Urgency.TODAY, u(hours(5)))           // 17:00 the same day
        assertEquals(Urgency.SOON, u(hours(13)))           // tomorrow 01:00
        assertEquals(Urgency.SOON, u(hours(3 * 24)))
        assertEquals(Urgency.LATER, u(hours(4 * 24)))
    }

    @Test
    fun urgency_aTaskDueEarlierTodayIsOverdueNotToday() {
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
