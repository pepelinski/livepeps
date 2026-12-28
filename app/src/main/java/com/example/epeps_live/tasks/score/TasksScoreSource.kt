package com.example.epeps_live.tasks.score

import com.example.epeps_live.data.Today
import com.example.epeps_live.score.ScoreSource
import com.example.epeps_live.score.ScoreTable
import com.example.epeps_live.tasks.data.TaskRepository
import com.example.epeps_live.tasks.domain.TaskStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** The recurring tasks on the Score screen. Empty until a task has been marked done. */
class TasksScoreSource(repository: TaskRepository) : ScoreSource {
    override val tables: Flow<List<ScoreTable>> = combine(repository.observeAll(), repository.observeCompletions(), Today.flow) { tasks, completions, today ->
        val rows = TaskStats.rows(tasks, completions, today)
        if (rows.isEmpty()) emptyList()
        else listOf(ScoreTable("tasks.done", "Tasks", "Done", listOf("Month", "Total", "On time"), rows))
    }
}
