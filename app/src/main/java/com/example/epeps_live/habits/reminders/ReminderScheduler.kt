package com.example.epeps_live.habits.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.epeps_live.habits.data.Habit
import com.example.epeps_live.habits.data.effectiveIntervalDays
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Keeps exactly one pending alarm per habit: the next time its reminder should fire.
 * When the alarm fires, [ReminderReceiver] shows the notification and schedules the following one.
 */
class ReminderScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun schedule(habit: Habit, now: LocalDateTime = LocalDateTime.now()) {
        if (!habit.reminderEnabled || habit.archived) {
            cancel(habit.id)
            return
        }
        val next = ReminderTime.next(
            now, habit.reminderMinutes, habit.reminderDays, habit.effectiveIntervalDays(), habit.lastReminderDate,
        )
        if (next == null) {
            cancel(habit.id)
            return
        }
        val triggerAt = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val intent = pendingIntent(habit.id)
        if (alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, intent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, intent)
        }
    }

    fun cancel(habitId: Long) {
        alarmManager.cancel(pendingIntent(habitId))
    }

    fun rescheduleAll(habits: List<Habit>) {
        habits.forEach { schedule(it) }
    }

    private fun pendingIntent(habitId: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction(ReminderReceiver.ACTION_REMIND)
            .putExtra(ReminderReceiver.EXTRA_HABIT_ID, habitId)
        return PendingIntent.getBroadcast(
            context,
            habitId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

