package com.example.epeps_live.tasks.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.updateAll
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.feedback.Feedback
import com.example.epeps_live.tasks.domain.TaskSchedule
import com.example.epeps_live.tasks.widget.TasksWidget
import com.example.epeps_live.tasks.data.TaskRepository
import com.example.epeps_live.tasks.domain.TaskReminders
import com.example.epeps_live.tasks.domain.TaskText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/**
 * Two things for one task:
 * - [ACTION_REMIND]: an alarm fired. Show the notification if today really is one of the task's reminder days
 *   (it may have been done or rescheduled since the alarm was set), then schedule the next step.
 * - [ACTION_DONE]: the Done button on the notification. Mark it done today and schedule from its new due date.
 */
class TaskReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L)
        if (taskId < 0) return
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = TaskRepository(AppDatabase.get(app).taskDao())
                val scheduler = TaskReminderScheduler(app)
                when (intent.action) {
                    ACTION_REMIND -> {
                        val task = repository.get(taskId) ?: return@launch
                        if (!task.reminderEnabled) return@launch
                        val now = LocalDateTime.now()
                        val days = TaskText.daysUntil(task.dueDate, now.toLocalDate())
                        if (days >= 0 && days.toInt() in TaskReminders.parse(task.reminderOffsets)) {
                            TaskNotifications.show(app, task, now)
                        }
                        scheduler.schedule(task)
                    }
                    ACTION_DONE -> {
                        val wasOverdue = repository.get(taskId)?.let { TaskSchedule.dueAt(it).isBefore(LocalDateTime.now()) } ?: false
                        TaskNotifications.dismiss(app, taskId)
                        Feedback.taskDone(wasOverdue, Feedback.toastSink(app))
                        repository.markDone(taskId, LocalDateTime.now())?.let(scheduler::schedule)
                        TasksWidget().updateAll(app)
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REMIND = "com.example.epeps_live.TASK_REMIND"
        const val ACTION_DONE = "com.example.epeps_live.TASK_DONE"
        const val EXTRA_TASK_ID = "task_id"
    }
}
