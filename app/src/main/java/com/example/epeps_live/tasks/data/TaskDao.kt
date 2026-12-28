package com.example.epeps_live.tasks.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class TaskDao {
    /** Soonest due first, so overdue tasks come before everything else. */
    @Query("SELECT * FROM tasks ORDER BY dueDate, name COLLATE NOCASE")
    abstract fun observeAll(): Flow<List<Task>>

    @Query("SELECT * FROM tasks ORDER BY dueDate, name COLLATE NOCASE")
    abstract suspend fun getAll(): List<Task>

    @Query("SELECT * FROM tasks WHERE id = :id")
    abstract fun observe(id: Long): Flow<Task?>

    @Query("SELECT * FROM tasks WHERE id = :id")
    abstract suspend fun get(id: Long): Task?

    @Insert
    abstract suspend fun insert(task: Task): Long

    @Update
    abstract suspend fun update(task: Task)

    @Insert
    abstract suspend fun insertCompletion(completion: TaskCompletion)

    @Query("SELECT * FROM task_completions ORDER BY doneOn, id")
    abstract fun observeCompletions(): Flow<List<TaskCompletion>>

    @Query("DELETE FROM tasks WHERE id = :id")
    abstract suspend fun delete(id: Long)
}

