package com.example.epeps_live.goals.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.data.Today
import com.example.epeps_live.feedback.Feedback
import com.example.epeps_live.feedback.MessageCenter
import com.example.epeps_live.goals.data.Goal
import com.example.epeps_live.goals.data.GoalRepository
import com.example.epeps_live.goals.data.GoalWithProgress
import com.example.epeps_live.goals.domain.GoalStats
import com.example.epeps_live.goals.reminders.GoalNotifications
import com.example.epeps_live.goals.reminders.GoalScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class GoalsViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = GoalRepository(AppDatabase.get(app).goalDao())
    private val scheduler = GoalScheduler(app)
    private val today = Today.flow

    /** Null until the database has answered. */
    val goals: StateFlow<List<GoalWithProgress>?> =
        repository.observeAll(today).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val todayDate: StateFlow<LocalDate> = today

    fun goal(id: Long): Flow<GoalWithProgress?> = repository.observe(id, today)

    fun create(onCreated: (Long) -> Unit) {
        viewModelScope.launch { onCreated(repository.create(today.value)) }
    }

    /** Saves a change and re-plans the weekly nudge. */
    fun save(goal: Goal) {
        viewModelScope.launch {
            repository.save(goal)
            scheduler.schedule(goal)
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            scheduler.cancel(id)
            GoalNotifications.dismiss(getApplication(), id)
            repository.delete(id)
        }
    }

    /** Marks the goal done (or not) on [date]; marking today done earns a message, a met target a bigger one. */
    fun setDone(item: GoalWithProgress, date: LocalDate, done: Boolean) {
        viewModelScope.launch {
            repository.setDone(item.goal.id, date, done)
            if (!done || date in item.dates) return@launch
            GoalNotifications.dismiss(getApplication(), item.goal.id)
            val thisWeek = GoalStats.weekStart(date) == GoalStats.weekStart(today.value)
            val reachedNow = thisWeek && item.progress.done + 1 == item.goal.targetPerWeek
            if (reachedNow) MessageCenter.show("${item.goal.name.ifBlank { "Goal" }}: target for this week reached!")
            else Feedback.taskDone(false, MessageCenter::show)
        }
    }

    fun sendTestNudge(item: GoalWithProgress) {
        GoalNotifications.show(getApplication(), item.goal, item.progress.done)
    }
}
