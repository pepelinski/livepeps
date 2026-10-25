package com.example.epeps_live.tasks.widget

import com.example.epeps_live.tasks.data.Task
import com.example.epeps_live.tasks.domain.TaskText
import com.example.epeps_live.tasks.domain.Urgency
import java.time.LocalDate

/** One line of the home-screen widget. */
data class WidgetRow(val taskId: Long, val name: String, val status: String, val urgency: Urgency)

/** What the widget shows: the first rows, and how many more tasks there are. */
data class WidgetContent(val rows: List<WidgetRow>, val more: Int)

/** Turns the tasks into widget rows. Plain code so it can be tested without a widget host. */
object WidgetRows {
    const val MAX_ROWS = 5

    /** Soonest due first (overdue on top), at most [maxRows] of them. */
    fun build(tasks: List<Task>, today: LocalDate, maxRows: Int = MAX_ROWS): WidgetContent {
        val sorted = tasks.sortedWith(compareBy<Task> { it.dueDate }.thenBy { it.name.lowercase() })
        val rows = sorted.take(maxRows).map {
            WidgetRow(
                taskId = it.id,
                name = it.name.ifBlank { "Task" },
                status = TaskText.due(it.dueDate, today),
                urgency = TaskText.urgency(it.dueDate, today),
            )
        }
        return WidgetContent(rows, more = (sorted.size - rows.size).coerceAtLeast(0))
    }
}
