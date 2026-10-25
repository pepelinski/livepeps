package com.example.epeps_live.tasks

import com.example.epeps_live.tasks.data.Task
import com.example.epeps_live.tasks.domain.Urgency
import com.example.epeps_live.tasks.widget.WidgetRows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WidgetRowsTest {

    private val today = LocalDate.of(2026, 10, 25)

    private fun task(id: Long, name: String, dueInDays: Long) =
        Task(id = id, name = name, dueDate = today.plusDays(dueInDays))

    @Test
    fun noTasks_givesAnEmptyWidget() {
        val content = WidgetRows.build(emptyList(), today)
        assertTrue(content.rows.isEmpty())
        assertEquals(0, content.more)
    }

    @Test
    fun rowsAreSortedSoonestFirst_overdueOnTop() {
        val content = WidgetRows.build(listOf(task(1, "later", 9), task(2, "overdue", -3), task(3, "today", 0)), today)
        assertEquals(listOf("overdue", "today", "later"), content.rows.map { it.name })
        assertEquals(listOf(Urgency.OVERDUE, Urgency.TODAY, Urgency.LATER), content.rows.map { it.urgency })
    }

    @Test
    fun rowsCarryTheDueText() {
        val content = WidgetRows.build(listOf(task(1, "a", -2), task(2, "b", 1)), today)
        assertEquals(listOf("overdue by 2 days", "due tomorrow"), content.rows.map { it.status })
    }

    @Test
    fun onlyTheFirstFewAreShown_andTheRestAreCounted() {
        val tasks = (1..8).map { task(it.toLong(), "t$it", it.toLong()) }
        val content = WidgetRows.build(tasks, today)
        assertEquals(WidgetRows.MAX_ROWS, content.rows.size)
        assertEquals(3, content.more)
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L), content.rows.map { it.taskId })
    }

    @Test
    fun equalDueDatesAreOrderedByName() {
        val content = WidgetRows.build(listOf(task(1, "Zebra", 2), task(2, "apple", 2)), today)
        assertEquals(listOf("apple", "Zebra"), content.rows.map { it.name })
    }

    @Test
    fun aBlankNameStillShowsSomething() {
        assertEquals("Task", WidgetRows.build(listOf(task(1, "  ", 1).copy(name = "")), today).rows.single().name)
    }
}
