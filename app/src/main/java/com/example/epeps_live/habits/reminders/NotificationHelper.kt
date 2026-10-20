package com.example.epeps_live.habits.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.epeps_live.MainActivity
import com.example.epeps_live.R
import com.example.epeps_live.habits.data.Habit
import java.time.LocalDate
import java.util.concurrent.TimeUnit

object NotificationHelper {
    private const val CHANNEL_NORMAL = "habit_reminders"
    private const val CHANNEL_SILENT = "habit_reminders_silent"

    /**
     * Shows the question with Yes / No buttons. Does nothing if notifications are blocked.
     * Android decides sound per channel, so silent habits use their own channel: same on-screen
     * pop-up, but no sound and no vibration.
     */
    fun show(context: Context, habit: Habit, date: LocalDate) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_NORMAL, "Habit reminders", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Daily questions for your habits"
            },
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_SILENT, "Habit reminders (silent)", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Daily questions that pop up without sound or vibration"
                setSound(null, null)
                enableVibration(false)
            },
        )
        if (!manager.areNotificationsEnabled()) return

        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val id = habit.id.toInt()

        val open = PendingIntent.getActivity(
            context, id,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            flags,
        )
        fun answer(action: String) = PendingIntent.getBroadcast(
            context, id,
            Intent(context, ReminderReceiver::class.java)
                .setAction(action)
                .putExtra(ReminderReceiver.EXTRA_HABIT_ID, habit.id)
                .putExtra(ReminderReceiver.EXTRA_DATE, date.toEpochDay()),
            flags,
        )

        val channel = if (habit.reminderSilent) CHANNEL_SILENT else CHANNEL_NORMAL
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_habit)
            .setContentTitle(habit.name)
            .setContentText(habit.question)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setTimeoutAfter(TimeUnit.HOURS.toMillis(24))
            .addAction(0, "Yes", answer(ReminderReceiver.ACTION_YES))
            .addAction(0, "No", answer(ReminderReceiver.ACTION_NO))
            .build()
        manager.notify(id, notification)
    }

    fun dismiss(context: Context, habitId: Long) {
        context.getSystemService(NotificationManager::class.java).cancel(habitId.toInt())
    }
}
