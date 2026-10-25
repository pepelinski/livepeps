package com.example.epeps_live.sport.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.exercises.data.CategoryColorRepository
import com.example.epeps_live.exercises.data.ExerciseRepository
import com.example.epeps_live.workouts.data.WorkoutLog
import com.example.epeps_live.workouts.data.WorkoutRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The sport log; null until the database has answered. It reads the exercise library only to know each exercise's category. */
class SportViewModel(app: Application) : AndroidViewModel(app) {
    private val database = AppDatabase.get(app)
    private val colors = CategoryColorRepository(database.categoryColorDao())

    private val workouts = WorkoutRepository(database.workoutDao())

    val log: StateFlow<List<WorkoutLog>?> =
        workouts.observeAll()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Exercise name (lower case) to its category in the library. */
    val categoryOf: StateFlow<Map<String, String>> =
        ExerciseRepository(database.exerciseDao()).observeAll()
            .map { list -> list.associate { it.name.trim().lowercase() to it.category } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val categoryColors: StateFlow<Map<String, Int>> =
        colors.observe().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Removes an entry from the log: all the lines it stands for, so it also leaves the totals. */
    fun delete(lineIds: List<Long>) {
        viewModelScope.launch { workouts.delete(lineIds) }
    }

    fun setCategoryColor(category: String, colorIndex: Int) {
        viewModelScope.launch { colors.set(category, colorIndex) }
    }
}

