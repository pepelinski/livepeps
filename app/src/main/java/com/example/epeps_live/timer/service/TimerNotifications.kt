package com.example.epeps_live.timer.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.epeps_live.MainActivity
import com.example.epeps_live.R
import com.example.epeps_live.timer.domain.formatTime

object TimerNotifications {
    private const val CHANNEL_ID = "timer"
    const val NOTIFICATION_ID = 2_000_000

    /** Low importance: the timer makes its own sounds, the notification itself stays quiet. */
    private fun ensureChannel(context: Context) {
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Timer", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Shows the running workout timer"
                setSound(null, null)
                enableVibration(false)
            },
        )
    }

    fun build(context: Context, state: TimerUiState): Notification {
        ensureChannel(context)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        val open = PendingIntent.getActivity(
            context, NOTIFICATION_ID,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_DESTINATION, "timer/run")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            flags,
        )
        fun action(name: String, code: Int) = PendingIntent.getService(
            context, code,
            Intent(context, TimerService::class.java).setAction(name),
            flags,
        )

        val text = when {
            state.finished -> "Workout complete"
            else -> buildString {
                append(state.phase.kind.label)
                if (state.phase.round > 0) append(" · Round ${state.phase.round}/${state.phase.totalRounds}")
                append(" · ${formatTime(state.remainingSeconds)}")
                if (state.paused) append(" · paused")
            }
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_timer)
            .setContentTitle(state.name)
            .setContentText(text)
            .setContentIntent(open)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setOngoing(!state.finished)
            .setAutoCancel(state.finished)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)

        if (!state.finished) {
            builder
                .addAction(
                    0,
                    if (state.paused) "Resume" else "Pause",
                    action(if (state.paused) TimerService.ACTION_RESUME else TimerService.ACTION_PAUSE, 1),
                )
                .addAction(0, "Skip", action(TimerService.ACTION_SKIP, 2))
                .addAction(0, "Stop", action(TimerService.ACTION_STOP, 3))
        }
        return builder.build()
    }
}
