package com.example.epeps_live.tasks.domain

import com.example.epeps_live.score.ScoreRow
import com.example.epeps_live.tasks.data.Task
import com.example.epeps_live.tasks.data.TaskCompletion
import java.time.LocalDate

/** The task score: how often each task was done, this month and in total, and how often it was done before it was overdue. */
object TaskStats {
    /** One row per task that was done at least once, by name. Values: this month, total, share done on time. */
    fun rows(tasks: List<Task>, completions: List<TaskCompletion>, today: LocalDate): List<ScoreRow> {
        val byTask = completions.groupBy { it.taskId }
        return tasks
            .sortedBy { it.name.lowercase() }
            .mapNotNull { task ->
                val done = byTask[task.id].orEmpty()
                if (done.isEmpty()) return@mapNotNull null
                val thisMonth = done.count { it.doneOn.year == today.year && it.doneOn.month == today.month }
                val onTime = done.count { !it.late }
                ScoreRow(task.name.ifBlank { "Task" }, listOf(thisMonth.toString(), done.size.toString(), "${onTime * 100 / done.size}%"))
            }
    }
}
