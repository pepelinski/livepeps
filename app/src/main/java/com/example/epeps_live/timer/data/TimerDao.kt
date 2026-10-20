package com.example.epeps_live.timer.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class TimerDao {
    /** Saved presets only; the draft is not listed. */
    @Query("SELECT * FROM timer_presets WHERE isDraft = 0 ORDER BY id")
    abstract fun observePresets(): Flow<List<TimerPreset>>

    @Query("SELECT * FROM timer_presets WHERE isDraft = 1 LIMIT 1")
    abstract fun observeDraft(): Flow<TimerPreset?>

    @Query("SELECT * FROM timer_presets WHERE isDraft = 1 LIMIT 1")
    abstract suspend fun getDraft(): TimerPreset?

    @Query("SELECT * FROM timer_presets WHERE id = :id")
    abstract suspend fun getPreset(id: Long): TimerPreset?

    @Query("SELECT * FROM timer_presets WHERE isDraft = 0 AND LOWER(name) = LOWER(:name) LIMIT 1")
    abstract suspend fun getPresetByName(name: String): TimerPreset?

    @Query("SELECT * FROM timer_round_overrides WHERE presetId = :presetId ORDER BY roundNumber")
    abstract fun observeOverrides(presetId: Long): Flow<List<RoundOverride>>

    @Query("SELECT * FROM timer_round_overrides WHERE presetId = :presetId ORDER BY roundNumber")
    abstract suspend fun getOverrides(presetId: Long): List<RoundOverride>

    @Insert
    abstract suspend fun insertPreset(preset: TimerPreset): Long

    @Update
    abstract suspend fun updatePreset(preset: TimerPreset)

    /** Round overrides are removed with it through the foreign key cascade. */
    @Query("DELETE FROM timer_presets WHERE id = :id")
    abstract suspend fun deletePreset(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertOverride(override: RoundOverride)

    @Query("DELETE FROM timer_round_overrides WHERE presetId = :presetId AND roundNumber = :roundNumber")
    abstract suspend fun deleteOverride(presetId: Long, roundNumber: Int)

    @Query("DELETE FROM timer_round_overrides WHERE presetId = :presetId")
    abstract suspend fun deleteOverrides(presetId: Long)

    @Query("SELECT * FROM timer_settings WHERE id = 0")
    abstract fun observeSettings(): Flow<TimerSettings?>

    @Query("SELECT * FROM timer_settings WHERE id = 0")
    abstract suspend fun getSettings(): TimerSettings?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun saveSettings(settings: TimerSettings)

    /** Copies a saved preset, with its per-round times, into the draft. */
    @Transaction
    open suspend fun loadIntoDraft(presetId: Long) {
        val source = getPreset(presetId) ?: return
        val draft = getDraft() ?: return
        updatePreset(source.copy(id = draft.id, name = draft.name, isDraft = true))
        deleteOverrides(draft.id)
        getOverrides(presetId).forEach { upsertOverride(it.copy(presetId = draft.id)) }
    }

    /** Saves the draft as a preset. A preset with the same name (ignoring case) is replaced. */
    @Transaction
    open suspend fun saveDraftAsPreset(name: String) {
        val draft = getDraft() ?: return
        val existing = getPresetByName(name)
        val targetId = if (existing != null) {
            updatePreset(draft.copy(id = existing.id, name = existing.name, isDraft = false))
            deleteOverrides(existing.id)
            existing.id
        } else {
            insertPreset(draft.copy(id = 0, name = name, isDraft = false))
        }
        getOverrides(draft.id).forEach { upsertOverride(it.copy(presetId = targetId)) }
    }
}
