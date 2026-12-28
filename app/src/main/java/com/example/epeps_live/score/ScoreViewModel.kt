package com.example.epeps_live.score

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.habits.data.HabitRepository
import com.example.epeps_live.habits.score.HabitsScoreSource
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class ScoreViewModel(app: Application) : AndroidViewModel(app) {
    private val database = AppDatabase.get(app)

    /** The one place to register a new function: add its source to this list. */
    private val sources: List<ScoreSource> = listOf(
        HabitsScoreSource(HabitRepository(database.habitDao())),
        com.example.epeps_live.workouts.score.SportScoreSource(com.example.epeps_live.workouts.data.WorkoutRepository(database.workoutDao())),
        com.example.epeps_live.tasks.score.TasksScoreSource(com.example.epeps_live.tasks.data.TaskRepository(database.taskDao())),
        com.example.epeps_live.goals.score.GoalsScoreSource(com.example.epeps_live.goals.data.GoalRepository(database.goalDao())),
    )

    val tables: StateFlow<List<ScoreTable>?> =
        combine(sources.map { it.tables }) { perSource -> perSource.toList().flatten() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

