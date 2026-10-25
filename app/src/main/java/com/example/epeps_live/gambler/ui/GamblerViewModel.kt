package com.example.epeps_live.gambler.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.exercises.data.CategoryColorRepository
import com.example.epeps_live.exercises.data.Exercise
import com.example.epeps_live.exercises.data.ExerciseRepository
import com.example.epeps_live.gambler.domain.Gambler
import com.example.epeps_live.gambler.domain.GamblerFilters
import com.example.epeps_live.gambler.domain.GamblerPick
import com.example.epeps_live.timer.data.TimerRepository
import com.example.epeps_live.timer.data.TimerSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

/** Holds the filters and the last result, so switching tabs does not lose them. */
class GamblerViewModel(app: Application) : AndroidViewModel(app) {
    private val database = AppDatabase.get(app)
    private val exercises = ExerciseRepository(database.exerciseDao())
    private val timer = TimerRepository(database.timerDao())
    private val colors = CategoryColorRepository(database.categoryColorDao())

    /** Category colours (palette index by lower-case name), shared with the library and the routines. */
    val categoryColors: StateFlow<Map<String, Int>> =
        colors.observe().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** The exercise library, read through its repository. */
    val library: StateFlow<List<Exercise>> =
        exercises.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** The interval timer's global sound and vibration choice, used to signal the end of a timed exercise. */
    val alerts: StateFlow<TimerSettings?> =
        timer.observeSettings().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val mutableFilters = MutableStateFlow(GamblerFilters())
    val filters: StateFlow<GamblerFilters> = mutableFilters

    private val mutablePick = MutableStateFlow<GamblerPick?>(null)
    val pick: StateFlow<GamblerPick?> = mutablePick

    /** Counts spins, so a countdown restarts even when the same exercise comes up twice. */
    private val mutableSpins = MutableStateFlow(0)
    val spins: StateFlow<Int> = mutableSpins

    fun setFilters(filters: GamblerFilters) {
        mutableFilters.value = filters
    }

    /** Records the current result as done; it can only be logged once per spin. */
    fun logDone() {
        val result = mutablePick.value ?: return
        if (mutableLogged.value == mutableSpins.value) return
        mutableLogged.value = mutableSpins.value
        val timed = result.exercise.kind == com.example.epeps_live.exercises.data.ExerciseKind.TIMED
        viewModelScope.launch {
            com.example.epeps_live.workouts.data.WorkoutRepository(database.workoutDao())
                .log(
                    com.example.epeps_live.workouts.data.WorkoutKind.GAMBLER,
                    result.exercise.name,
                    seconds = if (timed) result.amount else 0,
                    reps = if (timed) 0 else result.amount,
                )
        }
    }

    private val mutableLogged = MutableStateFlow(-1)

    /** The spin whose result was logged as done, so the screen can show it as done. */
    val loggedSpin: StateFlow<Int> = mutableLogged

    fun spin() {
        val result = Gambler.spin(library.value, mutableFilters.value, mutablePick.value?.exercise?.id, Random.Default)
        mutablePick.value = result
        mutableSpins.value += 1
    }
}


