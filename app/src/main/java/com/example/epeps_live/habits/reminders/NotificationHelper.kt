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
import com.example.epeps_live.habits.data.HabitType
import com.example.epeps_live.ui.ColorPalette
import java.time.LocalDate
import java.util.concurrent.TimeUnit

object NotificationHelper {
    private const val CHANNEL_NORMAL = "habit_reminders"
    private const val CHANNEL_SILENT = "habit_reminders_silent"
    private const val CHANNEL_REVIEW = "habit_review"
    /** Habit notifications use the habit id; stay far away from those. */
    private const val REVIEW_ID = 1_000_000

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
            // The habit's colour tints the icon and the app name, the part of a notification Android lets an app colour.
            .apply { ColorPalette.argb(habit.colorIndex)?.let { setColor(it) } }
            .setContentTitle(habit.name)
            .setContentText(habit.question)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setTimeoutAfter(TimeUnit.HOURS.toMillis(24))
            .apply {
                // A quantity habit has no yes / no: one button adds one to today's amount.
                if (habit.type == HabitType.QUANTITY) {
                    addAction(0, "+1", answer(ReminderReceiver.ACTION_ADD))
                } else {
                    addAction(0, "Yes", answer(ReminderReceiver.ACTION_YES))
                    addAction(0, "No", answer(ReminderReceiver.ACTION_NO))
                }
            }
            .build()
        manager.notify(id, notification)
    }

    /** Prompts the weekly review. No buttons: tapping it opens the review screen to fill the days in. */
    fun showReview(context: Context, openDays: Int) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_REVIEW, "Review", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Reminder to fill in unanswered days"
            },
        )
        if (!manager.areNotificationsEnabled()) return

        val open = PendingIntent.getActivity(
            context, REVIEW_ID,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_DESTINATION, "review")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val text = if (openDays == 1) "1 day is still unanswered. Tap to fill it in." else "$openDays days are still unanswered. Tap to fill them in."
        val notification = NotificationCompat.Builder(context, CHANNEL_REVIEW)
            .setSmallIcon(R.drawable.ic_stat_habit)
            .setContentTitle("Time for your review")
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setTimeoutAfter(TimeUnit.DAYS.toMillis(3))
            .build()
        manager.notify(REVIEW_ID, notification)
    }

    /** Answering in the app makes a pending reminder pointless once the amount has decided the day. */
    fun dismissIfDecided(context: Context, habit: Habit, amount: Int) {
        if (com.example.epeps_live.habits.domain.QuantityRules.decided(habit.mode, habit.target, amount)) dismiss(context, habit.id)
    }

    fun dismiss(context: Context, habitId: Long) {
        context.getSystemService(NotificationManager::class.java).cancel(habitId.toInt())
    }
}

