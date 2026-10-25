package com.example.epeps_live.exercises

import com.example.epeps_live.exercises.data.Exercise
import com.example.epeps_live.exercises.data.ExerciseKind
import com.example.epeps_live.exercises.domain.ExerciseFormat
import org.junit.Assert.assertEquals
import org.junit.Test

class ExercisesTest {

    private fun reps(min: Int, max: Int) = Exercise(name = "x", category = "c", kind = ExerciseKind.REPS, minValue = min, maxValue = max)
    private fun timed(min: Int, max: Int) = Exercise(name = "x", category = "c", kind = ExerciseKind.TIMED, minValue = min, maxValue = max)

    @Test
    fun amount_isWrittenPerKind() {
        assertEquals("12 reps", ExerciseFormat.amount(ExerciseKind.REPS, 12))
        assertEquals("1 rep", ExerciseFormat.amount(ExerciseKind.REPS, 1))
        assertEquals("0:45", ExerciseFormat.amount(ExerciseKind.TIMED, 45))
        assertEquals("1:30", ExerciseFormat.amount(ExerciseKind.TIMED, 90))
    }

    @Test
    fun range_showsMinAndMax_orOneValueWhenEqual() {
        assertEquals("8-15 reps", ExerciseFormat.range(reps(8, 15)))
        assertEquals("10 reps", ExerciseFormat.range(reps(10, 10)))
        assertEquals("0:30-1:00", ExerciseFormat.range(timed(30, 60)))
        assertEquals("0:45", ExerciseFormat.range(timed(45, 45)))
    }
}
