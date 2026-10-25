package com.example.epeps_live.workouts.domain

import com.example.epeps_live.goals.domain.GoalStats
import com.example.epeps_live.score.ScoreRow
import com.example.epeps_live.workouts.data.WorkoutKind
import com.example.epeps_live.workouts.data.WorkoutLog
import java.time.LocalDate

/** Counts and times of finished sessions for the Score screen. Pure, so it can be tested. */
object WorkoutStats {
    private val timedKinds = setOf(WorkoutKind.TIMER, WorkoutKind.JUMP_ROPE)

    private fun thisWeek(date: LocalDate, today: LocalDate) = GoalStats.weekStart(date) == GoalStats.weekStart(today)
    private fun thisMonth(date: LocalDate, today: LocalDate) = date.year == today.year && date.month == today.month

    /** One row per kind that has been done at least once, plus a total row when there is more than one kind: this week / this month / total. */
    fun countRows(log: List<WorkoutLog>, today: LocalDate): List<ScoreRow> {
        fun row(title: String, entries: List<WorkoutLog>) = ScoreRow(
            title,
            listOf(
                entries.count { thisWeek(it.date, today) }.toString(),
                entries.count { thisMonth(it.date, today) }.toString(),
                entries.size.toString(),
            ),
        )
        val perKind = WorkoutKind.entries.mapNotNull { kind -> log.filter { it.kind == kind }.takeIf { it.isNotEmpty() }?.let { row(kind.label, it) } }
        return if (perKind.size > 1) listOf(row("All sport", log)) + perKind else perKind
    }

    /** Time of the sessions whose length is known (timer and jump rope): this week / this month / total. */
    fun timeRows(log: List<WorkoutLog>, today: LocalDate): List<ScoreRow> {
        val timed = log.filter { it.kind in timedKinds }
        if (timed.isEmpty()) return emptyList()
        fun sum(entries: List<WorkoutLog>) = duration(entries.sumOf { it.seconds })
        return listOf(
            ScoreRow(
                "Interval and jump rope",
                listOf(
                    sum(timed.filter { thisWeek(it.date, today) }),
                    sum(timed.filter { thisMonth(it.date, today) }),
                    sum(timed),
                ),
            ),
        )
    }

    const val LOG_LIMIT = 20

    private val dateFormat = java.time.format.DateTimeFormatter.ofPattern("EEE d MMM", java.util.Locale.ENGLISH)

    /**
     * The newest [LOG_LIMIT] sessions, one row each (what it was, the date and the planned time where known), then a
     * Total row that covers every session ever logged, not just the ones shown.
     */
    fun logRows(log: List<WorkoutLog>): List<ScoreRow> {
        if (log.isEmpty()) return emptyList()
        val shown = log.sortedWith(compareByDescending<WorkoutLog> { it.date }.thenByDescending { it.id }).take(LOG_LIMIT)
        val rows = shown.map { entry ->
            val title = when (entry.kind) {
                WorkoutKind.ROUTINE -> "Routine: " + entry.name.ifBlank { "unnamed" }
                WorkoutKind.GAMBLER -> "Gambler: " + entry.name.ifBlank { "unnamed" }
                else -> entry.name.ifBlank { entry.kind.label }
            }
            ScoreRow(title, listOf(entry.date.format(dateFormat), if (entry.seconds > 0) duration(entry.seconds) else "-"))
        }
        val totalSeconds = log.sumOf { it.seconds }
        val label = if (log.size == 1) "Total (1 session)" else "Total (${log.size} sessions)"
        return rows + ScoreRow(label, listOf("", if (totalSeconds > 0) duration(totalSeconds) else "-"))
    }

    /** "45 min", "1 h 05 min". */
    fun duration(seconds: Int): String {
        val minutes = seconds / 60
        return if (minutes < 60) "$minutes min" else "${minutes / 60} h %02d min".format(minutes % 60)
    }
}

