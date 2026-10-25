package com.example.epeps_live.timer.domain

import com.example.epeps_live.util.formatTime
import org.junit.Assert.assertEquals
import org.junit.Test

class TimerPlanTest {

    private fun kinds(plan: List<Phase>) = plan.map { it.kind }

    @Test
    fun workRestRounds_noRestAfterTheLastRound() {
        val plan = TimerPlan.build(work = 30, rest = 10, rounds = 3, getReady = 0)
        assertEquals(
            listOf(PhaseKind.WORK, PhaseKind.REST, PhaseKind.WORK, PhaseKind.REST, PhaseKind.WORK),
            kinds(plan),
        )
        assertEquals(30 * 3 + 10 * 2, TimerPlan.totalSeconds(plan))
    }

    @Test
    fun getReadyComesFirstAndHasRoundZero() {
        val plan = TimerPlan.build(30, 10, 2, getReady = 5)
        assertEquals(PhaseKind.GET_READY, plan.first().kind)
        assertEquals(5, plan.first().seconds)
        assertEquals(0, plan.first().round)
    }

    @Test
    fun zeroGetReady_isOmitted() {
        assertEquals(PhaseKind.WORK, TimerPlan.build(30, 10, 2, 0).first().kind)
    }

    @Test
    fun zeroRest_skipsRestPhases() {
        val plan = TimerPlan.build(30, 0, 3, 0)
        assertEquals(listOf(PhaseKind.WORK, PhaseKind.WORK, PhaseKind.WORK), kinds(plan))
    }

    @Test
    fun singleRound_isJustOneWork() {
        val plan = TimerPlan.build(45, 10, 1, 0)
        assertEquals(listOf(PhaseKind.WORK), kinds(plan))
    }

    @Test
    fun roundsAreNumberedFromOne() {
        val plan = TimerPlan.build(30, 10, 3, 0)
        assertEquals(listOf(1, 1, 2, 2, 3), plan.map { it.round })
        assertEquals(setOf(3), plan.map { it.totalRounds }.toSet())
    }

    @Test
    fun overridesApplyToTheirRoundOnly() {
        val plan = TimerPlan.build(30, 10, 3, 0, mapOf(2 to RoundTimes(work = 60, rest = null)))
        // round 1: 30/10, round 2: 60/10, round 3: 30
        assertEquals(listOf(30, 10, 60, 10, 30), plan.map { it.seconds })
    }

    @Test
    fun restOverrideOnTheLastRoundIsIgnored() {
        val plan = TimerPlan.build(30, 10, 2, 0, mapOf(2 to RoundTimes(work = null, rest = 99)))
        assertEquals(listOf(30, 10, 30), plan.map { it.seconds })
    }

    @Test
    fun restOverrideOfZeroRemovesThatRest() {
        val plan = TimerPlan.build(30, 10, 3, 0, mapOf(1 to RoundTimes(work = null, rest = 0)))
        assertEquals(listOf(30, 30, 10, 30), plan.map { it.seconds })
    }

    @Test
    fun totalIncludesGetReady_andGrowsWithIt() {
        // 8 rounds of 30 s work, 7 rests of 10 s (none after the last round) = 310 s, plus the get-ready
        fun total(getReady: Int) = TimerPlan.totalSeconds(TimerPlan.build(30, 10, 8, getReady))
        assertEquals(310, total(0))
        assertEquals(315, total(5))
        assertEquals(320, total(10))
        assertEquals("5:15", formatTime(total(5)))
    }

    @Test
    fun totalIsTenSecondsBelowRoundsTimesWorkPlusRest_becauseTheLastRoundHasNoRest() {
        val rounds = 8
        val naive = rounds * (30 + 10)
        assertEquals(naive - 10, TimerPlan.totalSeconds(TimerPlan.build(30, 10, rounds, 0)))
    }

    @Test
    fun formatTime_showsMinutesAndSeconds() {
        assertEquals("0:05", formatTime(5))
        assertEquals("1:15", formatTime(75))
        assertEquals("10:00", formatTime(600))
        assertEquals("0:00", formatTime(-3))
    }
}
