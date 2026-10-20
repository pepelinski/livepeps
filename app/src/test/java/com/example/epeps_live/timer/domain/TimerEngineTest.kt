package com.example.epeps_live.timer.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerEngineTest {

    private fun phase(kind: PhaseKind, seconds: Int, round: Int = 1) = Phase(kind, seconds, round, 2)

    /** work 10, rest 5, work 10 */
    private fun engine() = TimerEngine(
        listOf(phase(PhaseKind.WORK, 10), phase(PhaseKind.REST, 5), phase(PhaseKind.WORK, 10, 2)),
    )

    private fun TimerEngine.run(seconds: Int): List<TimerEvent> {
        val events = mutableListOf<TimerEvent>()
        repeat(seconds * 10) { events += tick(100) }
        return events
    }

    @Test
    fun begin_announcesTheFirstPhase() {
        val events = engine().begin()
        assertEquals(1, events.size)
        assertTrue(events.single() is TimerEvent.PhaseStarted)
    }

    @Test
    fun countsDownAndShowsWholeSecondsRoundedUp() {
        val e = engine()
        e.tick(1_500)
        assertEquals(9, e.remainingSeconds) // 8.5 s left shows 9
        assertEquals(10, engine().remainingSeconds)
    }

    @Test
    fun movesToTheNextPhaseWhenTimeIsUp() {
        val e = engine()
        val events = e.tick(10_000)
        assertEquals(1, e.phaseIndex)
        assertEquals(PhaseKind.REST, e.phase.kind)
        assertEquals(5, e.remainingSeconds)
        assertTrue(events.any { it is TimerEvent.PhaseStarted && it.index == 1 })
    }

    @Test
    fun countdownBeepsForTheLastThreeSeconds() {
        val e = engine()
        e.tick(6_900) // 3.1 s left, no beep yet
        val beeps = e.run(4).filterIsInstance<TimerEvent.Countdown>().map { it.secondsLeft }
        assertEquals(listOf(3, 2, 1), beeps)
    }

    @Test
    fun noCountdownInPhasesShorterThanFourSeconds() {
        val e = TimerEngine(listOf(phase(PhaseKind.WORK, 3), phase(PhaseKind.WORK, 3, 2)))
        val events = e.run(3)
        assertTrue(events.none { it is TimerEvent.Countdown })
    }

    @Test
    fun finishesAfterTheLastPhase() {
        val e = engine()
        val events = e.tick(25_000)
        assertTrue(e.finished)
        assertTrue(events.last() is TimerEvent.Finished)
        assertEquals(0, e.remainingSeconds)
    }

    @Test
    fun aLateTickCrossingSeveralPhasesAnnouncesEachOne() {
        val e = engine()
        val events = e.tick(16_000) // 10 work + 5 rest + 1 into the last work
        val starts = events.filterIsInstance<TimerEvent.PhaseStarted>().map { it.index }
        assertEquals(listOf(1, 2), starts)
        assertEquals(9, e.remainingSeconds)
    }

    @Test
    fun pausedTimerDoesNotAdvance() {
        val e = engine()
        e.paused = true
        assertTrue(e.tick(5_000).isEmpty())
        assertEquals(10, e.remainingSeconds)
        e.paused = false
        e.tick(5_000)
        assertEquals(5, e.remainingSeconds)
    }

    @Test
    fun skipJumpsToTheNextPhase_andFinishesAtTheEnd() {
        val e = engine()
        e.skip()
        assertEquals(1, e.phaseIndex)
        e.skip()
        assertEquals(2, e.phaseIndex)
        val events = e.skip()
        assertTrue(e.finished)
        assertTrue(events.single() is TimerEvent.Finished)
    }

    @Test
    fun nothingHappensAfterFinish() {
        val e = engine()
        e.tick(100_000)
        assertTrue(e.tick(1_000).isEmpty())
        assertTrue(e.skip().isEmpty())
        assertFalse(e.paused)
    }

    @Test
    fun countdownRestartsInEveryPhase() {
        val e = engine()
        val beeps = e.run(15).filterIsInstance<TimerEvent.Countdown>().map { it.secondsLeft }
        // work 10 s: 3,2,1; rest 5 s: 3,2,1
        assertEquals(listOf(3, 2, 1, 3, 2, 1), beeps)
    }
}
