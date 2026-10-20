package com.example.epeps_live.timer.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TimerDao {
    @Query("SELECT * FROM timer_presets ORDER BY id")
    fun observePresets(): Flow<List<TimerPreset>>

    @Query("SELECT * FROM timer_presets WHERE id = :id")
    fun observePreset(id: Long): Flow<TimerPreset?>

    @Query("SELECT * FROM timer_presets WHERE id = :id")
    suspend fun getPreset(id: Long): TimerPreset?

    @Query("SELECT * FROM timer_round_overrides WHERE presetId = :presetId ORDER BY roundNumber")
    fun observeOverrides(presetId: Long): Flow<List<RoundOverride>>

    @Query("SELECT * FROM timer_round_overrides WHERE presetId = :presetId ORDER BY roundNumber")
    suspend fun getOverrides(presetId: Long): List<RoundOverride>

    @Insert
    suspend fun insertPreset(preset: TimerPreset): Long

    @Update
    suspend fun updatePreset(preset: TimerPreset)

    /** Round overrides are removed with it through the foreign key cascade. */
    @Query("DELETE FROM timer_presets WHERE id = :id")
    suspend fun deletePreset(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOverride(override: RoundOverride)

    @Query("DELETE FROM timer_round_overrides WHERE presetId = :presetId AND roundNumber = :roundNumber")
    suspend fun deleteOverride(presetId: Long, roundNumber: Int)
}
