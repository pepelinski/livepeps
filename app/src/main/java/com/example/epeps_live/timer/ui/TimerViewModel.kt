package com.example.epeps_live.timer.ui

import android.app.Application
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.timer.data.RoundOverride
import com.example.epeps_live.timer.data.TimerPreset
import com.example.epeps_live.timer.data.TimerRepository
import com.example.epeps_live.timer.data.TimerSettings
import com.example.epeps_live.timer.service.PreparedTimer
import com.example.epeps_live.timer.service.TimerService
import com.example.epeps_live.timer.service.TimerSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class TimerViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = TimerRepository(AppDatabase.get(app).timerDao())

    /** What the form edits and Start runs. Null only for the instant before it is created. */
    val draft: StateFlow<TimerPreset?> =
        repository.observeDraft().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val draftOverrides: StateFlow<List<RoundOverride>> =
        repository.observeDraft()
            .flatMapLatest { draft -> if (draft == null) flowOf(emptyList()) else repository.observeOverrides(draft.id) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Saved presets, null until the database has answered. */
    val presets: StateFlow<List<TimerPreset>?> =
        repository.observePresets().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Sound and vibration for every timer; null until the database has answered. */
    val settings: StateFlow<TimerSettings?> =
        repository.observeSettings().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch { repository.ensureDraft() }
    }

    fun updateDraft(preset: TimerPreset) {
        viewModelScope.launch { repository.updatePreset(preset) }
    }

    fun setRoundTimes(presetId: Long, round: Int, work: Int?, rest: Int?) {
        viewModelScope.launch { repository.setRoundTimes(presetId, round, work, rest) }
    }

    fun setAlerts(sound: Boolean, vibration: Boolean) {
        viewModelScope.launch { repository.saveSettings(TimerSettings(sound = sound, vibration = vibration)) }
    }

    fun loadPreset(id: Long) {
        viewModelScope.launch { repository.loadPreset(id) }
    }

    /** Saves what is in the form. A preset with the same name is replaced. */
    fun savePreset(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.saveDraftAsPreset(name) }
    }

    fun deletePreset(id: Long) {
        viewModelScope.launch { repository.deletePreset(id) }
    }

    /** Builds the workout from the form, hands it to the service and starts that. [onStarted] runs once it is under way. */
    fun start(onStarted: () -> Unit) {
        viewModelScope.launch {
            val draft = repository.getDraft() ?: return@launch
            val plan = repository.buildPlan(draft.id) ?: return@launch
            val alerts = repository.getSettings()
            TimerSession.prepared = PreparedTimer("Interval timer", plan, alerts.sound, alerts.vibration)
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
