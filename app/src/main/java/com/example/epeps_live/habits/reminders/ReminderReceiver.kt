package com.example.epeps_live.habits.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.feedback.Feedback
import com.example.epeps_live.habits.data.HabitRepository
import com.example.epeps_live.habits.data.HabitMode
import com.example.epeps_live.habits.data.Outcome
import com.example.epeps_live.habits.domain.QuantityRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Handles three things, all for one habit:
 * - [ACTION_REMIND]: the alarm fired. Show the notification unless today is already answered,
 *   then schedule the next occurrence.
 * - [ACTION_YES] / [ACTION_NO]: a button on the notification was tapped. Record the answer.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val habitId = intent.getLongExtra(EXTRA_HABIT_ID, -1L)
        if (habitId < 0) return
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = HabitRepository(AppDatabase.get(app).habitDao())
                when (intent.action) {
                    ACTION_REMIND -> remind(app, repository, habitId)
                    ACTION_YES, ACTION_NO -> answer(app, repository, habitId, intent)
                    ACTION_ADD -> addOne(app, repository, habitId, intent)
                }
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun remind(context: Context, repository: HabitRepository, habitId: Long) {
        val habit = repository.getHabit(habitId) ?: return
        if (habit.archived || !habit.reminderEnabled) return
        val today = LocalDate.now()
        // Some habits ask about yesterday (done late in the evening, answered the next morning).
        val asked = today.plusDays(habit.reminderDayOffset.toLong())
        if (!repository.hasAnswer(habitId, asked)) NotificationHelper.show(context, habit, asked)
        // Record this firing first so tapering counts from today, then schedule the next one.
        val reminded = repository.markReminded(habitId, today) ?: return
        // The next reminder follows the streak as it is now (fading), not as it was when this alarm was set.
        ReminderScheduler(context).schedule(repository.refreshFade(habitId, today) ?: reminded)
    }

    private suspend fun answer(context: Context, repository: HabitRepository, habitId: Long, intent: Intent) {
        // The date travels with the notification so a late tap still counts for the day it asked about.
        val date = LocalDate.ofEpochDay(intent.getLongExtra(EXTRA_DATE, LocalDate.now().toEpochDay()))
        val outcome = if (intent.action == ACTION_YES) Outcome.SUCCESS else Outcome.FAILURE
        repository.setOutcome(habitId, date, outcome)
        NotificationHelper.dismiss(context, habitId)
        // A "no" ends the streak and with it the fading, so the next reminder is back to normal.
        repository.refreshFade(habitId, LocalDate.now())?.let { ReminderScheduler(context).schedule(it) }
        // The app is not open here, so the message comes as a short system pop-up.
        Feedback.load(context)
        Feedback.habitAnswered(yes = outcome == Outcome.SUCCESS, streak = null, sink = Feedback.toastSink(context))
    }

    /** The +1 button of a quantity habit's notification. */
    private suspend fun addOne(context: Context, repository: HabitRepository, habitId: Long, intent: Intent) {
        val habit = repository.getHabit(habitId) ?: return
        val date = LocalDate.ofEpochDay(intent.getLongExtra(EXTRA_DATE, LocalDate.now().toEpochDay()))
        val before = repository.amountOn(habitId, date)
        repository.setAmount(habitId, date, before + 1)
        repository.refreshFade(habitId, LocalDate.now())?.let { ReminderScheduler(context).schedule(it) }
        if (!QuantityRules.decided(habit.mode, habit.target, before) && QuantityRules.decided(habit.mode, habit.target, before + 1)) {
            NotificationHelper.dismiss(context, habitId)
            Feedback.load(context)
            Feedback.habitAnswered(yes = habit.mode == HabitMode.DO, streak = null, sink = Feedback.toastSink(context))
        }
    }

    companion object {
        const val ACTION_REMIND = "com.example.epeps_live.REMIND"
        const val ACTION_YES = "com.example.epeps_live.ANSWER_YES"
        const val ACTION_NO = "com.example.epeps_live.ANSWER_NO"
        const val ACTION_ADD = "com.example.epeps_live.ADD_ONE"
        const val EXTRA_HABIT_ID = "habit_id"
        const val EXTRA_DATE = "date_epoch_day"
    }
}


