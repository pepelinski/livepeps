package com.example.epeps_live.routines.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.exercises.data.CategoryColorRepository
import com.example.epeps_live.exercises.data.Exercise
import com.example.epeps_live.exercises.data.ExerciseRepository
import com.example.epeps_live.routines.data.Routine
import com.example.epeps_live.routines.data.RoutineRepository
import com.example.epeps_live.routines.data.RoutineSummary
import com.example.epeps_live.routines.data.StepRow
import com.example.epeps_live.timer.data.TimerRepository
import com.example.epeps_live.timer.data.TimerSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RoutinesViewModel(app: Application) : AndroidViewModel(app) {
    private val database = AppDatabase.get(app)
    private val routines = RoutineRepository(database.routineDao())
    private val exercises = ExerciseRepository(database.exerciseDao())
    private val timer = TimerRepository(database.timerDao())
    private val colors = CategoryColorRepository(database.categoryColorDao())

    /** Category colours (palette index by lower-case name), shared with the exercise library. */
    val categoryColors: StateFlow<Map<String, Int>> =
        colors.observe().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** [colorIndex] below zero clears it. */
    fun setCategoryColor(category: String, colorIndex: Int) {
        viewModelScope.launch { colors.set(category, colorIndex) }
    }

    /** Null until the database has answered. */
    val summaries: StateFlow<List<RoutineSummary>?> =
        routines.observeSummaries().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The exercise library, for the picker. Read through the library's repository only. */
    val library: StateFlow<List<Exercise>> =
        exercises.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** The interval timer's global sound and vibration choice, used to signal the end of timed exercises. */
    val alerts: StateFlow<TimerSettings?> =
        timer.observeSettings().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun routine(id: Long): Flow<Routine?> = routines.observeRoutine(id)

    /** Records a routine that was stepped through to Finish: one log line per exercise, with its reps or seconds. */
    fun logFinished(routineName: String, steps: List<com.example.epeps_live.routines.data.StepRow>) {
        viewModelScope.launch {
            com.example.epeps_live.workouts.data.WorkoutRepository(database.workoutDao()).logRoutine(
                routineName,
                steps.map {
                    val timed = it.kind == com.example.epeps_live.exercises.data.ExerciseKind.TIMED
                    com.example.epeps_live.workouts.data.LoggedExercise(it.name, reps = if (timed) 0 else it.amount, seconds = if (timed) it.amount else 0)
                },
            )
        }
    }

    fun steps(id: Long): Flow<List<StepRow>> = routines.observeSteps(id)

    fun create(onCreated: (Long) -> Unit) {
        viewModelScope.launch { onCreated(routines.create("New routine")) }
    }

    fun rename(id: Long, name: String) {
        viewModelScope.launch { routines.rename(id, name) }
    }

    fun setCategory(id: Long, category: String) {
        viewModelScope.launch { routines.setCategory(id, category) }
    }

    fun delete(id: Long) {
        viewModelScope.launch { routines.delete(id) }
    }

    fun addStep(routineId: Long, exercise: Exercise) {
        viewModelScope.launch { routines.addStep(routineId, exercise) }
    }

    fun removeStep(routineId: Long, position: Int) {
        viewModelScope.launch { routines.removeStep(routineId, position) }
    }

    fun moveStep(routineId: Long, position: Int, delta: Int) {
        viewModelScope.launch { routines.moveStep(routineId, position, delta) }
    }

    fun setAmount(routineId: Long, position: Int, amount: Int) {
        viewModelScope.launch { routines.setAmount(routineId, position, amount) }
    }

    fun setRest(routineId: Long, position: Int, seconds: Int) {
        viewModelScope.launch { routines.setRest(routineId, position, seconds) }
    }

    fun setAutoRun(routineId: Long, autoRun: Boolean) {
        viewModelScope.launch { routines.setAutoRun(routineId, autoRun) }
    }
}



