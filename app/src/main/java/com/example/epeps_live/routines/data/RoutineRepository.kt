package com.example.epeps_live.routines.data

import com.example.epeps_live.exercises.data.Exercise
import com.example.epeps_live.exercises.domain.ExerciseAmounts
import com.example.epeps_live.routines.domain.StepOps
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class RoutineRepository(private val dao: RoutineDao) {
    /** Step edits read the list, change it and write it back; the lock keeps quick taps from overwriting each other. */
    private val editLock = Mutex()

    fun observeSummaries(): Flow<List<RoutineSummary>> = dao.observeSummaries()

    fun observeRoutine(id: Long): Flow<Routine?> = dao.observeRoutine(id)

    fun observeSteps(id: Long): Flow<List<StepRow>> = dao.observeSteps(id)

    suspend fun create(name: String): Long = dao.insertRoutine(Routine(name = name))

    suspend fun rename(id: Long, name: String) {
        dao.getRoutine(id)?.let { dao.updateRoutine(it.copy(name = name)) }
    }

    suspend fun setCategory(id: Long, category: String) =
        dao.setCategory(id, category.trim().ifBlank { Routine.DEFAULT_CATEGORY })

    suspend fun delete(id: Long) = dao.deleteRoutine(id)

    suspend fun addStep(routineId: Long, exercise: Exercise) = edit(routineId) {
        StepOps.add(it, routineId, exercise.id, ExerciseAmounts.middle(exercise))
    }

    suspend fun removeStep(routineId: Long, position: Int) = edit(routineId) { StepOps.remove(it, position) }

    suspend fun moveStep(routineId: Long, position: Int, delta: Int) = edit(routineId) { StepOps.move(it, position, delta) }

    suspend fun setAmount(routineId: Long, position: Int, amount: Int) = edit(routineId) { StepOps.setAmount(it, position, amount) }

    suspend fun setRest(routineId: Long, position: Int, seconds: Int) = edit(routineId) { StepOps.setRest(it, position, seconds) }

    suspend fun setAutoRun(id: Long, autoRun: Boolean) = dao.setAutoRun(id, autoRun)

    private suspend fun edit(routineId: Long, change: (List<RoutineStep>) -> List<RoutineStep>) {
        editLock.withLock { dao.replaceSteps(routineId, change(dao.getSteps(routineId))) }
    }
}
