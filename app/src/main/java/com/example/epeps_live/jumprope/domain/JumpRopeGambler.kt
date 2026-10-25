package com.example.epeps_live.jumprope.domain

import com.example.epeps_live.timer.domain.Phase
import com.example.epeps_live.timer.domain.RoundTimes
import com.example.epeps_live.timer.domain.TimerPlan
import kotlin.random.Random

/** What the owner sets: how many rounds, and the range each round's work and rest time is drawn from (seconds). */
data class JumpRopeSettings(
    val rounds: Int = 8,
    val workMin: Int = 20,
    val workMax: Int = 60,
    val restMin: Int = 10,
    val restMax: Int = 30,
    val getReady: Int = 10,
) {
    companion object {
        const val STEP = 5
        const val MAX_ROUNDS = 50
        const val MAX_SECONDS = 600
    }
}

/** One drawn round. The rest after the last round is never used. */
data class JumpRopeRound(val work: Int, val rest: Int)

/** Draws a random jump-rope workout from the ranges, in whole multiples of 5 seconds. */
object JumpRopeGambler {
    fun spin(settings: JumpRopeSettings, random: Random = Random.Default): List<JumpRopeRound> =
        List(settings.rounds.coerceIn(1, JumpRopeSettings.MAX_ROUNDS)) {
            JumpRopeRound(
                work = draw(settings.workMin, settings.workMax, random).coerceAtLeast(JumpRopeSettings.STEP),
                rest = draw(settings.restMin, settings.restMax, random),
            )
        }

    /** A multiple of 5 within the range (either order); a range with no multiple inside it gives its lower end. */
    fun draw(a: Int, b: Int, random: Random): Int {
        val low = minOf(a, b).coerceAtLeast(0)
        val high = maxOf(a, b).coerceAtLeast(0)
        val first = (low + JumpRopeSettings.STEP - 1) / JumpRopeSettings.STEP
        val last = high / JumpRopeSettings.STEP
        if (first > last) return low
        return random.nextInt(first, last + 1) * JumpRopeSettings.STEP
    }

    /** The timer phases for a drawn workout, ready for the interval timer's engine. */
    fun plan(settings: JumpRopeSettings, rounds: List<JumpRopeRound>): List<Phase> =
        TimerPlan.build(
            work = rounds.first().work,
            rest = rounds.first().rest,
            rounds = rounds.size,
            getReady = settings.getReady,
            overrides = rounds.mapIndexed { index, r -> (index + 1) to RoundTimes(r.work, r.rest) }.toMap(),
        )

    /** Total seconds of the workout, get-ready included. */
    fun totalSeconds(settings: JumpRopeSettings, rounds: List<JumpRopeRound>): Int =
        TimerPlan.totalSeconds(plan(settings, rounds))
}
