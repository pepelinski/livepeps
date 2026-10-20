package com.example.epeps_live.habits.domain

import com.example.epeps_live.habits.data.Outcome
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** A run of consecutive good days. [running] is true for the one that is still ongoing. */
data class StreakRun(
    val start: LocalDate,
    val end: LocalDate,
    val length: Int,
    val running: Boolean,
)

data class HabitStats(
    /** First counted day: the habit's start, or its earliest answer if that is older. */
    val startDate: LocalDate,
    val currentStreak: Int,
    val bestStreak: Int,
    /** Days counted as yes: answered yes plus unanswered days. Everything except the "no" days. */
    val yesDays: Int,
    /** Days explicitly answered no. */
    val noDays: Int,
    /** Days from the start of the habit up to yesterday with no answer. */
    val unansweredDays: Int,
    val runs: List<StreakRun>,
)

/**
 * One rule for every habit, DO and AVOID alike: only an explicit "no" ends a streak, and a day with no
 * answer counts as a yes. A streak is therefore the number of calendar days since the last "no".
 *
 * Today only counts once it is answered yes, so the counter never claims a day that is not over yet.
 * Streaks are always computed from the answers, never stored, so editing history stays consistent.
 */
object StreakCalculator {

    fun calculate(
        startDate: LocalDate,
        outcomes: Map<LocalDate, Outcome>,
        today: LocalDate,
    ): HabitStats {
        val known = outcomes.filterKeys { !it.isAfter(today) }.toSortedMap()
        val first = effectiveStart(known.keys, startDate)
        val runs = runs(known, first, today)
        val answeredBeforeToday = known.keys.count { it.isBefore(today) }
        val daysBeforeToday = ChronoUnit.DAYS.between(first, today).toInt()
        return HabitStats(
            startDate = first,
            currentStreak = runs.last().length,
            bestStreak = runs.maxOf { it.length },
            yesDays = runs.sumOf { it.length },
            noDays = known.values.count { it == Outcome.FAILURE },
            unansweredDays = (daysBeforeToday - answeredBeforeToday).coerceAtLeast(0),
            runs = runs,
        )
    }

    /** Always ends with the running run, which may have length 0. */
    private fun runs(known: Map<LocalDate, Outcome>, first: LocalDate, today: LocalDate): List<StreakRun> {
        val runs = mutableListOf<StreakRun>()
        var start = first
        for ((date, outcome) in known) {
            if (outcome != Outcome.FAILURE) continue
            val length = ChronoUnit.DAYS.between(start, date).toInt()
            if (length > 0) runs += StreakRun(start, date.minusDays(1), length, running = false)
            start = date.plusDays(1)
        }
        val end = if (known[today] == Outcome.SUCCESS) today else today.minusDays(1)
        val length = (ChronoUnit.DAYS.between(start, end) + 1).toInt().coerceAtLeast(0)
        runs += StreakRun(start, end, length, running = true)
        return runs
    }

    /** Earlier of the habit's start and its earliest answer, so back-filled days are not lost. */
    fun effectiveStart(answered: Collection<LocalDate>, startDate: LocalDate): LocalDate {
        val earliest = answered.minOrNull() ?: return startDate
        return if (earliest.isBefore(startDate)) earliest else startDate
    }
}
