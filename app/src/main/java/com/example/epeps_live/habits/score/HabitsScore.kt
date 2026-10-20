package com.example.epeps_live.habits.score

import com.example.epeps_live.data.Today
import com.example.epeps_live.habits.data.HabitMode
import com.example.epeps_live.habits.data.HabitRepository
import com.example.epeps_live.habits.data.HabitWithStats
import com.example.epeps_live.score.ScoreRow
import com.example.epeps_live.score.ScoreSource
import com.example.epeps_live.score.ScoreTable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** What the habit tracker contributes to the score screen. Achieved (archived) habits stay in. */
class HabitsScoreSource(repository: HabitRepository) : ScoreSource {
    override val tables: Flow<List<ScoreTable>> = repository.observe(Today.flow).map(HabitsScore::tables)
}

object HabitsScore {
    private const val CATEGORY = "Habits"
    private val columns = listOf("Total", "Current", "Longest")

    /** One table per habit type, Do first. A type without habits gets no table. Achieved habits come last. */
    fun tables(items: List<HabitWithStats>): List<ScoreTable> =
        listOf(HabitMode.DO to "Do", HabitMode.AVOID to "Avoid").mapNotNull { (mode, title) ->
            val rows = items
                .filter { it.habit.mode == mode }
                .sortedBy { it.habit.archived }
                .map { item ->
                    ScoreRow(
                        title = if (item.habit.archived) "${item.habit.name} (achieved)" else item.habit.name,
                        values = listOf(item.stats.yesDays, item.stats.currentStreak, item.stats.bestStreak).map { it.toString() },
                    )
                }
            if (rows.isEmpty()) null
            else ScoreTable(id = "habits.${mode.name.lowercase()}", category = CATEGORY, title = title, columns = columns, rows = rows)
        }
}
