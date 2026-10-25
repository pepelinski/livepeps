package com.example.epeps_live.tasks.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.epeps_live.tasks.data.Task
import com.example.epeps_live.tasks.domain.TaskReminders
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * One pending alarm per task: its next reminder step (see [TaskReminders.next]). When it fires, [TaskReceiver]
 * shows the notification and schedules the one after it.
 */
class TaskReminderScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun schedule(task: Task, now: LocalDateTime = LocalDateTime.now()) {
        val next = TaskReminders.next(now, task)
        if (next == null) {
            cancel(task.id)
            return
        }
        val triggerAt = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val intent = pendingIntent(task.id)
        if (alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, intent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, intent)
        }
    }

    fun cancel(taskId: Long) {
        alarmManager.cancel(pendingIntent(taskId))
    }

    fun rescheduleAll(tasks: List<Task>) {
        tasks.forEach { schedule(it) }
    }

    private fun pendingIntent(taskId: Long): PendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode(taskId),
        Intent(context, TaskReceiver::class.java)
            .setAction(TaskReceiver.ACTION_REMIND)
            .putExtra(TaskReceiver.EXTRA_TASK_ID, taskId),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        /** Habit alarms use the habit id, the review and timer use fixed ids; tasks live in their own range. */
        private const val REQUEST_BASE = 3_000_000

        fun requestCode(taskId: Long): Int = REQUEST_BASE + taskId.toInt()
    }
}
