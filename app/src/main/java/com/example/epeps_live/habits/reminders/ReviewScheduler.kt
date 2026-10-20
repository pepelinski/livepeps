package com.example.epeps_live.habits.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.epeps_live.habits.data.ReviewSettings
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.ZoneId

/** One pending alarm for the review, separate from the per-habit reminder alarms. */
class ReviewScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun schedule(settings: ReviewSettings, now: LocalDateTime = LocalDateTime.now()) {
        if (!settings.enabled) {
            cancel()
            return
        }
        val next = ReviewTime.next(
            now, settings.minutes, DayOfWeek.of(settings.dayOfWeek), settings.intervalDays, settings.lastReviewDate,
        )
        val triggerAt = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val intent = pendingIntent()
        if (alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, intent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, intent)
        }
    }

    fun cancel() {
        alarmManager.cancel(pendingIntent())
    }

    private fun pendingIntent(): PendingIntent = PendingIntent.getBroadcast(
        context,
        REQUEST_CODE,
        Intent(context, ReviewReceiver::class.java).setAction(ReviewReceiver.ACTION_REVIEW),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        /** Habit alarms use the habit id as request code, so stay far away from those. */
        const val REQUEST_CODE = 1_000_001
    }
}
