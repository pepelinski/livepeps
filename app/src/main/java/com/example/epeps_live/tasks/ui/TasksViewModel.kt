package com.example.epeps_live.tasks.ui

import android.app.Application
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.data.Today
import com.example.epeps_live.tasks.data.Task
import com.example.epeps_live.tasks.data.TaskRepository
import com.example.epeps_live.tasks.reminders.TaskNotifications
import com.example.epeps_live.tasks.reminders.TaskReminderScheduler
import com.example.epeps_live.tasks.widget.TasksWidget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class TasksViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = TaskRepository(AppDatabase.get(app).taskDao())
    private val scheduler = TaskReminderScheduler(app)

    /** Soonest due first; null until the database has answered. */
    val tasks: StateFlow<List<Task>?> =
        repository.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** The current date, so "due today" and "overdue" move on at midnight. */
    val today: StateFlow<LocalDate> = Today.flow

    fun task(id: Long): Flow<Task?> = repository.observe(id)

    /** Redraws the home-screen widget; a no-op when none is placed. */
    private suspend fun refreshWidget() = TasksWidget().updateAll(getApplication<Application>())

    fun create(onCreated: (Long) -> Unit) {
        viewModelScope.launch {
            val id = repository.create(Today.flow.value)
            refreshWidget()
            onCreated(id)
        }
    }

    /** For changes that do not affect the schedule (name, reminders, a due date chosen by hand). */
    fun save(task: Task) {
        viewModelScope.launch {
            repository.save(task)
            scheduler.schedule(task)
            refreshWidget()
        }
    }

    /** For changes to the schedule itself: the due date is worked out again from today, and the reminders follow. */
    fun saveSchedule(task: Task) {
        viewModelScope.launch {
            scheduler.schedule(repository.saveSchedule(task, Today.flow.value))
            refreshWidget()
        }
    }

    fun markDone(id: Long, doneOn: LocalDate = Today.flow.value) {
        viewModelScope.launch {
            TaskNotifications.dismiss(getApplication(), id)
            repository.markDone(id, doneOn)?.let(scheduler::schedule)
            refreshWidget()
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            scheduler.cancel(id)
            TaskNotifications.dismiss(getApplication(), id)
            repository.delete(id)
            refreshWidget()
        }
    }

    fun sendTestNotification(task: Task) {
        TaskNotifications.show(getApplication(), task, Today.flow.value)
    }
}
