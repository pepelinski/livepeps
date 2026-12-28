package com.example.epeps_live.tasks

import com.example.epeps_live.tasks.data.Task
import com.example.epeps_live.tasks.data.TaskCompletion
import com.example.epeps_live.tasks.domain.TaskStats
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class TaskStatsTest {
    private val today = LocalDate.of(2026, 12, 28)

    private fun task(id: Long, name: String) = Task(id = id, name = name, dueDate = today)
    private fun done(taskId: Long, date: LocalDate, late: Boolean = false) = TaskCompletion(taskId = taskId, doneOn = date, late = late)

    @Test
    fun rowsCountThisMonthTotalAndOnTime() {
        val tasks = listOf(task(1, "run"), task(2, "Bins"))
        val completions = listOf(
            done(1, today), done(1, today.minusDays(3), late = true), done(1, today.minusMonths(1)), done(1, today.minusMonths(2), late = true),
            done(2, today),
        )
        val rows = TaskStats.rows(tasks, completions, today).associate { it.title to it.values }
        assertEquals(listOf("2", "4", "50%"), rows["run"])
        assertEquals(listOf("1", "1", "100%"), rows["Bins"])
    }

    @Test
    fun tasksNeverDoneAreLeftOut_andRowsAreByName() {
        val tasks = listOf(task(1, "zebra"), task(2, "Apple"), task(3, "never"))
        val rows = TaskStats.rows(tasks, listOf(done(1, today), done(2, today)), today)
        assertEquals(listOf("Apple", "zebra"), rows.map { it.title })
    }

    @Test
    fun noCompletionsGivesNoRows() {
        assertEquals(emptyList<Any>(), TaskStats.rows(listOf(task(1, "run")), emptyList(), today))
    }
}
