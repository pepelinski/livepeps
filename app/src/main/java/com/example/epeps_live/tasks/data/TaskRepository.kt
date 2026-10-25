package com.example.epeps_live.tasks.data

import com.example.epeps_live.tasks.domain.TaskSchedule
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class TaskRepository(private val dao: TaskDao) {
    fun observeAll(): Flow<List<Task>> = dao.observeAll()

    fun observe(id: Long): Flow<Task?> = dao.observe(id)

    suspend fun getAll(): List<Task> = dao.getAll()

    suspend fun get(id: Long): Task? = dao.get(id)

    /** A new weekly task, due on the next Saturday; the editor opens right away to change it. */
    suspend fun create(today: LocalDate): Long {
        val blank = Task(name = "New task", dueDate = today)
        return dao.insert(blank.copy(dueDate = TaskSchedule.initialDue(blank, today)))
    }

    suspend fun save(task: Task) = dao.update(task)

    /** Saves a changed schedule and restarts it: the due date is worked out again from today. Returns the saved task. */
    suspend fun saveSchedule(task: Task, today: LocalDate): Task =
        task.copy(dueDate = TaskSchedule.initialDue(task, today)).also { dao.update(it) }

    /** Marks the task done on [doneOn] and moves its due date forward. Returns the updated task, or null if it is gone. */
    suspend fun markDone(id: Long, doneOn: LocalDate): Task? {
        val task = dao.get(id) ?: return null
        val updated = task.copy(lastDone = doneOn, dueDate = TaskSchedule.nextDue(task, doneOn))
        dao.update(updated)
        return updated
    }

    suspend fun delete(id: Long) = dao.delete(id)
}
