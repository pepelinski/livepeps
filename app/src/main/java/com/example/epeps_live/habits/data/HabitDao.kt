package com.example.epeps_live.habits.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface HabitDao {
    /** All habits including archived ones; the UI splits them. */
    @Query("SELECT * FROM habits ORDER BY id")
    fun observeHabits(): Flow<List<Habit>>

    @Query("SELECT * FROM habit_entries")
    fun observeAllEntries(): Flow<List<HabitEntry>>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun getHabit(id: Long): Habit?

    @Query("SELECT * FROM habits WHERE archived = 0 AND reminderEnabled = 1")
    suspend fun getReminderHabits(): List<Habit>

    @Query("SELECT * FROM habit_entries WHERE habitId = :habitId AND date = :date")
    suspend fun getEntry(habitId: Long, date: LocalDate): HabitEntry?

    @Query("SELECT * FROM habit_entries WHERE habitId = :habitId")
    suspend fun getEntries(habitId: Long): List<HabitEntry>

    @Query("SELECT * FROM habits WHERE archived = 0")
    suspend fun getActiveHabits(): List<Habit>

    @Query("SELECT * FROM habit_entries")
    suspend fun getAllEntries(): List<HabitEntry>

    @Query("SELECT * FROM review_settings WHERE id = 0")
    fun observeReviewSettings(): Flow<ReviewSettings?>

    @Query("SELECT * FROM review_settings WHERE id = 0")
    suspend fun getReviewSettings(): ReviewSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveReviewSettings(settings: ReviewSettings)

    @Insert
    suspend fun insertHabit(habit: Habit): Long

    @Update
    suspend fun updateHabit(habit: Habit)

    /** Answers are removed with it through the foreign key cascade. */
    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabit(id: Long)

    /** The unique (habitId, date) index makes this replace an existing answer for that day. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: HabitEntry)

    @Query("DELETE FROM habit_entries WHERE habitId = :habitId AND date = :date")
    suspend fun deleteEntry(habitId: Long, date: LocalDate)
}

