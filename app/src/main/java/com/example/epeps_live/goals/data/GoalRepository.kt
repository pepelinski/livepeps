package com.example.epeps_live.goals.data

import com.example.epeps_live.goals.domain.GoalProgress
import com.example.epeps_live.goals.domain.GoalStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/** A goal with its completion days and where it stands today. */
data class GoalWithProgress(val goal: Goal, val dates: Set<LocalDate>, val progress: GoalProgress)

class GoalRepository(private val dao: GoalDao) {
    fun observeAll(today: Flow<LocalDate>): Flow<List<GoalWithProgress>> =
        combine(dao.observeAll(), dao.observeCompletions(), today) { goals, completions, day ->
            val byGoal = completions.groupBy({ it.goalId }, { it.date })
            goals.map { goal -> withProgress(goal, byGoal[goal.id].orEmpty().toSet(), day) }
        }

    fun observe(id: Long, today: Flow<LocalDate>): Flow<GoalWithProgress?> =
        combine(dao.observe(id), dao.observeCompletions(), today) { goal, completions, day ->
            goal?.let { withProgress(it, completions.filter { c -> c.goalId == id }.map { c -> c.date }.toSet(), day) }
        }

    private fun withProgress(goal: Goal, dates: Set<LocalDate>, today: LocalDate) =
        GoalWithProgress(goal, dates, GoalStats.progress(goal.targetPerWeek, dates, goal.createdOn, today))

    suspend fun getAll(): List<Goal> = dao.getAll()

    suspend fun get(id: Long): Goal? = dao.get(id)

    suspend fun create(today: LocalDate): Long = dao.insert(Goal(createdOn = today))

    suspend fun save(goal: Goal) = dao.update(goal)

    suspend fun delete(id: Long) = dao.delete(id)

    /** Marks the goal done (or not done) on [date]. */
    suspend fun setDone(goalId: Long, date: LocalDate, done: Boolean) {
        if (done) dao.addCompletion(GoalCompletion(goalId = goalId, date = date)) else dao.removeCompletion(goalId, date)
    }

    /** How many times the goal was done in the week containing [today]. */
    suspend fun doneThisWeek(goalId: Long, today: LocalDate): Int {
        val start = GoalStats.weekStart(today)
        return dao.datesOf(goalId).count { !it.isBefore(start) && !it.isAfter(start.plusDays(6)) }
    }
}
