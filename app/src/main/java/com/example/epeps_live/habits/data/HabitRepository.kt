package com.example.epeps_live.habits.data

import com.example.epeps_live.habits.domain.HabitStats
import com.example.epeps_live.habits.domain.StreakCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate

data class HabitWithStats(
    val habit: Habit,
    /** Today's answer, or null if still unanswered. */
    val todayOutcome: Outcome?,
    val stats: HabitStats,
)

class HabitRepository(private val dao: HabitDao) {

    /** Re-emits whenever habits or answers change. [today] is passed in so a new day can be picked up. */
    fun observe(today: Flow<LocalDate>): Flow<List<HabitWithStats>> =
        combine(dao.observeHabits(), dao.observeAllEntries(), today) { habits, entries, day ->
            val byHabit = entries.groupBy { it.habitId }
            habits.map { habit ->
                val outcomes = byHabit[habit.id].orEmpty().associate { it.date to it.outcome }
                HabitWithStats(
                    habit = habit,
                    todayOutcome = outcomes[day],
                    stats = StreakCalculator.calculate(habit.mode, habit.createdAt, outcomes, day),
                )
            }
        }

    suspend fun addHabit(name: String, question: String, mode: HabitMode, today: LocalDate): Long =
        dao.insertHabit(Habit(name = name.trim(), question = question.trim(), mode = mode, createdAt = today))

    /** Records an answer for [date]; passing null clears it back to "unanswered". */
    suspend fun setOutcome(habitId: Long, date: LocalDate, outcome: Outcome?) {
        if (outcome == null) dao.deleteEntry(habitId, date)
        else dao.upsertEntry(HabitEntry(habitId = habitId, date = date, outcome = outcome))
    }
}
