package com.example.epeps_live.timer.ui

import android.app.Application
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.timer.data.RoundOverride
import com.example.epeps_live.timer.data.TimerPreset
import com.example.epeps_live.timer.data.TimerRepository
import com.example.epeps_live.timer.service.PreparedTimer
import com.example.epeps_live.timer.service.TimerService
import com.example.epeps_live.timer.service.TimerSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TimerViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = TimerRepository(AppDatabase.get(app).timerDao())

    /** Null until the database has answered. */
    val presets: StateFlow<List<TimerPreset>?> =
        repository.observePresets().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun preset(id: Long): Flow<TimerPreset?> = repository.observePreset(id)

    fun overrides(id: Long): Flow<List<RoundOverride>> = repository.observeOverrides(id)

    fun createPreset(onCreated: (Long) -> Unit) {
        viewModelScope.launch { onCreated(repository.createPreset("New timer")) }
    }

    fun updatePreset(preset: TimerPreset) {
        viewModelScope.launch { repository.updatePreset(preset) }
    }

    fun setRoundTimes(presetId: Long, round: Int, work: Int?, rest: Int?) {
        viewModelScope.launch { repository.setRoundTimes(presetId, round, work, rest) }
    }

    fun deletePreset(id: Long) {
        viewModelScope.launch { repository.deletePreset(id) }
    }

    /** Builds the workout, hands it to the service and starts that. [onStarted] runs once it is under way. */
    fun start(presetId: Long, onStarted: () -> Unit) {
        viewModelScope.launch {
            val (preset, plan) = repository.buildPlan(presetId) ?: return@launch
            TimerSession.prepared = PreparedTimer(preset.name, plan, preset.sound, preset.vibration)
            ContextCompat.startForegroundService(getApplication(), TimerService.intent(getApplication(), TimerService.ACTION_START))
            onStarted()
        }
    }

    fun pause() = command(TimerService.ACTION_PAUSE)
    fun resume() = command(TimerService.ACTION_RESUME)
    fun skip() = command(TimerService.ACTION_SKIP)

    fun stop() {
        command(TimerService.ACTION_STOP)
        TimerSession.publish(null)
    }

    /** Leaves the finished-workout screen. */
    fun closeFinished() = TimerSession.publish(null)

    private fun command(action: String) {
        getApplication<Application>().startService(TimerService.intent(getApplication(), action))
    }
}
