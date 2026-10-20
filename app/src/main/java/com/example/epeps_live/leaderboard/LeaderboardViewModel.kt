package com.example.epeps_live.leaderboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.habits.data.HabitRepository
import com.example.epeps_live.habits.leaderboard.HabitsLeaderboardSource
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class LeaderboardViewModel(app: Application) : AndroidViewModel(app) {
    private val database = AppDatabase.get(app)

    /** The one place to register a new function: add its source to this list. */
    private val sources: List<LeaderboardSource> = listOf(
        HabitsLeaderboardSource(HabitRepository(database.habitDao())),
    )

    val boards: StateFlow<List<LeaderboardBoard>?> =
        combine(sources.map { it.boards }) { perSource -> perSource.toList().flatten() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
