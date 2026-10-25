package com.example.epeps_live.habits.data

import com.example.epeps_live.habits.domain.HabitStats
import com.example.epeps_live.habits.domain.ReviewDays
import com.example.epeps_live.habits.domain.StreakCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate

data class HabitWithStats(
    val habit: Habit,
    /** Today's answer, or null if still unanswered. */
    val todayOutcome: Outcome?,
    val stats: HabitStats,
    /** Every answered day, for the history calendar. */
    val outcomes: Map<LocalDate, Outcome>,
)

class HabitRepository(private val dao: HabitDao) {

    /** Re-emits whenever habits or answers change. [today] is passed in so a new day can be picked up. */
    fun observe(today: Flow<LocalDate>): Flow<List<HabitWithStats>> =
        combine(dao.observeHabits(), dao.observeAllEntries(), today) { habits, entries, day ->
            val byHabit = entries.groupBy { it.habitId }
            habits.map { habit ->
                val outcomes = byHabit[habit.id].orEmpty().associate { it.date to it.outcome }
                // An achieved habit is frozen at the day it was archived.
                val asOf = habit.archivedAt ?: day
                HabitWithStats(
                    habit = habit,
                    todayOutcome = outcomes[day],
                    stats = StreakCalculator.calculate(habit.createdAt, outcomes, asOf),
                    outcomes = outcomes,
                )
            }
        }

    fun observeReviewSettings(): Flow<ReviewSettings> = dao.observeReviewSettings().map { it ?: ReviewSettings() }

    suspend fun getReviewSettings(): ReviewSettings = dao.getReviewSettings() ?: ReviewSettings()

    suspend fun saveReviewSettings(settings: ReviewSettings) = dao.saveReviewSettings(settings.copy(id = 0))

    /** How many days across all active habits are still unanswered in the review window. */
    suspend fun countOpenDays(today: LocalDate, windowDays: Int): Int {
        val answered = dao.getAllEntries().groupBy({ it.habitId }, { it.date }).mapValues { it.value.toSet() }
        return dao.getActiveHabits().sumOf {
            val days = answered[it.id].orEmpty()
            ReviewDays.open(StreakCalculator.effectiveStart(days, it.createdAt), days, today, windowDays).size
        }
    }

    suspend fun getHabit(id: Long): Habit? = dao.getHabit(id)

    suspend fun reminderHabits(): List<Habit> = dao.getReminderHabits()

    suspend fun hasAnswer(habitId: Long, date: LocalDate): Boolean = dao.getEntry(habitId, date) != null

    suspend fun addHabit(name: String, question: String, mode: HabitMode, colorIndex: Int, today: LocalDate): Long =
        dao.insertHabit(
            Habit(name = name.trim(), question = question.trim(), mode = mode, colorIndex = colorIndex, createdAt = today),
        )

    /** Records an answer for [date]; passing null clears it back to "unanswered". */
    suspend fun setOutcome(habitId: Long, date: LocalDate, outcome: Outcome?) {
        if (outcome == null) dao.deleteEntry(habitId, date)
        else dao.upsertEntry(HabitEntry(habitId = habitId, date = date, outcome = outcome))
    }

    /** Returns the updated habit so the caller can reschedule its alarm, or null if it is gone. */
    suspend fun updateReminder(habitId: Long, settings: ReminderSettings): Habit? {
        val habit = dao.getHabit(habitId) ?: return null
        return habit.copy(
            reminderEnabled = settings.enabled,
            reminderMinutes = settings.minutes,
            reminderDays = settings.days,
            reminderSilent = settings.silent,
            reminderIntervalDays = settings.intervalDays,
        ).also { dao.updateHabit(it) }
    }

    /** Name, question, type and colour. Answers are neutral outcomes, so changing the type needs no data change. */
    suspend fun updateDetails(habitId: Long, name: String, question: String, mode: HabitMode, colorIndex: Int): Habit? {
        val habit = dao.getHabit(habitId) ?: return null
        return habit.copy(name = name.trim(), question = question.trim(), mode = mode, colorIndex = colorIndex)
            .also { dao.updateHabit(it) }
    }

    /** Remembers when a reminder last came due, so tapering counts from it. */
    suspend fun markReminded(habitId: Long, date: LocalDate): Habit? {
        val habit = dao.getHabit(habitId) ?: return null
        return habit.copy(lastReminderDate = date).also { dao.updateHabit(it) }
    }

    /** Archive = goal achieved. Restoring clears the flag; the history is untouched either way. */
    suspend fun setArchived(habitId: Long, archived: Boolean, today: LocalDate): Habit? {
        val habit = dao.getHabit(habitId) ?: return null
        return habit.copy(archived = archived, archivedAt = if (archived) today else null)
            .also { dao.updateHabit(it) }
    }

    suspend fun deleteHabit(habitId: Long) = dao.deleteHabit(habitId)
}
