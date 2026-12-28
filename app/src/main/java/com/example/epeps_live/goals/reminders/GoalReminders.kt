package com.example.epeps_live.goals.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.epeps_live.MainActivity
import com.example.epeps_live.R
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.feedback.Feedback
import com.example.epeps_live.goals.data.Goal
import com.example.epeps_live.goals.data.GoalRepository
import com.example.epeps_live.goals.domain.GoalStats
import com.example.epeps_live.ui.ColorPalette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** One weekly alarm per goal with its nudge switched on; [GoalReceiver] decides at that moment whether to speak up. */
class GoalScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    fun schedule(goal: Goal, now: LocalDateTime = LocalDateTime.now()) {
        if (!goal.nudgeEnabled) {
            cancel(goal.id)
            return
        }
        val at = GoalStats.nextNudge(now, goal.nudgeWeekday, goal.nudgeMinutes)
        val triggerAt = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val intent = remindIntent(goal.id)
        if (alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, intent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, intent)
        }
    }

    fun cancel(goalId: Long) = alarmManager.cancel(remindIntent(goalId))

    fun rescheduleAll(goals: List<Goal>) = goals.forEach { schedule(it) }

    private fun remindIntent(goalId: Long): PendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode(goalId),
        Intent(context, GoalReceiver::class.java).setAction(GoalReceiver.ACTION_NUDGE).putExtra(GoalReceiver.EXTRA_GOAL_ID, goalId),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        private const val REQUEST_BASE = 4_000_000
        fun requestCode(goalId: Long): Int = REQUEST_BASE + goalId.toInt()
    }
}

object GoalNotifications {
    private const val CHANNEL_ID = "goal_nudges"

    fun show(context: Context, goal: Goal, done: Int) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Weekly goals", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "A nudge when a weekly goal is at risk"
            },
        )
        if (!manager.areNotificationsEnabled()) return

        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val id = GoalScheduler.requestCode(goal.id)
        val open = PendingIntent.getActivity(
            context, id,
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_DESTINATION, "tasks")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            flags,
        )
        val doneToday = PendingIntent.getBroadcast(
            context, id,
            Intent(context, GoalReceiver::class.java).setAction(GoalReceiver.ACTION_DONE).putExtra(GoalReceiver.EXTRA_GOAL_ID, goal.id),
            flags,
        )
        val left = (goal.targetPerWeek - done).coerceAtLeast(0)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_habit)
            .apply { ColorPalette.argb(goal.colorIndex)?.let(::setColor) }
            .setContentTitle(goal.name.ifBlank { "Weekly goal" })
            .setContentText("$done of ${goal.targetPerWeek} this week, $left to go")
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .addAction(0, "Done today", doneToday)
            .build()
        manager.notify(id, notification)
    }

    fun dismiss(context: Context, goalId: Long) {
        context.getSystemService(NotificationManager::class.java).cancel(GoalScheduler.requestCode(goalId))
    }
}

/** [ACTION_NUDGE]: the weekly alarm; shows a notification only if the target is at risk. [ACTION_DONE]: its button. */
class GoalReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val goalId = intent.getLongExtra(EXTRA_GOAL_ID, -1L)
        if (goalId < 0) return
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = GoalRepository(AppDatabase.get(app).goalDao())
                val goal = repository.get(goalId) ?: return@launch
                val today = LocalDate.now()
                when (intent.action) {
                    ACTION_NUDGE -> {
                        val done = repository.doneThisWeek(goalId, today)
                        if (goal.nudgeEnabled && GoalStats.atRisk(goal.targetPerWeek, done, today)) GoalNotifications.show(app, goal, done)
                        GoalScheduler(app).schedule(goal)
                    }
                    ACTION_DONE -> {
                        repository.setDone(goalId, today, true)
                        GoalNotifications.dismiss(app, goalId)
                        Feedback.load(app)
                        Feedback.taskDone(false, Feedback.toastSink(app))
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_NUDGE = "com.example.epeps_live.GOAL_NUDGE"
        const val ACTION_DONE = "com.example.epeps_live.GOAL_DONE"
        const val EXTRA_GOAL_ID = "goal_id"
    }
}
