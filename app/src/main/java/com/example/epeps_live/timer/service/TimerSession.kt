package com.example.epeps_live.timer.service

import com.example.epeps_live.timer.domain.Phase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Handed from the screen to the service just before it starts. */
data class PreparedTimer(
    val name: String,
    val plan: List<Phase>,
    val sound: Boolean,
    val vibration: Boolean,
    /** What to record in the workout log when it runs to its end. */
    val kind: com.example.epeps_live.workouts.data.WorkoutKind = com.example.epeps_live.workouts.data.WorkoutKind.TIMER,
)

/** What the run screen and the notification show. Equal states are not re-emitted, so it changes once a second. */
data class TimerUiState(
    val name: String,
    val phase: Phase,
    val phaseIndex: Int,
    val phaseCount: Int,
    val remainingSeconds: Int,
    val paused: Boolean,
    val finished: Boolean,
    val next: Phase?,
)

/** The service and the screens share one running timer through this object (same process). */
object TimerSession {
    private val mutableState = MutableStateFlow<TimerUiState?>(null)
    val state: StateFlow<TimerUiState?> = mutableState

    @Volatile
    var prepared: PreparedTimer? = null

    fun publish(state: TimerUiState?) {
        mutableState.value = state
    }
}

