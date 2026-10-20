package com.example.epeps_live.timer.domain

import kotlin.math.ceil

sealed interface TimerEvent {
    data class PhaseStarted(val index: Int, val phase: Phase) : TimerEvent

    /** One of the last three seconds of a phase: 3, 2, 1. */
    data class Countdown(val secondsLeft: Int) : TimerEvent

    data object Finished : TimerEvent
}

/**
 * The timer's state machine, free of Android so it can be tested. The caller feeds it elapsed time
 * from a monotonic clock; a late tick still advances correctly because time is consumed phase by phase,
 * so nothing drifts even if the phone was busy.
 */
class TimerEngine(val plan: List<Phase>) {
    init {
        require(plan.isNotEmpty()) { "a timer needs at least one phase" }
    }

    var phaseIndex = 0
        private set
    var remainingMs: Long = plan.first().seconds * 1000L
        private set
    var finished = false
        private set
    var paused = false

    private var lastCountdown = Int.MAX_VALUE

    val phase: Phase get() = plan[phaseIndex]

    /** Whole seconds left, rounded up, so the display shows 0:01 until the phase really ends. */
    val remainingSeconds: Int get() = ceil(remainingMs / 1000.0).toInt()

    fun begin(): List<TimerEvent> = listOf(TimerEvent.PhaseStarted(0, plan.first()))

    fun tick(deltaMs: Long): List<TimerEvent> {
        if (finished || paused || deltaMs <= 0) return emptyList()
        val events = mutableListOf<TimerEvent>()
        var left = deltaMs
        while (left > 0 && !finished) {
            if (left >= remainingMs) {
                left -= remainingMs
                remainingMs = 0
                advance(events)
            } else {
                remainingMs -= left
                left = 0
                countdown(events)
            }
        }
        return events
    }

    /** Jumps to the start of the next phase, or finishes if this was the last one. */
    fun skip(): List<TimerEvent> {
        if (finished) return emptyList()
        return mutableListOf<TimerEvent>().also { advance(it) }
    }

    private fun advance(events: MutableList<TimerEvent>) {
        if (phaseIndex >= plan.lastIndex) {
            finished = true
            remainingMs = 0
            events += TimerEvent.Finished
        } else {
            phaseIndex++
            remainingMs = plan[phaseIndex].seconds * 1000L
            lastCountdown = Int.MAX_VALUE
            events += TimerEvent.PhaseStarted(phaseIndex, plan[phaseIndex])
        }
    }

    /** Short phases (under 4 s) get no countdown, it would overlap their start signal. */
    private fun countdown(events: MutableList<TimerEvent>) {
        val seconds = remainingSeconds
        if (plan[phaseIndex].seconds >= 4 && seconds in 1..3 && seconds < lastCountdown) {
            lastCountdown = seconds
            events += TimerEvent.Countdown(seconds)
        }
    }
}
