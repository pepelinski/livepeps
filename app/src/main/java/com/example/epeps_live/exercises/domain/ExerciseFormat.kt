package com.example.epeps_live.exercises.domain

import com.example.epeps_live.exercises.data.Exercise
import com.example.epeps_live.exercises.data.ExerciseKind
import com.example.epeps_live.util.formatTime

/** How amounts are written everywhere: "12 reps" for repetitions, "0:45" for a duration. */
object ExerciseFormat {
    fun amount(kind: ExerciseKind, value: Int): String = when (kind) {
        ExerciseKind.REPS -> if (value == 1) "1 rep" else "$value reps"
        ExerciseKind.TIMED -> formatTime(value)
    }

    /** "8-15 reps" or "0:30-1:00"; a single value when min and max are equal. */
    fun range(exercise: Exercise): String {
        if (exercise.minValue == exercise.maxValue) return amount(exercise.kind, exercise.minValue)
        return when (exercise.kind) {
            ExerciseKind.REPS -> "${exercise.minValue}-${exercise.maxValue} reps"
            ExerciseKind.TIMED -> "${formatTime(exercise.minValue)}-${formatTime(exercise.maxValue)}"
        }
    }
}
