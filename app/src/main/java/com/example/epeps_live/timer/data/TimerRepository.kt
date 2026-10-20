package com.example.epeps_live.timer.data

import com.example.epeps_live.timer.domain.Phase
import com.example.epeps_live.timer.domain.RoundTimes
import com.example.epeps_live.timer.domain.TimerPlan
import kotlinx.coroutines.flow.Flow

class TimerRepository(private val dao: TimerDao) {
    fun observePresets(): Flow<List<TimerPreset>> = dao.observePresets()

    fun observePreset(id: Long): Flow<TimerPreset?> = dao.observePreset(id)

    fun observeOverrides(presetId: Long): Flow<List<RoundOverride>> = dao.observeOverrides(presetId)

    suspend fun createPreset(name: String): Long = dao.insertPreset(TimerPreset(name = name))

    suspend fun updatePreset(preset: TimerPreset) = dao.updatePreset(preset)

    suspend fun deletePreset(id: Long) = dao.deletePreset(id)

    /** Both times null means the round follows the defaults again, so its row is removed. */
    suspend fun setRoundTimes(presetId: Long, roundNumber: Int, work: Int?, rest: Int?) {
        if (work == null && rest == null) dao.deleteOverride(presetId, roundNumber)
        else dao.upsertOverride(RoundOverride(presetId, roundNumber, work, rest))
    }

    /** The preset together with the phases it expands to, or null if it no longer exists. */
    suspend fun buildPlan(presetId: Long): Pair<TimerPreset, List<Phase>>? {
        val preset = dao.getPreset(presetId) ?: return null
        val overrides = dao.getOverrides(presetId).associate { it.roundNumber to RoundTimes(it.workSeconds, it.restSeconds) }
        return preset to plan(preset, overrides)
    }

    companion object {
        fun plan(preset: TimerPreset, overrides: Map<Int, RoundTimes>): List<Phase> =
            TimerPlan.build(preset.workSeconds, preset.restSeconds, preset.rounds, preset.getReadySeconds, overrides)
    }
}
