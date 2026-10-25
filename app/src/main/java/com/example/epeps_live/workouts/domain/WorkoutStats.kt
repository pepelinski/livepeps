package com.example.epeps_live.workouts.domain

import com.example.epeps_live.goals.domain.GoalStats
import com.example.epeps_live.score.ScoreRow
import com.example.epeps_live.workouts.data.WorkoutKind
import com.example.epeps_live.workouts.data.WorkoutLog
import java.time.LocalDate

/** What was done with one exercise over time. */
data class ExerciseTotal(val name: String, val times: Int, val reps: Int, val seconds: Int)

/** One line of the Recent view: one gambler exercise, one timer or jump rope workout, or one whole routine run. */
data class RecentEntry(
    val key: String,
    val date: LocalDate,
    val title: String,
    /** What it was: "Gambler", "Jump rope", "Interval timer", or "Routine, 6 exercises". */
    val subtitle: String,
    val reps: Int,
    val seconds: Int,
    /** The log lines this entry stands for (a routine run has one per exercise), so it can be deleted. */
    val lineIds: List<Long>,
)

/** The exercises of one category in the Per exercise view. */
data class CategoryTotals(val category: String, val exercises: List<ExerciseTotal>)

/** Everything together: sessions, and all reps and all time. */
data class GrandTotal(val sessions: Int, val reps: Int, val seconds: Int)

/** Counts, totals and the log for the Score and Sport screens. Pure, so it can be tested. */
object WorkoutStats {
    private val timedKinds = setOf(WorkoutKind.TIMER, WorkoutKind.JUMP_ROPE)

    private fun thisWeek(date: LocalDate, today: LocalDate) = GoalStats.weekStart(date) == GoalStats.weekStart(today)
    private fun thisMonth(date: LocalDate, today: LocalDate) = date.year == today.year && date.month == today.month

    /** The lines of one routine run share a session; every other line is a session of its own. */
    private fun sessionKey(entry: WorkoutLog): Pair<WorkoutKind, Long> =
        entry.kind to (if (entry.session != 0L) entry.session else -entry.id)

    fun sessionCount(log: List<WorkoutLog>): Int = log.map(::sessionKey).distinct().size

    /** One row per kind that has been done at least once, plus a total row when there is more than one kind: this week / this month / total. */
    fun countRows(log: List<WorkoutLog>, today: LocalDate): List<ScoreRow> {
        fun row(title: String, entries: List<WorkoutLog>): ScoreRow {
            fun sessions(list: List<WorkoutLog>) = sessionCount(list).toString()
            return ScoreRow(
                title,
                listOf(
                    sessions(entries.filter { thisWeek(it.date, today) }),
                    sessions(entries.filter { thisMonth(it.date, today) }),
                    sessions(entries),
                ),
            )
        }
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

    /** Newest first; lines of the same day keep the order they were logged in, most recent first. */
    fun newestFirst(log: List<WorkoutLog>): List<WorkoutLog> =
        log.sortedWith(compareByDescending<WorkoutLog> { it.date }.thenByDescending { it.id })

    /**
     * The Recent view: a routine run is one line named after the routine (its exercises are only broken out in the Per
     * exercise view); every other line stands for itself. Newest first.
     */
    fun recent(log: List<WorkoutLog>): List<RecentEntry> {
        val runs = log.filter { it.session != 0L }.groupBy { it.session to it.kind }.values.map { lines ->
            val first = lines.first()
            RecentEntry(
                key = "run-${first.session}-${first.kind.name}",
                date = first.date,
                title = first.routine.ifBlank { first.name },
                subtitle = if (lines.size == 1) "Routine, 1 exercise" else "Routine, ${lines.size} exercises",
                reps = lines.sumOf { it.reps },
                seconds = lines.sumOf { it.seconds },
                lineIds = lines.map { it.id },
            ) to lines.maxOf { it.id }
        }
        val singles = log.filter { it.session == 0L }.map {
            RecentEntry(
                key = "line-${it.id}", date = it.date, title = it.name.ifBlank { it.kind.label },
                subtitle = it.kind.label, reps = it.reps, seconds = it.seconds, lineIds = listOf(it.id),
            ) to it.id
        }
        return (runs + singles).sortedWith(compareByDescending<Pair<RecentEntry, Long>> { it.first.date }.thenByDescending { it.second }).map { it.first }
    }

    const val OTHER = "Other"

    /** The Per exercise view: the totals grouped by the exercise's category, alphabetical with Other last. */
    fun totalsByCategory(log: List<WorkoutLog>, categoryOf: (String) -> String?): List<CategoryTotals> =
        totalsPerExercise(log)
            .groupBy { categoryOf(it.name)?.trim()?.takeIf { c -> c.isNotEmpty() } ?: OTHER }
            .map { (category, exercises) -> CategoryTotals(category, exercises) }
            .sortedWith(compareBy<CategoryTotals> { it.category == OTHER }.thenBy { it.category.lowercase() })

    /** Per exercise (names compared ignoring case): how often, total reps and total time. Most done first. */
    fun totalsPerExercise(log: List<WorkoutLog>): List<ExerciseTotal> =
        log.groupBy { it.name.trim().lowercase() }
            .map { (_, entries) ->
                ExerciseTotal(
                    name = entries.maxBy { it.id }.name.trim().ifBlank { entries.first().kind.label },
                    times = entries.size,
                    reps = entries.sumOf { it.reps },
                    seconds = entries.sumOf { it.seconds },
                )
            }
            .sortedWith(compareByDescending<ExerciseTotal> { it.times }.thenBy { it.name.lowercase() })

    fun grandTotal(log: List<WorkoutLog>): GrandTotal =
        GrandTotal(sessionCount(log), log.sumOf { it.reps }, log.sumOf { it.seconds })

    /** "20 s", "45 min", "1 h 05 min". */
    fun duration(seconds: Int): String {
        if (seconds < 60) return "$seconds s"
        val minutes = seconds / 60
        return if (minutes < 60) "$minutes min" else "${minutes / 60} h %02d min".format(minutes % 60)
    }
}


