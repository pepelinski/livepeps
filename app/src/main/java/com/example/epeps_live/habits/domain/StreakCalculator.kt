package com.example.epeps_live.habits.domain

import com.example.epeps_live.habits.data.HabitMode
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
    val currentStreak: Int,
    val bestStreak: Int,
    val totalSuccess: Int,
    val totalFailure: Int,
    /** Days from the start of the habit up to yesterday with no answer. */
    val unansweredDays: Int,
    val runs: List<StreakRun>,
)

/**
 * Streaks are always computed from the answers, never stored, so editing history stays consistent.
 *
 * Unanswered days never break a streak.
 * - DO habits: a run is the number of SUCCESS days between two FAILURE days. Unanswered days are
 *   skipped and do not count.
 * - AVOID habits ("days without"): a run is the number of calendar days between two FAILURE days.
 *   Unanswered days count as clean. Today only counts once it is answered SUCCESS, so the counter
 *   never claims a day that is not over yet.
 */
object StreakCalculator {

    fun calculate(
        mode: HabitMode,
        startDate: LocalDate,
        outcomes: Map<LocalDate, Outcome>,
        today: LocalDate,
    ): HabitStats {
        val known = outcomes.filterKeys { !it.isAfter(today) }.toSortedMap()
        val runs = when (mode) {
            HabitMode.DO -> doRuns(known, today)
            HabitMode.AVOID -> avoidRuns(known, startDate, today)
        }
        val answeredBeforeToday = known.keys.count { it.isBefore(today) }
        val daysBeforeToday = ChronoUnit.DAYS.between(effectiveStart(known, startDate), today).toInt()
        return HabitStats(
            currentStreak = runs.lastOrNull()?.takeIf { it.running }?.length ?: 0,
            bestStreak = runs.maxOfOrNull { it.length } ?: 0,
            totalSuccess = known.values.count { it == Outcome.SUCCESS },
            totalFailure = known.values.count { it == Outcome.FAILURE },
            unansweredDays = (daysBeforeToday - answeredBeforeToday).coerceAtLeast(0),
            runs = runs,
        )
    }

    private fun doRuns(known: Map<LocalDate, Outcome>, today: LocalDate): List<StreakRun> {
        val runs = mutableListOf<StreakRun>()
        var count = 0
        var first: LocalDate? = null
        var last: LocalDate? = null
        for ((date, outcome) in known) {
            if (outcome == Outcome.SUCCESS) {
                if (first == null) first = date
                last = date
                count++
            } else {
                if (count > 0) runs += StreakRun(first!!, last!!, count, running = false)
                count = 0
                first = null
                last = null
            }
        }
        runs += StreakRun(first ?: today, last ?: today, count, running = true)
        return runs
    }

    private fun avoidRuns(
        known: Map<LocalDate, Outcome>,
        startDate: LocalDate,
        today: LocalDate,
    ): List<StreakRun> {
        val runs = mutableListOf<StreakRun>()
        var start = effectiveStart(known, startDate)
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
    private fun effectiveStart(known: Map<LocalDate, Outcome>, startDate: LocalDate): LocalDate {
        val earliest = known.keys.minOrNull() ?: return startDate
        return if (earliest.isBefore(startDate)) earliest else startDate
    }
}
