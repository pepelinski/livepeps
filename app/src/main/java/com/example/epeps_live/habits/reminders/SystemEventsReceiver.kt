package com.example.epeps_live.habits.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.habits.data.HabitRepository
import com.example.epeps_live.tasks.data.TaskRepository
import com.example.epeps_live.tasks.reminders.TaskReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Alarms are lost on reboot and shift with clock changes, so re-create them all. */
class SystemEventsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = HabitRepository(AppDatabase.get(app).habitDao())
                ReminderScheduler(app).rescheduleAll(repository.reminderHabits())
                ReviewScheduler(app).schedule(repository.getReviewSettings())
                TaskReminderScheduler(app).rescheduleAll(TaskRepository(AppDatabase.get(app).taskDao()).getAll())
            } finally {
                pending.finish()
            }
        }
    }
}
