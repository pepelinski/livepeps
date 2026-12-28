package com.example.epeps_live.settings.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.feedback.Encouragement
import com.example.epeps_live.feedback.Feedback
import com.example.epeps_live.feedback.MessageCenter
import com.example.epeps_live.feedback.MessageFrequency
import com.example.epeps_live.feedback.MessageKind
import com.example.epeps_live.feedback.MessagePools
import com.example.epeps_live.settings.data.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** App-wide settings. Every change to the messages is handed to [Feedback] at once, so it takes effect immediately. */
class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = SettingsRepository(AppDatabase.get(app).settingsDao())

    val pools: StateFlow<MessagePools> =
        repository.observePools().onEach { Feedback.use(it) }.stateIn(viewModelScope, SharingStarted.Eagerly, MessagePools())

    fun setFrequency(frequency: MessageFrequency) {
        viewModelScope.launch { repository.setFrequency(frequency) }
    }

    /** Saves the lines of [kind]; an empty list goes back to the built-in ones. */
    fun saveLines(kind: MessageKind, lines: List<String>) {
        viewModelScope.launch { repository.saveLines(kind, lines) }
    }

    fun resetLines(kind: MessageKind) {
        viewModelScope.launch { repository.resetLines(kind) }
    }

    /** Shows one of the lines of [kind] in the message bar, as it would appear (placeholders filled with an example). */
    fun tryOne(kind: MessageKind) {
        MessageCenter.show(Encouragement.sample(kind, pools.value))
    }
}
