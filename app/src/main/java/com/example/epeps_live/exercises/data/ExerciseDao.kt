package com.example.epeps_live.exercises.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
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

    @Query("DELETE FROM exercises WHERE id = :id")
    abstract suspend fun delete(id: Long)

    @Query("SELECT * FROM sport_settings WHERE id = 0")
    abstract suspend fun getSettings(): SportSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun saveSettings(settings: SportSettings)

    /** Adds the starter list exactly once, so deleting every exercise later does not bring them back. */
    @Transaction
    open suspend fun loadStarterOnce(starter: List<Exercise>) {
        if (getSettings()?.starterLoaded == true) return
        insertAll(starter)
        saveSettings(SportSettings(starterLoaded = true))
    }
}
