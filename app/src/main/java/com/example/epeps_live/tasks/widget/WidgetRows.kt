package com.example.epeps_live.tasks.widget

import com.example.epeps_live.tasks.data.Task
import com.example.epeps_live.tasks.domain.TaskSchedule
import com.example.epeps_live.tasks.domain.TaskText
import com.example.epeps_live.tasks.domain.Urgency
import java.time.LocalDateTime

/** One line of the home-screen widget. */
data class WidgetRow(val taskId: Long, val name: String, val status: String, val urgency: Urgency, val colorIndex: Int = -1)

/** What the widget shows: the first rows, and how many more tasks there are. */
data class WidgetContent(val rows: List<WidgetRow>, val more: Int)

/** Turns the tasks into widget rows. Plain code so it can be tested without a widget host. */
object WidgetRows {
    const val MAX_ROWS = 5

    /**
     * Only tasks with "show on the widget" switched on, soonest due first (overdue on top), at most [maxRows] of them.
     * The status counts hours under 72 hours, like the rest of the app.
     */
    fun build(tasks: List<Task>, now: LocalDateTime, maxRows: Int = MAX_ROWS): WidgetContent {
        val sorted = tasks
            .filter { it.showInWidget }
            .sortedWith(compareBy<Task> { TaskSchedule.dueAt(it) }.thenBy { it.name.lowercase() })
        val rows = sorted.take(maxRows).map {
            val due = TaskSchedule.dueAt(it)
            WidgetRow(
                taskId = it.id,
                name = it.name.ifBlank { "Task" },
                status = TaskText.due(due, now),
                urgency = TaskText.urgency(due, now),
                colorIndex = it.colorIndex,
            )
        }
        return WidgetContent(rows, more = (sorted.size - rows.size).coerceAtLeast(0))
    }
}

