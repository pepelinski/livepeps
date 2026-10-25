package com.example.epeps_live.jumprope.ui

import android.app.Application
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.jumprope.domain.JumpRopeGambler
import com.example.epeps_live.jumprope.domain.JumpRopeRound
import com.example.epeps_live.jumprope.domain.JumpRopeSettings
import com.example.epeps_live.timer.data.TimerRepository
import com.example.epeps_live.timer.service.PreparedTimer
import com.example.epeps_live.timer.service.TimerService
import com.example.epeps_live.timer.service.TimerSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * The jump rope gambler: the ranges you set (remembered between runs) and the workout last drawn. A drawn workout is
 * handed to the interval timer's service, so it runs with the screen locked and uses the timer's sound and vibration
 * switches; the timer tab's own form is not touched.
 */
class JumpRopeViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("jumprope", Context.MODE_PRIVATE)
    private val timerRepository = TimerRepository(AppDatabase.get(app).timerDao())

    private val mutableSettings = MutableStateFlow(load())
    val settings: StateFlow<JumpRopeSettings> = mutableSettings

    private val mutableRounds = MutableStateFlow<List<JumpRopeRound>?>(null)

    /** The drawn workout, or null before the first spin. */
    val rounds: StateFlow<List<JumpRopeRound>?> = mutableRounds

    private fun load(): JumpRopeSettings {
        val d = JumpRopeSettings()
        return JumpRopeSettings(
            rounds = prefs.getInt("rounds", d.rounds),
            workMin = prefs.getInt("workMin", d.workMin),
            workMax = prefs.getInt("workMax", d.workMax),
            restMin = prefs.getInt("restMin", d.restMin),
            restMax = prefs.getInt("restMax", d.restMax),
            getReady = prefs.getInt("getReady", d.getReady),
        )
    }

    /** Keeps the ranges sensible (a minimum never above its maximum) and remembers them. */
    fun update(settings: JumpRopeSettings, minChanged: Boolean? = null) {
        var s = settings.copy(
            rounds = settings.rounds.coerceIn(1, JumpRopeSettings.MAX_ROUNDS),
            workMin = settings.workMin.coerceIn(JumpRopeSettings.STEP, JumpRopeSettings.MAX_SECONDS),
            workMax = settings.workMax.coerceIn(JumpRopeSettings.STEP, JumpRopeSettings.MAX_SECONDS),
            restMin = settings.restMin.coerceIn(0, JumpRopeSettings.MAX_SECONDS),
            restMax = settings.restMax.coerceIn(0, JumpRopeSettings.MAX_SECONDS),
            getReady = settings.getReady.coerceIn(0, 60),
        )
        // Moving one end of a range past the other drags the other end along.
        val old = mutableSettings.value
        if (s.workMin > s.workMax) s = if (s.workMin != old.workMin) s.copy(workMax = s.workMin) else s.copy(workMin = s.workMax)
        if (s.restMin > s.restMax) s = if (s.restMin != old.restMin) s.copy(restMax = s.restMin) else s.copy(restMin = s.restMax)
        mutableSettings.value = s
        prefs.edit()
            .putInt("rounds", s.rounds).putInt("workMin", s.workMin).putInt("workMax", s.workMax)
            .putInt("restMin", s.restMin).putInt("restMax", s.restMax).putInt("getReady", s.getReady)
            .apply()
    }

    fun spin() {
        mutableRounds.value = JumpRopeGambler.spin(mutableSettings.value)
    }

    /** Draws a workout and starts it at once, without showing it first, so nobody knows what is coming. */
    fun spinAndStart(onStarted: () -> Unit) {
        spin()
        start(onStarted)
    }

    /** Hands the drawn workout to the timer service and starts it; [onStarted] runs once it is under way. */
    fun start(onStarted: () -> Unit) {
        val rounds = mutableRounds.value ?: return
        val settings = mutableSettings.value
        viewModelScope.launch {
            val alerts = timerRepository.getSettings()
            TimerSession.prepared = PreparedTimer(
                "Jump rope", JumpRopeGambler.plan(settings, rounds), alerts.sound, alerts.vibration,
                com.example.epeps_live.workouts.data.WorkoutKind.JUMP_ROPE,
            )
            ContextCompat.startForegroundService(getApplication(), TimerService.intent(getApplication(), TimerService.ACTION_START))
            onStarted()
        }
    }
}

