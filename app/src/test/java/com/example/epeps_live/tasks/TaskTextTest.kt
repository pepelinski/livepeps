package com.example.epeps_live.tasks

import com.example.epeps_live.tasks.data.IntervalUnit
import com.example.epeps_live.tasks.data.Task
import com.example.epeps_live.tasks.data.TaskKind
import com.example.epeps_live.tasks.domain.TaskText
import com.example.epeps_live.tasks.domain.Urgency
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class TaskTextTest {

    private val today = LocalDate.of(2026, 10, 25)
    private val en = Locale.ENGLISH

    private fun due(offsetDays: Long) = TaskText.due(today.plusDays(offsetDays), today, en)

    @Test
    fun dueText_overdue() {
        assertEquals("overdue by 5 days", due(-5))
        assertEquals("overdue by 2 days", due(-2))
        assertEquals("overdue by 1 day", due(-1))
    }

    @Test
    fun dueText_nearFuture() {
        assertEquals("due today", due(0))
        assertEquals("due tomorrow", due(1))
        assertEquals("due in 5 days", due(5))
        assertEquals("due in 13 days", due(13))
    }

    @Test
    fun dueText_farFutureShowsTheDate() {
        assertEquals("due 8 Nov", due(14))
        assertEquals("due 25 Dec", due(61))
    }

    @Test
    fun urgency_bands() {
        fun u(offset: Long) = TaskText.urgency(today.plusDays(offset), today)
        assertEquals(Urgency.OVERDUE, u(-1))
        assertEquals(Urgency.TODAY, u(0))
        assertEquals(Urgency.SOON, u(1))
        assertEquals(Urgency.SOON, u(3))
        assertEquals(Urgency.LATER, u(4))
    }

    @Test
    fun scheduleText_weekly() {
        val weekly = Task(name = "t", kind = TaskKind.WEEKLY, weekday = 6, interval = 1, dueDate = today)
        assertEquals("Every week on Saturday", TaskText.schedule(weekly, en))
        assertEquals("Every 2 weeks on Saturday", TaskText.schedule(weekly.copy(interval = 2), en))
    }

    @Test
    fun scheduleText_monthly() {
        val monthly = Task(name = "t", kind = TaskKind.MONTHLY, dayOfMonth = 1, interval = 1, dueDate = today)
        assertEquals("Every month on the 1st", TaskText.schedule(monthly, en))
        assertEquals("Every 3 months on the 22nd", TaskText.schedule(monthly.copy(interval = 3, dayOfMonth = 22), en))
    }

    @Test
    fun scheduleText_afterLast() {
        val task = Task(name = "t", kind = TaskKind.AFTER_LAST, interval = 30, unit = IntervalUnit.DAYS, dueDate = today)
        assertEquals("30 days after last done", TaskText.schedule(task, en))
        assertEquals("1 week after last done", TaskText.schedule(task.copy(interval = 1, unit = IntervalUnit.WEEKS), en))
        assertEquals("2 months after last done", TaskText.schedule(task.copy(interval = 2, unit = IntervalUnit.MONTHS), en))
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
