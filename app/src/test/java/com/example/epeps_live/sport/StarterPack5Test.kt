package com.example.epeps_live.sport

import com.example.epeps_live.exercises.data.ExerciseKind
import com.example.epeps_live.sport.data.StarterContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StarterPack5Test {
    private val pack = StarterContent.packs.single { it.version == 5 }
    private val library = StarterContent.packs.flatMap { it.exercises }.associateBy { it.name }

    @Test
    fun benRunsCoreIsTwentyFourMovesOfFortyFiveOnFifteenOff() {
        val steps = pack.routines.single { it.name == "Ben runs core" }.steps
        assertEquals(24, steps.size)
        assertTrue(steps.all { it.amount == 45 })
        assertTrue(steps.dropLast(1).all { it.restAfter == 15 })
        assertEquals(0, steps.last().restAfter)
    }

    @Test
    fun phillyCoreIsWarmUpTwoRoundsOfSixAtFortyTwentyAndCoolDown() {
        val steps = pack.routines.single { it.name == "Philly core" }.steps
        val rounds = steps.filter { it.amount == 40 }
        assertEquals(12, rounds.size)
        assertTrue(rounds.all { it.restAfter == 20 })
        assertEquals(rounds.take(6).map { it.name }, rounds.drop(6).map { it.name })
        assertEquals(setOf("90/90 hip switches", "Cat-cow", "Plank walk-outs"), steps.take(3).map { it.name }.toSet())
    }

    @Test
    fun everyStepOfTheseRoutinesIsATimedExerciseThatExists() {
        pack.routines.forEach { r ->
            assertTrue(r.autoRun)
            r.steps.forEach {
                val e = library[it.name]
                assertTrue("${r.name}: unknown ${it.name}", e != null)
                assertEquals("${r.name}: ${it.name} must be timed", ExerciseKind.TIMED, e!!.kind)
            }
        }
    }

    @Test
    fun thePreviousRunnerCoreRoutinesAreRetiredAndNoLongerShipped() {
        val shipped = StarterContent.packs.filter { it.version <= 4 }.flatMap { it.routines }.map { it.name }
        assertTrue(pack.retire.none { it in shipped.filterNot { n -> n.startsWith("Runner core") } })
        assertTrue(shipped.none { it.startsWith("Runner core") })
        assertEquals(3, pack.retire.size)
    }
}
