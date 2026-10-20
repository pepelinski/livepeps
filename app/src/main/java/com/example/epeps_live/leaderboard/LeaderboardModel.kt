package com.example.epeps_live.leaderboard

import kotlinx.coroutines.flow.Flow

/** One ranked line. [title] is what is being ranked, [detail] is optional small text under it. */
data class LeaderboardEntry(
    val title: String,
    val value: Int,
    val detail: String? = null,
)

/**
 * A ranking of one kind of thing in one unit, e.g. "Longest streaks" in days. Values are only ever
 * compared within a board, never across boards, so different functions can add their own
 * (workouts, total reps, ...) without having to share a unit.
 */
data class LeaderboardBoard(
    val id: String,
    /** The function it belongs to, shown as a caption, e.g. "Habits". */
    val category: String,
    val title: String,
    val unit: String,
    val entries: List<LeaderboardEntry>,
)

/**
 * Implemented once per function that wants to appear on the leaderboard. The screen knows nothing
 * about habits or sport; it shows whatever boards the registered sources produce.
 */
interface LeaderboardSource {
    val boards: Flow<List<LeaderboardBoard>>
}

object Ranking {
    /** Highest first. Equal values share a rank ("1, 1, 3"). */
    fun rank(entries: List<LeaderboardEntry>): List<Pair<Int, LeaderboardEntry>> {
        val sorted = entries.sortedWith(compareByDescending<LeaderboardEntry> { it.value }.thenBy { it.title })
        return sorted.map { entry -> (sorted.count { it.value > entry.value } + 1) to entry }
    }
}
