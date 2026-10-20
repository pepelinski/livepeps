package com.example.epeps_live.habits.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.habits.data.HabitMode
import com.example.epeps_live.habits.data.HabitRepository
import com.example.epeps_live.habits.data.HabitWithStats
import com.example.epeps_live.habits.data.Outcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class HabitsViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = HabitRepository(AppDatabase.get(app).habitDao())
    private val today = MutableStateFlow(LocalDate.now())

    val habits: StateFlow<List<HabitWithStats>?> =
        repository.observe(today)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Call when the app comes to the foreground so a new day is picked up. */
    fun refreshToday() {
        today.value = LocalDate.now()
    }

    fun addHabit(name: String, question: String, mode: HabitMode) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val q = question.ifBlank { defaultQuestion(name, mode) }
            repository.addHabit(name, q, mode, today.value)
        }
    }

    /**
     * Yes is always a successful day, for both modes. AVOID questions are worded so that yes means
     * "I avoided it". Answering the same thing again clears the day.
     */
    fun answer(item: HabitWithStats, yes: Boolean) {
        val outcome = if (yes) Outcome.SUCCESS else Outcome.FAILURE
        val next = if (item.todayOutcome == outcome) null else outcome
        viewModelScope.launch { repository.setOutcome(item.habit.id, today.value, next) }
    }

    private fun defaultQuestion(name: String, mode: HabitMode) = when (mode) {
        HabitMode.DO -> "Did you do: ${name.trim()}?"
        HabitMode.AVOID -> "Did you avoid: ${name.trim()}?"
    }
}
