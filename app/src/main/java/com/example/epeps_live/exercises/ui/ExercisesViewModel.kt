package com.example.epeps_live.exercises.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.exercises.data.CategoryColorRepository
import com.example.epeps_live.exercises.data.Exercise
import com.example.epeps_live.exercises.data.ExerciseRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ExercisesViewModel(app: Application) : AndroidViewModel(app) {
    private val database = AppDatabase.get(app)
    private val repository = ExerciseRepository(database.exerciseDao())
    private val colors = CategoryColorRepository(database.categoryColorDao())

    /** The whole library, sorted by category then name; null until the database has answered. */
    val exercises: StateFlow<List<Exercise>?> =
        repository.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Category colours (palette index by lower-case name), shared with the routines. */
    val categoryColors: StateFlow<Map<String, Int>> =
        colors.observe().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun save(exercise: Exercise) {
        viewModelScope.launch { repository.save(exercise) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }

    /** [colorIndex] below zero clears it. */
    fun setCategoryColor(category: String, colorIndex: Int) {
        viewModelScope.launch { colors.set(category, colorIndex) }
    }
}
