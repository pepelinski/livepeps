package com.example.epeps_live.goals.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
abstract class GoalDao {
    @Query("SELECT * FROM goals ORDER BY id")
    abstract fun observeAll(): Flow<List<Goal>>

    @Query("SELECT * FROM goals ORDER BY id")
    abstract suspend fun getAll(): List<Goal>

    @Query("SELECT * FROM goals WHERE id = :id")
    abstract suspend fun get(id: Long): Goal?

    @Query("SELECT * FROM goals WHERE id = :id")
    abstract fun observe(id: Long): Flow<Goal?>

    @Query("SELECT * FROM goal_completions")
    abstract fun observeCompletions(): Flow<List<GoalCompletion>>

    @Query("SELECT date FROM goal_completions WHERE goalId = :goalId")
    abstract suspend fun datesOf(goalId: Long): List<LocalDate>

    @Insert
    abstract suspend fun insert(goal: Goal): Long

    @Update
    abstract suspend fun update(goal: Goal)

    @Query("DELETE FROM goals WHERE id = :id")
    abstract suspend fun delete(id: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun addCompletion(completion: GoalCompletion)

    @Query("DELETE FROM goal_completions WHERE goalId = :goalId AND date = :date")
    abstract suspend fun removeCompletion(goalId: Long, date: LocalDate)
}
