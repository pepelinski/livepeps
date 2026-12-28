package com.example.epeps_live.habits.data

import com.example.epeps_live.habits.domain.HabitStats
import com.example.epeps_live.habits.domain.QuantityRules
import com.example.epeps_live.habits.reminders.ReminderFade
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
    /** Every answered day, for the history calendar. For a quantity habit a day still undecided is left out. */
    val outcomes: Map<LocalDate, Outcome>,
    /** Quantity habits: the amount logged on each day, and today's. */
    val values: Map<LocalDate, Int> = emptyMap(),
    val todayValue: Int = 0,
)

/** The yes / no or amount settings of a habit as edited in the form. */
data class AmountSpec(val type: HabitType = HabitType.YES_NO, val target: Int = 1, val unit: String = "")

class HabitRepository(private val dao: HabitDao) {

    /** Re-emits whenever habits or answers change. [today] is passed in so a new day can be picked up. */
    fun observe(today: Flow<LocalDate>): Flow<List<HabitWithStats>> =
        combine(dao.observeHabits(), dao.observeAllEntries(), today) { habits, entries, day ->
            val byHabit = entries.groupBy { it.habitId }
            habits.map { habit ->
                val entriesOfHabit = byHabit[habit.id].orEmpty()
                val outcomes = outcomesOf(habit, entriesOfHabit, day)
                val values = valuesOf(habit, entriesOfHabit)
                // An achieved habit is frozen at the day it was archived.
                val asOf = habit.archivedAt ?: day
                HabitWithStats(
                    habit = habit,
                    todayOutcome = outcomes[day],
                    stats = StreakCalculator.calculate(habit.createdAt, outcomes, asOf),
                    outcomes = outcomes,
                    values = values,
                    todayValue = values[day] ?: 0,
                )
            }
        }

    /** The day-by-day outcomes of a habit; an amount (quantity habit) is turned into yes / no here, so nothing downstream changes. */
    private fun outcomesOf(habit: Habit, entries: List<HabitEntry>, day: LocalDate): Map<LocalDate, Outcome> =
        if (habit.type == HabitType.QUANTITY) {
            entries.mapNotNull { e ->
                QuantityRules.effective(habit.mode, habit.target, e.value?.toInt(), e.outcome, e.date, day)?.let { e.date to it }
            }.toMap()
        } else {
            entries.associate { it.date to it.outcome }
        }

    private fun valuesOf(habit: Habit, entries: List<HabitEntry>): Map<LocalDate, Int> =
        if (habit.type == HabitType.QUANTITY) entries.mapNotNull { e -> e.value?.let { e.date to it.toInt() } }.toMap() else emptyMap()

    /**
     * Brings the fading of a habit's reminders up to date with its current streak (or back to none when fading is off) and
     * returns the habit so the caller can reschedule its alarm; null if it is gone.
     */
    suspend fun refreshFade(habitId: Long, today: LocalDate): Habit? {
        val habit = dao.getHabit(habitId) ?: return null
        val wanted = if (habit.reminderFade) {
            val outcomes = outcomesOf(habit, dao.getEntries(habitId), today)
            ReminderFade.intervalFor(StreakCalculator.calculate(habit.createdAt, outcomes, today).currentStreak)
        } else {
            1
        }
        if (wanted == habit.fadeIntervalDays) return habit
        return habit.copy(fadeIntervalDays = wanted).also { dao.updateHabit(it) }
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

    /** Whether the day is answered. For a quantity habit an amount that has not decided the day yet is not an answer. */
    suspend fun hasAnswer(habitId: Long, date: LocalDate): Boolean {
        val entry = dao.getEntry(habitId, date) ?: return false
        val habit = dao.getHabit(habitId) ?: return true
        if (habit.type != HabitType.QUANTITY) return true
        return QuantityRules.effective(habit.mode, habit.target, entry.value?.toInt(), entry.outcome, date, date) != null
    }

    suspend fun addHabit(name: String, question: String, mode: HabitMode, colorIndex: Int, spec: AmountSpec, today: LocalDate): Long =
        dao.insertHabit(
            Habit(
                name = name.trim(), question = question.trim(), mode = mode, colorIndex = colorIndex, createdAt = today,
                type = spec.type, target = spec.target.coerceAtLeast(1), unit = spec.unit.trim(),
            ),
        )

    /** Records an answer for [date]; passing null clears it back to "unanswered". */
    suspend fun setOutcome(habitId: Long, date: LocalDate, outcome: Outcome?) {
        if (outcome == null) {
            dao.deleteEntry(habitId, date)
            return
        }
        val habit = dao.getHabit(habitId)
        if (habit?.type == HabitType.QUANTITY) {
            // A plain yes or no on a quantity habit is stored as the amount that stands for it.
            setAmount(habitId, date, QuantityRules.amountFor(habit.mode, habit.target, outcome))
        } else {
            dao.upsertEntry(HabitEntry(habitId = habitId, date = date, outcome = outcome))
        }
    }

    /** The amount logged on [date] (0 when nothing is logged). */
    suspend fun amountOn(habitId: Long, date: LocalDate): Int = dao.getEntry(habitId, date)?.value?.toInt() ?: 0

    /** Records the amount for [date] of a quantity habit; null clears the day back to unanswered. */
    suspend fun setAmount(habitId: Long, date: LocalDate, amount: Int?) {
        if (amount == null) {
            dao.deleteEntry(habitId, date)
            return
        }
        val habit = dao.getHabit(habitId) ?: return
        val met = when (habit.mode) {
            HabitMode.DO -> amount >= habit.target
            HabitMode.AVOID -> amount <= habit.target
        }
        // The stored outcome is only a fallback (see QuantityRules.effective); the amount decides.
        dao.upsertEntry(
            HabitEntry(habitId = habitId, date = date, outcome = if (met) Outcome.SUCCESS else Outcome.FAILURE, value = amount.coerceAtLeast(0).toDouble()),
        )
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
            reminderFade = settings.fade,
            reminderDayOffset = if (settings.askAboutYesterday) -1 else 0,
        ).also { dao.updateHabit(it) }
    }

    /** Name, question, mode, colour and the amount settings. Answers and amounts are kept, so changing the type loses nothing. */
    suspend fun updateDetails(habitId: Long, name: String, question: String, mode: HabitMode, colorIndex: Int, spec: AmountSpec): Habit? {
        val habit = dao.getHabit(habitId) ?: return null
        return habit.copy(
            name = name.trim(), question = question.trim(), mode = mode, colorIndex = colorIndex,
            type = spec.type, target = spec.target.coerceAtLeast(1), unit = spec.unit.trim(),
        )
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



