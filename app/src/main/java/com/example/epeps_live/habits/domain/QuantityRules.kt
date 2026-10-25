package com.example.epeps_live.habits.domain

import com.example.epeps_live.habits.data.HabitMode
import com.example.epeps_live.habits.data.Outcome
import java.time.LocalDate

/**
 * How an amount ("5 glasses") turns into the usual yes / no day, so streaks, score and review need no change.
 * A DO habit has an "at least" target, an AVOID habit an "at most" limit.
 *
 * While the day is still running a shortfall is not a miss yet: an "at least" day is a yes as soon as the target is
 * reached and otherwise undecided until midnight; an "at most" day is a no as soon as the limit is passed and otherwise
 * undecided. Once the day is over the amount decides: any logged amount that missed the target is a no. A day with
 * nothing logged stays unanswered, which counts as a yes like everywhere else.
 */
object QuantityRules {
    /** The outcome of [date], or null while it is undecided. [stored] is used when no amount was recorded. */
    fun effective(mode: HabitMode, target: Int, amount: Int?, stored: Outcome, date: LocalDate, today: LocalDate): Outcome? {
        if (amount == null) return stored
        val met = when (mode) {
            HabitMode.DO -> amount >= target
            HabitMode.AVOID -> amount <= target
        }
        if (date.isBefore(today)) return if (met) Outcome.SUCCESS else Outcome.FAILURE
        return when (mode) {
            HabitMode.DO -> if (met) Outcome.SUCCESS else null
            HabitMode.AVOID -> if (!met) Outcome.FAILURE else null
        }
    }

    /** The amount that stands for a plain yes or no on a quantity habit (calendar and review taps). */
    fun amountFor(mode: HabitMode, target: Int, outcome: Outcome): Int = when (mode) {
        HabitMode.DO -> if (outcome == Outcome.SUCCESS) target else 0
        HabitMode.AVOID -> if (outcome == Outcome.SUCCESS) 0 else target + 1
    }

    /** Whether [amount] is already enough to decide the day right now (target reached, or limit passed). */
    fun decided(mode: HabitMode, target: Int, amount: Int): Boolean = when (mode) {
        HabitMode.DO -> amount >= target
        HabitMode.AVOID -> amount > target
    }

    /** "5 / 8 glasses" or "2 / max 2 coffees". */
    fun progressText(mode: HabitMode, target: Int, unit: String, amount: Int): String {
        val limit = if (mode == HabitMode.AVOID) "max $target" else target.toString()
        return "$amount / $limit" + if (unit.isBlank()) "" else " ${unit.trim()}"
    }
}
