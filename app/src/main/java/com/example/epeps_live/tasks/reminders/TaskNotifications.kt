package com.example.epeps_live.tasks.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.epeps_live.MainActivity
import com.example.epeps_live.R
import com.example.epeps_live.tasks.data.Task
import com.example.epeps_live.tasks.domain.TaskSchedule
import com.example.epeps_live.tasks.domain.TaskText
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

object TaskNotifications {
    private const val CHANNEL_ID = "task_reminders"

    /** The task's name with how soon it is due, and a Done button. Tapping the notification opens the Tasks tab. */
    fun show(context: Context, task: Task, now: LocalDateTime) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Task reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Reminders before a recurring task is due"
            },
        )
        if (!manager.areNotificationsEnabled()) return

        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val id = TaskReminderScheduler.requestCode(task.id)
        val open = PendingIntent.getActivity(
            context, id,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_DESTINATION, "tasks")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            flags,
        )
        val done = PendingIntent.getBroadcast(
            context, id,
            Intent(context, TaskReceiver::class.java)
                .setAction(TaskReceiver.ACTION_DONE)
                .putExtra(TaskReceiver.EXTRA_TASK_ID, task.id),
            flags,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_habit)
            .apply { com.example.epeps_live.ui.ColorPalette.argb(task.colorIndex)?.let(::setColor) }
            .setContentTitle(task.name.ifBlank { "Task" })
            .setContentText(TaskText.dueSentence(TaskSchedule.dueAt(task), now))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setTimeoutAfter(TimeUnit.DAYS.toMillis(1))
            .addAction(0, "Done", done)
            .build()
        manager.notify(id, notification)
    }

    fun dismiss(context: Context, taskId: Long) {
        context.getSystemService(NotificationManager::class.java).cancel(TaskReminderScheduler.requestCode(taskId))
    }
}
