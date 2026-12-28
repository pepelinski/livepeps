package com.example.epeps_live.exercises.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ExerciseDao {
    @Query("SELECT * FROM exercises ORDER BY category COLLATE NOCASE, name COLLATE NOCASE")
    abstract fun observeAll(): Flow<List<Exercise>>

    @Query("SELECT * FROM exercises")
    abstract suspend fun getAll(): List<Exercise>

    @Query("SELECT * FROM exercises WHERE id = :id")
    abstract suspend fun get(id: Long): Exercise?

    @Insert
    abstract suspend fun insert(exercise: Exercise): Long

    @Insert
    abstract suspend fun insertAll(exercises: List<Exercise>)

    @Update
    abstract suspend fun update(exercise: Exercise)

    /** Gives a built-in exercise its description, but never overwrites one the owner wrote. */
    @Query("UPDATE exercises SET description = :description WHERE lower(name) = lower(:name) AND description = ''")
    abstract suspend fun describeIfEmpty(name: String, description: String)

    @Query("DELETE FROM exercises WHERE id = :id")
    abstract suspend fun delete(id: Long)

    @Query("SELECT * FROM sport_settings WHERE id = 0")
    abstract suspend fun getSettings(): SportSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun saveSettings(settings: SportSettings)
}
