package com.example.epeps_live.habits.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.data.Today
import com.example.epeps_live.feedback.Feedback
import com.example.epeps_live.feedback.MessageCenter
import com.example.epeps_live.habits.data.AmountSpec
import com.example.epeps_live.habits.data.Habit
import com.example.epeps_live.habits.data.HabitType
import com.example.epeps_live.habits.domain.QuantityRules
import com.example.epeps_live.habits.data.HabitMode
import com.example.epeps_live.habits.data.HabitRepository
import com.example.epeps_live.habits.data.HabitWithStats
import com.example.epeps_live.habits.data.Outcome
import com.example.epeps_live.habits.data.ReminderSettings
import com.example.epeps_live.habits.data.ReviewSettings
import com.example.epeps_live.habits.reminders.ReviewScheduler
import com.example.epeps_live.habits.reminders.NotificationHelper
import com.example.epeps_live.habits.reminders.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class HabitsViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = HabitRepository(AppDatabase.get(app).habitDao())
    private val scheduler = ReminderScheduler(app)
    private val today = Today.flow

    val habits: StateFlow<List<HabitWithStats>?> =
        repository.observe(today)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Where Morning, Midday and Evening end on the Habits tab (a setting). */
    val dayPartLimits: StateFlow<com.example.epeps_live.habits.domain.DayPartLimits> =
        com.example.epeps_live.settings.data.SettingsRepository(AppDatabase.get(app).settingsDao()).let { settings ->
            kotlinx.coroutines.flow.combine(
                settings.observeInt(com.example.epeps_live.settings.data.SettingsRepository.KEY_MORNING_END, 10 * 60),
                settings.observeInt(com.example.epeps_live.settings.data.SettingsRepository.KEY_MIDDAY_END, 17 * 60),
            ) { morning, midday -> com.example.epeps_live.habits.domain.DayPartLimits(morning, midday) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), com.example.epeps_live.habits.domain.DayPartLimits())

    private val reviewScheduler = ReviewScheduler(app)

    /** Null until the database has answered, so screens do not act on placeholder defaults. */
    val reviewSettings: StateFlow<ReviewSettings?> =
        repository.observeReviewSettings()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        // Safety net: make sure every enabled reminder and the review have an alarm whenever the app starts.
        viewModelScope.launch(Dispatchers.IO) {
            // Fading follows the streak, which moves with the days: bring it up to date before the alarms are set.
            scheduler.rescheduleAll(repository.reminderHabits().map { repository.refreshFade(it.id, today.value) ?: it })
            reviewScheduler.schedule(repository.getReviewSettings())
        }
    }

    fun setReviewSettings(settings: ReviewSettings) {
        viewModelScope.launch {
            repository.saveReviewSettings(settings)
            reviewScheduler.schedule(settings)
        }
    }

    fun sendTestReview() {
        viewModelScope.launch(Dispatchers.IO) {
            val windowDays = repository.getReviewSettings().intervalDays
            NotificationHelper.showReview(getApplication(), repository.countOpenDays(today.value, windowDays))
        }
    }

    /** Call when the app comes to the foreground so a new day is picked up. */
    fun refreshToday() = Today.refresh()

    fun addHabit(name: String, question: String, mode: HabitMode, colorIndex: Int, spec: AmountSpec) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val q = question.ifBlank { defaultQuestion(mode, spec) }
            repository.addHabit(name, q, mode, colorIndex, spec, today.value)
        }
    }

    fun editHabit(habitId: Long, name: String, question: String, mode: HabitMode, colorIndex: Int, spec: AmountSpec) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.updateDetails(habitId, name, question.ifBlank { defaultQuestion(mode, spec) }, mode, colorIndex, spec)
        }
    }

    /** Quantity habits: adds [delta] (the + and - buttons) to today's amount. */
    fun changeAmount(item: HabitWithStats, delta: Int) = setTodayAmount(item, item.todayValue + delta)

    /**
     * Quantity habits: sets today's amount; 0 clears it. Reaching the target (or passing the limit of an avoid habit)
     * for the first time today earns the same little message as a yes (or a no).
     */
    fun setTodayAmount(item: HabitWithStats, amount: Int) {
        val habit = item.habit
        val next = amount.coerceAtLeast(0)
        viewModelScope.launch {
            repository.setAmount(habit.id, today.value, if (next == 0) null else next)
            refreshFade(habit.id)
            if (next > 0) NotificationHelper.dismissIfDecided(getApplication(), habit, next)
        }
        val before = QuantityRules.decided(habit.mode, habit.target, item.todayValue)
        if (!before && QuantityRules.decided(habit.mode, habit.target, next)) {
            when (habit.mode) {
                HabitMode.DO -> Feedback.habitAnswered(true, item.stats.currentStreak + 1, MessageCenter::show)
                HabitMode.AVOID -> Feedback.habitAnswered(false, item.stats.currentStreak, MessageCenter::show)
            }
        }
    }

    /** Quantity habits: sets or clears the amount of any day (the history calendar). */
    fun setAmount(habitId: Long, date: LocalDate, amount: Int?) {
        viewModelScope.launch {
            repository.setAmount(habitId, date, amount)
            refreshFade(habitId)
        }
    }

    /**
     * Yes is always a successful day, for both modes. AVOID questions are worded so that yes means
     * "I avoided it". Answering the same thing again clears the day.
     */
    fun answer(item: HabitWithStats, yes: Boolean) {
        val outcome = if (yes) Outcome.SUCCESS else Outcome.FAILURE
        val next = if (item.todayOutcome == outcome) null else outcome
        setOutcome(item.habit.id, today.value, next)
        // Tapping the same answer again only clears it; a new answer gets a little message.
        if (next != null) {
            val streak = when {
                !yes -> item.stats.currentStreak // the streak this "no" just ended
                item.todayOutcome == Outcome.SUCCESS -> item.stats.currentStreak
                item.todayOutcome == null -> item.stats.currentStreak + 1 // today now counts
                else -> null // changed from no to yes: the new length is not worth working out here
            }
            Feedback.habitAnswered(yes, streak, MessageCenter::show)
        }
    }

    /** Sets or clears the answer for any day (used by the history calendar). */
    fun setOutcome(habitId: Long, date: LocalDate, outcome: Outcome?) {
        viewModelScope.launch {
            repository.setOutcome(habitId, date, outcome)
            refreshFade(habitId)
            // Answering in the app makes a pending reminder for today pointless.
            if (date == today.value && outcome != null) NotificationHelper.dismiss(getApplication(), habitId)
        }
    }

    /** Fading follows the streak: after any answer, bring it up to date and move the alarm if needed. */
    private suspend fun refreshFade(habitId: Long) {
        repository.refreshFade(habitId, today.value)?.let(scheduler::schedule)
    }

    fun setReminder(habitId: Long, settings: ReminderSettings) {
        viewModelScope.launch {
            repository.updateReminder(habitId, settings)?.let { scheduler.schedule(repository.refreshFade(habitId, today.value) ?: it) }
        }
    }

    /** Archive = goal achieved. Its reminder stops; restoring brings the saved reminder back. */
    fun setArchived(habitId: Long, archived: Boolean) {
        viewModelScope.launch {
            repository.setArchived(habitId, archived, today.value)?.let(scheduler::schedule)
        }
    }

    fun delete(habitId: Long) {
        viewModelScope.launch {
            scheduler.cancel(habitId)
            NotificationHelper.dismiss(getApplication(), habitId)
            repository.deleteHabit(habitId)
        }
    }

    fun sendTestNotification(habit: Habit) {
        NotificationHelper.show(getApplication(), habit, today.value)
    }

    /** Used only when the question field is left empty. The name is shown next to it, so no need to repeat it. */
    private fun defaultQuestion(mode: HabitMode, spec: AmountSpec): String {
        if (spec.type == HabitType.QUANTITY) {
            val unit = spec.unit.trim().ifBlank { "times" }
            return if (mode == HabitMode.AVOID) "How many $unit today? (at most ${spec.target})" else "How many $unit today? (at least ${spec.target})"
        }
        return when (mode) {
            HabitMode.DO -> "Did you do it today?"
            HabitMode.AVOID -> "Did you avoid it today?"
        }
    }
}


