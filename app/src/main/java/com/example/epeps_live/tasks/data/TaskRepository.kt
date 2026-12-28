package com.example.epeps_live.tasks.data

import com.example.epeps_live.tasks.domain.TaskSchedule
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

class TaskRepository(private val dao: TaskDao) {
    fun observeAll(): Flow<List<Task>> = dao.observeAll()

    fun observe(id: Long): Flow<Task?> = dao.observe(id)

    /** Every time a task was marked done, oldest first. */
    fun observeCompletions(): Flow<List<TaskCompletion>> = dao.observeCompletions()

    suspend fun getAll(): List<Task> = dao.getAll()

    suspend fun get(id: Long): Task? = dao.get(id)

    /** A new weekly task, due on the next Saturday at 18:00; the editor opens right away to change it. */
    suspend fun create(now: LocalDateTime): Long {
        val blank = Task(name = "New task", dueDate = now.toLocalDate())
        return dao.insert(blank.withDue(TaskSchedule.initialDue(blank, now)))
    }

    suspend fun save(task: Task) = dao.update(task)

    /** Saves a changed schedule and restarts it: the due moment is worked out again from now. Returns the saved task. */
    suspend fun saveSchedule(task: Task, now: LocalDateTime): Task =
        task.withDue(TaskSchedule.initialDue(task, now)).also { dao.update(it) }

    /** Marks the task done at [doneAt] and moves its due moment forward. Returns the updated task, or null if it is gone. */
    suspend fun markDone(id: Long, doneAt: LocalDateTime): Task? {
        val task = dao.get(id) ?: return null
        // Overdue at the moment it is done? Remembered for the task score.
        val late = TaskSchedule.dueAt(task).isBefore(doneAt)
        val updated = task.withDue(TaskSchedule.nextDue(task, doneAt)).copy(lastDone = doneAt.toLocalDate())
        dao.update(updated)
        dao.insertCompletion(TaskCompletion(taskId = id, doneOn = doneAt.toLocalDate(), late = late))
        return updated
    }

    suspend fun delete(id: Long) = dao.delete(id)

    /**
     * Sets the due moment. A task counted in hours takes its time of day from the moment too, so it is exact to the
     * minute; every other task keeps its chosen time of day.
     */
    private fun Task.withDue(due: LocalDateTime): Task {
        val minutes = if (kind == TaskKind.AFTER_LAST && unit == IntervalUnit.HOURS) due.hour * 60 + due.minute else dueMinutes
        return copy(dueDate = due.toLocalDate(), dueMinutes = minutes)
    }
}

