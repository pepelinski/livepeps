package com.example.epeps_live.sport.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.workouts.data.WorkoutLog
import com.example.epeps_live.workouts.data.WorkoutRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** The sport log shown under the Sport menu; null until the database has answered. */
class SportViewModel(app: Application) : AndroidViewModel(app) {
    val log: StateFlow<List<WorkoutLog>?> =
        WorkoutRepository(AppDatabase.get(app).workoutDao()).observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
