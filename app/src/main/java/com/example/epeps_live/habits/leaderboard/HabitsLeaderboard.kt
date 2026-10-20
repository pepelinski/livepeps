package com.example.epeps_live.habits.leaderboard

import com.example.epeps_live.data.Today
import com.example.epeps_live.habits.data.HabitRepository
import com.example.epeps_live.habits.data.HabitWithStats
import com.example.epeps_live.leaderboard.LeaderboardBoard
import com.example.epeps_live.leaderboard.LeaderboardEntry
import com.example.epeps_live.leaderboard.LeaderboardSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** What the habit tracker contributes to the leaderboard. Achieved (archived) habits stay in. */
class HabitsLeaderboardSource(repository: HabitRepository) : LeaderboardSource {
    override val boards: Flow<List<LeaderboardBoard>> =
        repository.observe(Today.flow).map(HabitsLeaderboard::boards)
}

object HabitsLeaderboard {
    private const val CATEGORY = "Habits"
    private const val MAX_STREAKS = 25
    private val dateFormat: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

    fun boards(items: List<HabitWithStats>): List<LeaderboardBoard> = listOf(
        LeaderboardBoard(
            id = "habits.longest",
            category = CATEGORY,
            title = "Longest streaks",
            unit = "days",
            entries = longestStreaks(items),
        ),
        LeaderboardBoard(
            id = "habits.current",
            category = CATEGORY,
            title = "Current streaks",
            unit = "days",
            entries = items.map { LeaderboardEntry(it.habit.name, it.stats.currentStreak, achievedNote(it)) },
        ),
        LeaderboardBoard(
            id = "habits.total",
            category = CATEGORY,
            title = "Total days",
            unit = "days",
            entries = items.map { LeaderboardEntry(it.habit.name, it.stats.yesDays, achievedNote(it)) },
        ),
    )

    /** Every streak that ever happened, finished or running, across all habits. */
    private fun longestStreaks(items: List<HabitWithStats>): List<LeaderboardEntry> =
        items.flatMap { item ->
            item.stats.runs.filter { it.length > 0 }.map { run ->
                val range = if (run.start == run.end) {
                    run.start.format(dateFormat)
                } else {
                    "${run.start.format(dateFormat)} - ${run.end.format(dateFormat)}"
                }
                val state = when {
                    !run.running -> ""
                    item.habit.archived -> " (achieved)"
                    else -> " (running)"
                }
                LeaderboardEntry(item.habit.name, run.length, range + state)
            }
        }.sortedByDescending { it.value }.take(MAX_STREAKS)

    private fun achievedNote(item: HabitWithStats): String? = if (item.habit.archived) "Goal achieved" else null
}
