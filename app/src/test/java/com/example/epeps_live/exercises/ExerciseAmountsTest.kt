package com.example.epeps_live.exercises

import com.example.epeps_live.exercises.data.Exercise
import com.example.epeps_live.exercises.data.ExerciseKind
import com.example.epeps_live.exercises.domain.ExerciseAmounts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ExerciseAmountsTest {

    private fun reps(min: Int, max: Int) = Exercise(name = "x", category = "c", kind = ExerciseKind.REPS, minValue = min, maxValue = max)
    private fun timed(min: Int, max: Int) = Exercise(name = "x", category = "c", kind = ExerciseKind.TIMED, minValue = min, maxValue = max)

    @Test
    fun middle_ofRepsIsTheMidpoint() {
        assertEquals(12, ExerciseAmounts.middle(reps(8, 16)))
        assertEquals(10, ExerciseAmounts.middle(reps(10, 10)))
    }

    @Test
    fun middle_ofTimedIsARoundNumberOfSeconds() {
        assertEquals(45, ExerciseAmounts.middle(timed(30, 60)))
        assertEquals(60, ExerciseAmounts.middle(timed(30, 90)))
    }

    @Test
    fun middle_staysInsideANarrowRange() {
        val amount = ExerciseAmounts.middle(timed(31, 33))
        assertTrue(amount in 31..33)
    }

    @Test
    fun random_repsStayInRangeAndUseTheWholeRange() {
        val random = Random(42)
        val draws = List(500) { ExerciseAmounts.random(reps(5, 9), random) }
        assertTrue(draws.all { it in 5..9 })
        assertEquals((5..9).toSet(), draws.toSet())
    }

    @Test
    fun random_timedIsAMultipleOfFiveWhenPossible() {
        val random = Random(7)
        val draws = List(300) { ExerciseAmounts.random(timed(32, 58), random) }
        assertTrue(draws.all { it in 32..58 && it % 5 == 0 })
    }

    @Test
    fun random_timedWithNoRoundNumberInRangeStillWorks() {
        val random = Random(1)
        assertTrue(List(50) { ExerciseAmounts.random(timed(31, 33), random) }.all { it in 31..33 })
    }

    @Test
    fun random_isReproducibleWithTheSameSeed() {
        val a = List(20) { ExerciseAmounts.random(reps(1, 100), Random(5)) }
        assertEquals(1, a.toSet().size)
    }
}
