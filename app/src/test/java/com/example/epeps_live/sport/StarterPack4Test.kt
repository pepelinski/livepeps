package com.example.epeps_live.sport

import com.example.epeps_live.sport.data.StarterContent
import com.example.epeps_live.sport.data.StarterRoutine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StarterPack4Test {
    private val pack = StarterContent.packs.single { it.version == 4 }
    private fun routine(name: String): StarterRoutine = pack.routines.single { it.name == name }

    /** Work plus the rests between steps (none after the last one). */
    private fun seconds(r: StarterRoutine) = r.steps.sumOf { it.amount } + r.steps.dropLast(1).sumOf { it.restAfter }

    @Test
    fun jumpRopeRoutinesLastExactlyTenFifteenAndTwentyMinutes() {
        assertEquals(10 * 60, seconds(routine("Jump rope, 10 min")))
        assertEquals(15 * 60, seconds(routine("Jump rope, 15 min")))
        assertEquals(20 * 60, seconds(routine("Jump rope, 20 min build-up")))
    }

    @Test
    fun coreRoutinesLastExactlyTenFifteenAndThirtyMinutes() {
        assertEquals(10 * 60, seconds(routine("Runner core, 10 min")))
        assertEquals(15 * 60, seconds(routine("Runner core, 15 min")))
        assertEquals(30 * 60, seconds(routine("Runner core, 30 min")))
    }

    @Test
    fun theTenMinuteJumpRopeIsFiftySecondsOnFifteenOff() {
        val steps = routine("Jump rope, 10 min").steps.filter { it.name == "Skipping rope" }
        assertEquals(9, steps.size)
        assertTrue(steps.all { it.amount == 50 })
        assertTrue(steps.dropLast(1).all { it.restAfter == 15 })
    }

    @Test
    fun theTwentyMinuteJumpRopeBuildsUpAndThenGetsShorter() {
        val work = routine("Jump rope, 20 min build-up").steps.filter { it.name == "Skipping rope" }.drop(1).map { it.amount }
        val peak = work.indexOf(work.max())
        assertTrue("it builds up before the peak", work.take(peak).zipWithNext().all { (a, b) -> a <= b })
        assertEquals("the last intervals are the shortest", work.min(), work.last())
        assertTrue(work.takeLast(5).all { it <= 30 })
    }

    @Test
    fun theTenMinuteCoreRoutineHasNoRepeats() {
        val names = routine("Runner core, 10 min").steps.map { it.name }
        assertEquals(names.size, names.toSet().size)
    }

    @Test
    fun thesePacksRoutinesRunByThemselvesAndAreFiledUnderTheirCategories() {
        assertTrue(pack.routines.all { it.autoRun })
        assertEquals(setOf("Jump rope", "Core"), pack.routines.map { it.category }.toSet())
    }

    @Test
    fun everyDescriptionNamesAnExerciseThatExists_andIsShort() {
        val library = StarterContent.packs.flatMap { it.exercises }.map { it.name }.toSet()
        pack.describe.forEach { (name, text) ->
            assertTrue("unknown exercise: $name", name in library)
            assertTrue("too long (${text.length}): $name", text.length <= 130)
            assertFalse("ends without full stop: $name", text.isBlank() || !text.endsWith("."))
        }
    }

    @Test
    fun theNewExercisesHaveDescriptions_andTheNonObviousOldOnesToo() {
        pack.exercises.forEach { assertTrue(it.name, it.description.isNotBlank() && it.description.length <= 130) }
        listOf("Bird dog", "Dead bug", "Hollow hold", "Thread the needle (both sides)", "Pigeon pose").forEach {
            assertTrue(it, it in pack.describe)
        }
    }
}
