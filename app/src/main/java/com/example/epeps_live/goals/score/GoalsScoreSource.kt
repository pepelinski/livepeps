package com.example.epeps_live.goals.score

import com.example.epeps_live.data.Today
import com.example.epeps_live.goals.data.GoalRepository
import com.example.epeps_live.goals.domain.GoalStats
import com.example.epeps_live.score.ScoreRow
import com.example.epeps_live.score.ScoreSource
import com.example.epeps_live.score.ScoreTable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The weekly goals on the Score screen: this week against the target, weeks in a row, and the best run. */
class GoalsScoreSource(repository: GoalRepository) : ScoreSource {
    override val tables: Flow<List<ScoreTable>> = repository.observeAll(Today.flow).map { items ->
        if (items.isEmpty()) emptyList()
        else listOf(
            ScoreTable(
                id = "goals.weekly",
                category = "Goals",
                title = "Weekly goals",
                columns = listOf("This week", "In a row", "Best"),
                rows = items.map { item ->
                    val best = GoalStats.bestStreak(item.goal.targetPerWeek, item.dates, item.goal.createdOn, Today.flow.value)
                    ScoreRow(
                        item.goal.name.ifBlank { "Weekly goal" },
                        listOf("${item.progress.done} / ${item.progress.target}", item.progress.weeksInARow.toString(), best.toString()),
                    )
                },
            ),
        )
    }
}
