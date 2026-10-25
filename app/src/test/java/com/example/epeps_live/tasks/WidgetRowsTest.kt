package com.example.epeps_live.tasks

import com.example.epeps_live.tasks.data.Task
import com.example.epeps_live.tasks.domain.Urgency
import com.example.epeps_live.tasks.widget.WidgetRows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class WidgetRowsTest {

    private val now = LocalDateTime.of(2026, 10, 25, 12, 0)
    private val today = now.toLocalDate()

    /** Due [days] days from today at [hour]:00. */
    private fun task(id: Long, name: String, days: Long, hour: Int = 18, inWidget: Boolean = true) =
        Task(id = id, name = name, dueDate = today.plusDays(days), dueMinutes = hour * 60, showInWidget = inWidget)

    @Test
    fun noTasks_givesAnEmptyWidget() {
        val content = WidgetRows.build(emptyList(), now)
        assertTrue(content.rows.isEmpty())
        assertEquals(0, content.more)
    }

    @Test
    fun rowsAreSortedSoonestFirst_overdueOnTop() {
        val content = WidgetRows.build(listOf(task(1, "later", 9), task(2, "overdue", -3), task(3, "today", 0)), now)
        assertEquals(listOf("overdue", "today", "later"), content.rows.map { it.name })
    }

    @Test
    fun urgencyGivesTheColour_redAmberGreen() {
        val content = WidgetRows.build(
            listOf(task(1, "missed", -1), task(2, "tonight", 0, hour = 18), task(3, "next week", 7)),
            now,
        )
        assertEquals(listOf(Urgency.OVERDUE, Urgency.SOON, Urgency.LATER), content.rows.map { it.urgency })
    }

    @Test
    fun sameDayIsOrderedByTheTimeOfDay() {
        val content = WidgetRows.build(listOf(task(1, "evening", 0, hour = 20), task(2, "afternoon", 0, hour = 15)), now)
        assertEquals(listOf("afternoon", "evening"), content.rows.map { it.name })
    }

    @Test
    fun statusIsShortAndCountsHoursUnder72Hours() {
        val content = WidgetRows.build(
            listOf(task(1, "soon", 0, hour = 18), task(2, "tomorrow", 1, hour = 12), task(3, "far", 6, hour = 12)),
            now,
        )
        assertEquals(listOf("6 h", "24 h", "6 days"), content.rows.map { it.status })
    }

    @Test
    fun overdueByHours() {
        val content = WidgetRows.build(listOf(task(1, "missed", 0, hour = 9)), now)
        assertEquals("overdue by 3 h", content.rows.single().status)
        assertEquals(Urgency.OVERDUE, content.rows.single().urgency)
    }

    @Test
    fun tasksSwitchedOffForTheWidgetAreLeftOut_andNotCounted() {
        val tasks = listOf(task(1, "shown", 1), task(2, "hidden", 0, inWidget = false), task(3, "also shown", 2))
        val content = WidgetRows.build(tasks, now)
        assertEquals(listOf("shown", "also shown"), content.rows.map { it.name })
        assertEquals(0, content.more)
    }

    @Test
    fun onlyTheFirstFewAreShown_andTheRestAreCounted() {
        val tasks = (1..8).map { task(it.toLong(), "t$it", it.toLong()) }
        val content = WidgetRows.build(tasks, now)
        assertEquals(WidgetRows.MAX_ROWS, content.rows.size)
        assertEquals(3, content.more)
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L), content.rows.map { it.taskId })
    }

    @Test
    fun equalDueMomentsAreOrderedByName() {
        val content = WidgetRows.build(listOf(task(1, "Zebra", 2), task(2, "apple", 2)), now)
        assertEquals(listOf("apple", "Zebra"), content.rows.map { it.name })
    }

    @Test
    fun aBlankNameStillShowsSomething() {
        assertEquals("Task", WidgetRows.build(listOf(task(1, "", 1)), now).rows.single().name)
    }
}
