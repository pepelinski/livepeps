package com.example.epeps_live.timer.data

import com.example.epeps_live.timer.domain.Phase
import com.example.epeps_live.timer.domain.RoundTimes
import com.example.epeps_live.timer.domain.TimerPlan
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TimerRepository(private val dao: TimerDao) {
    fun observePresets(): Flow<List<TimerPreset>> = dao.observePresets()

    fun observeDraft(): Flow<TimerPreset?> = dao.observeDraft()

    fun observeOverrides(presetId: Long): Flow<List<RoundOverride>> = dao.observeOverrides(presetId)

    fun observeSettings(): Flow<TimerSettings> = dao.observeSettings().map { it ?: TimerSettings() }

    suspend fun getSettings(): TimerSettings = dao.getSettings() ?: TimerSettings()

    suspend fun saveSettings(settings: TimerSettings) = dao.saveSettings(settings.copy(id = 0))

    /** Makes sure the one draft row exists, so the form always has something to edit. */
    suspend fun ensureDraft() {
        if (dao.getDraft() == null) dao.insertPreset(TimerPreset(name = "Timer", isDraft = true))
    }

    suspend fun getDraft(): TimerPreset? = dao.getDraft()

    suspend fun updatePreset(preset: TimerPreset) = dao.updatePreset(preset)

    suspend fun deletePreset(id: Long) = dao.deletePreset(id)

    suspend fun loadPreset(id: Long) = dao.loadIntoDraft(id)

    suspend fun saveDraftAsPreset(name: String) = dao.saveDraftAsPreset(name.trim())

    /** Both times null means the round follows the defaults again, so its row is removed. */
    suspend fun setRoundTimes(presetId: Long, roundNumber: Int, work: Int?, rest: Int?) {
        if (work == null && rest == null) dao.deleteOverride(presetId, roundNumber)
        else dao.upsertOverride(RoundOverride(presetId, roundNumber, work, rest))
    }

    /** The phases a preset (or the draft) expands to, or null if it no longer exists. */
    suspend fun buildPlan(presetId: Long): List<Phase>? {
        val preset = dao.getPreset(presetId) ?: return null
        val overrides = dao.getOverrides(presetId).associate { it.roundNumber to RoundTimes(it.workSeconds, it.restSeconds) }
        return plan(preset, overrides)
    }

    companion object {
        fun plan(preset: TimerPreset, overrides: Map<Int, RoundTimes>): List<Phase> =
            TimerPlan.build(preset.workSeconds, preset.restSeconds, preset.rounds, preset.getReadySeconds, overrides)
    }
}
