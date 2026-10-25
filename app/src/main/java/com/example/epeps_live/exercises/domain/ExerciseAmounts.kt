package com.example.epeps_live.exercises.domain

import com.example.epeps_live.exercises.data.Exercise
import com.example.epeps_live.exercises.data.ExerciseKind
import kotlin.random.Random

/** Picking an amount from an exercise's min-max range. Timed amounts are kept to multiples of 5 seconds where possible. */
object ExerciseAmounts {
    private const val SECONDS_STEP = 5

    /** A sensible default when an exercise is added to a routine: the middle of its range. */
    fun middle(exercise: Exercise): Int {
        val mid = (exercise.minValue + exercise.maxValue) / 2
        return when (exercise.kind) {
            ExerciseKind.REPS -> mid
            ExerciseKind.TIMED -> (((mid + SECONDS_STEP / 2) / SECONDS_STEP) * SECONDS_STEP)
                .coerceIn(exercise.minValue, exercise.maxValue)
        }
    }

    /** What the gambler draws: any whole number of reps in range, or a round number of seconds in range. */
    fun random(exercise: Exercise, random: Random): Int {
        val range = exercise.minValue..exercise.maxValue
        return when (exercise.kind) {
            ExerciseKind.REPS -> random.nextInt(range.first, range.last + 1)
            ExerciseKind.TIMED -> {
                val round = range.filter { it % SECONDS_STEP == 0 }
                if (round.isEmpty()) random.nextInt(range.first, range.last + 1) else round.random(random)
            }
        }
    }
}
