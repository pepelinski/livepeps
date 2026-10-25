package com.example.epeps_live.jumprope

import com.example.epeps_live.jumprope.domain.JumpRopeGambler
import com.example.epeps_live.jumprope.domain.JumpRopeRound
import com.example.epeps_live.jumprope.domain.JumpRopeSettings
import com.example.epeps_live.timer.domain.PhaseKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class JumpRopeGamblerTest {
    @Test
    fun spin_givesTheRequestedNumberOfRounds_withinTheRanges_inFiveSecondSteps() {
        val settings = JumpRopeSettings(rounds = 12, workMin = 20, workMax = 60, restMin = 10, restMax = 30)
        repeat(50) { seed ->
            val rounds = JumpRopeGambler.spin(settings, Random(seed))
            assertEquals(12, rounds.size)
            rounds.forEach {
                assertTrue(it.work in 20..60 && it.work % 5 == 0)
                assertTrue(it.rest in 10..30 && it.rest % 5 == 0)
            }
        }
    }

    @Test
    fun spin_reachesBothEndsOfTheRange() {
        val settings = JumpRopeSettings(rounds = 50, workMin = 20, workMax = 30, restMin = 0, restMax = 5)
        val rounds = (0 until 20).flatMap { JumpRopeGambler.spin(settings, Random(it)) }
        assertEquals(setOf(20, 25, 30), rounds.map { it.work }.toSet())
        assertEquals(setOf(0, 5), rounds.map { it.rest }.toSet())
    }

    @Test
    fun draw_acceptsAReversedRange_andARangeWithoutAMultiple() {
        assertTrue(JumpRopeGambler.draw(40, 20, Random(1)) in 20..40)
        assertEquals(31, JumpRopeGambler.draw(31, 33, Random(1)))
        assertEquals(30, JumpRopeGambler.draw(30, 30, Random(1)))
    }

    @Test
    fun spin_neverGivesZeroWorkTime() {
        val settings = JumpRopeSettings(rounds = 5, workMin = 0, workMax = 0)
        assertTrue(JumpRopeGambler.spin(settings, Random(3)).all { it.work >= 5 })
    }

    @Test
    fun plan_followsTheDrawnRounds_withNoRestAfterTheLast() {
        val settings = JumpRopeSettings(rounds = 3, getReady = 10)
        val rounds = listOf(JumpRopeRound(30, 10), JumpRopeRound(45, 20), JumpRopeRound(25, 15))
        val plan = JumpRopeGambler.plan(settings, rounds)
        assertEquals(
            listOf(PhaseKind.GET_READY, PhaseKind.WORK, PhaseKind.REST, PhaseKind.WORK, PhaseKind.REST, PhaseKind.WORK),
            plan.map { it.kind },
        )
        assertEquals(listOf(10, 30, 10, 45, 20, 25), plan.map { it.seconds })
        assertEquals(140, JumpRopeGambler.totalSeconds(settings, rounds))
    }

    @Test
    fun plan_skipsAZeroRest() {
        val settings = JumpRopeSettings(rounds = 2, getReady = 0)
        val plan = JumpRopeGambler.plan(settings, listOf(JumpRopeRound(30, 0), JumpRopeRound(30, 0)))
        assertEquals(listOf(PhaseKind.WORK, PhaseKind.WORK), plan.map { it.kind })
    }
}
