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

    /** "45 min", "1 h 05 min". */
    fun duration(seconds: Int): String {
        val minutes = seconds / 60
        return if (minutes < 60) "$minutes min" else "${minutes / 60} h %02d min".format(minutes % 60)
    }
}
