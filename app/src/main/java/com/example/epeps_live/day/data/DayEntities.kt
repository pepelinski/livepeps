package com.example.epeps_live.day.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** What a block of the day can be connected to. */
enum class DayLinkType { HABIT, TASK, GOAL }

/**
 * A day layout: an ordered list of blocks. A **base** layout is a whole day ("Weekday", "Weekend"); an **add-on** is a few
 * extra blocks that are merged into the base on the weekdays it is assigned to ("Sport", "Cold dip", "Cooking").
 */
@Entity(tableName = "day_presets")
data class DayPreset(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(defaultValue = "0") val isAddon: Boolean = false,
)

/**
 * One block of a layout: from [startMinutes] (minutes after midnight) to [endMinutes] (-1 = no end), with a title and a
 * colour (palette index, -1 = none). What it is connected to lives in [DayBlockLink].
 */
@Entity(
    tableName = "day_blocks",
    foreignKeys = [ForeignKey(entity = DayPreset::class, parentColumns = ["id"], childColumns = ["presetId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("presetId")],
)
data class DayBlock(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val presetId: Long,
    val startMinutes: Int,
    @ColumnInfo(defaultValue = "-1") val endMinutes: Int = -1,
    val title: String,
    @ColumnInfo(defaultValue = "-1") val colorIndex: Int = -1,
)

/** A habit, task or goal a block is connected to: answering the block answers it. */
@Entity(
    tableName = "day_block_links",
    foreignKeys = [ForeignKey(entity = DayBlock::class, parentColumns = ["id"], childColumns = ["blockId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("blockId")],
)
data class DayBlockLink(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val blockId: Long,
    val type: DayLinkType,
    val targetId: Long,
)

/**
 * A phase of life with its own weekly plan, such as "Exam period" or "Lectures". It is active between [startDate] and
 * [endDate] (either may be empty = open ended). Where several match, the one that started last wins; a phase without
 * dates is the fallback for days no dated phase covers.
 */
@Entity(tableName = "day_phases")
data class DayPhase(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
)

/** The base layout a phase uses on a weekday (1 = Monday ... 7 = Sunday). */
@Entity(
    tableName = "day_phase_plan",
    primaryKeys = ["phaseId", "weekday"],
    foreignKeys = [
        ForeignKey(entity = DayPhase::class, parentColumns = ["id"], childColumns = ["phaseId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = DayPreset::class, parentColumns = ["id"], childColumns = ["presetId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("presetId")],
)
data class DayPhasePlan(
    val phaseId: Long,
    val weekday: Int,
    val presetId: Long,
)

/** An add-on layout a phase merges into the day on a weekday. A weekday can have several. */
@Entity(
    tableName = "day_phase_addons",
    primaryKeys = ["phaseId", "weekday", "presetId"],
    foreignKeys = [
        ForeignKey(entity = DayPhase::class, parentColumns = ["id"], childColumns = ["phaseId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = DayPreset::class, parentColumns = ["id"], childColumns = ["presetId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("presetId")],
)
data class DayPhaseAddon(
    val phaseId: Long,
    val weekday: Int,
    val presetId: Long,
)

/** A different base layout for one particular date, chosen on that day. 0 = no plan at all that day. */
@Entity(tableName = "day_overrides")
data class DayOverride(
    @PrimaryKey val date: LocalDate,
    val presetId: Long,
)

/** The answer to a block on a date: DONE or NO (no row = still open). */
@Entity(
    tableName = "day_block_states",
    primaryKeys = ["date", "blockId"],
    foreignKeys = [ForeignKey(entity = DayBlock::class, parentColumns = ["id"], childColumns = ["blockId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("blockId")],
)
data class DayBlockStateRow(
    val date: LocalDate,
    val blockId: Long,
    val state: String,
)

@Dao
abstract class DayDao {
    @Query("SELECT * FROM day_presets ORDER BY name COLLATE NOCASE")
    abstract fun observePresets(): Flow<List<DayPreset>>

    @Query("SELECT * FROM day_presets WHERE id = :id")
    abstract suspend fun getPreset(id: Long): DayPreset?

    @Query("SELECT * FROM day_presets WHERE id = :id")
    abstract fun observePreset(id: Long): Flow<DayPreset?>

    @Insert
    abstract suspend fun insertPreset(preset: DayPreset): Long

    @Update
    abstract suspend fun updatePreset(preset: DayPreset)

    @Query("DELETE FROM day_presets WHERE id = :id")
    abstract suspend fun deletePresetRow(id: Long)

    @Query("DELETE FROM day_overrides WHERE presetId = :presetId")
    abstract suspend fun deleteOverridesOf(presetId: Long)

    /** The layout goes together with its blocks, links, answers and every weekday of a phase that used it (cascade), and the dates that chose it. */
    @Transaction
    open suspend fun deletePreset(id: Long) {
        deleteOverridesOf(id)
        deletePresetRow(id)
    }

    @Query("SELECT * FROM day_blocks WHERE presetId = :presetId ORDER BY startMinutes, id")
    abstract fun observeBlocks(presetId: Long): Flow<List<DayBlock>>

    @Query("SELECT * FROM day_blocks WHERE presetId IN (:presetIds) ORDER BY startMinutes, id")
    abstract fun observeBlocksOf(presetIds: List<Long>): Flow<List<DayBlock>>

    @Query("SELECT * FROM day_blocks WHERE presetId = :presetId ORDER BY startMinutes, id")
    abstract suspend fun getBlocks(presetId: Long): List<DayBlock>

    @Insert
    abstract suspend fun insertBlock(block: DayBlock): Long

    @Update
    abstract suspend fun updateBlock(block: DayBlock)

    @Query("DELETE FROM day_blocks WHERE id = :id")
    abstract suspend fun deleteBlock(id: Long)

    @Query("SELECT l.* FROM day_block_links l JOIN day_blocks b ON b.id = l.blockId WHERE b.presetId = :presetId")
    abstract fun observeLinks(presetId: Long): Flow<List<DayBlockLink>>

    @Query("SELECT l.* FROM day_block_links l JOIN day_blocks b ON b.id = l.blockId WHERE b.presetId IN (:presetIds)")
    abstract fun observeLinksOf(presetIds: List<Long>): Flow<List<DayBlockLink>>

    @Query("SELECT l.* FROM day_block_links l JOIN day_blocks b ON b.id = l.blockId WHERE b.presetId = :presetId")
    abstract suspend fun getLinks(presetId: Long): List<DayBlockLink>

    @Insert
    abstract suspend fun insertLinks(links: List<DayBlockLink>)

    @Query("DELETE FROM day_block_links WHERE blockId = :blockId")
    abstract suspend fun deleteLinksOf(blockId: Long)

    /** Saves a block and replaces its links with [links] (type and target), all or nothing. Returns the block id. */
    @Transaction
    open suspend fun saveBlock(block: DayBlock, links: List<Pair<DayLinkType, Long>>): Long {
        val id = if (block.id == 0L) insertBlock(block) else block.id.also { updateBlock(block) }
        deleteLinksOf(id)
        insertLinks(links.map { (type, target) -> DayBlockLink(blockId = id, type = type, targetId = target) })
        return id
    }

    /** A copy of a layout with all its blocks and their links, under a new name. Returns the new layout's id. */
    @Transaction
    open suspend fun duplicatePreset(presetId: Long, newName: String): Long {
        val original = getPreset(presetId)
        val copy = insertPreset(DayPreset(name = newName, isAddon = original?.isAddon ?: false))
        val links = getLinks(presetId).groupBy { it.blockId }
        for (block in getBlocks(presetId)) {
            val newBlock = insertBlock(block.copy(id = 0, presetId = copy))
            insertLinks(links[block.id].orEmpty().map { it.copy(id = 0, blockId = newBlock) })
        }
        return copy
    }

    // Phases and their weekly plans

    @Query("SELECT * FROM day_phases ORDER BY startDate IS NULL, startDate, id")
    abstract fun observePhases(): Flow<List<DayPhase>>

    @Query("SELECT * FROM day_phases WHERE id = :id")
    abstract fun observePhase(id: Long): Flow<DayPhase?>

    @Insert
    abstract suspend fun insertPhase(phase: DayPhase): Long

    @Update
    abstract suspend fun updatePhase(phase: DayPhase)

    @Query("SELECT * FROM day_phases WHERE id = :id")
    abstract suspend fun getPhase(id: Long): DayPhase?

    @Query("DELETE FROM day_phases WHERE id = :id")
    abstract suspend fun deletePhase(id: Long)

    @Query("SELECT * FROM day_phase_plan")
    abstract fun observePhasePlan(): Flow<List<DayPhasePlan>>

    @Query("SELECT * FROM day_phase_plan WHERE phaseId = :phaseId")
    abstract suspend fun getPhasePlan(phaseId: Long): List<DayPhasePlan>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertPhasePlan(entry: DayPhasePlan)

    @Query("DELETE FROM day_phase_plan WHERE phaseId = :phaseId AND weekday = :weekday")
    abstract suspend fun deletePhasePlan(phaseId: Long, weekday: Int)

    @Query("SELECT * FROM day_phase_addons")
    abstract fun observePhaseAddons(): Flow<List<DayPhaseAddon>>

    @Query("SELECT * FROM day_phase_addons WHERE phaseId = :phaseId")
    abstract suspend fun getPhaseAddons(phaseId: Long): List<DayPhaseAddon>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertPhaseAddon(entry: DayPhaseAddon)

    @Query("DELETE FROM day_phase_addons WHERE phaseId = :phaseId AND weekday = :weekday AND presetId = :presetId")
    abstract suspend fun deletePhaseAddon(phaseId: Long, weekday: Int, presetId: Long)

    /** A copy of a phase with its whole weekly plan and add-ons, under a new name and without dates. */
    @Transaction
    open suspend fun duplicatePhase(phaseId: Long, newName: String): Long {
        val copy = insertPhase(DayPhase(name = newName))
        getPhasePlan(phaseId).forEach { upsertPhasePlan(it.copy(phaseId = copy)) }
        getPhaseAddons(phaseId).forEach { insertPhaseAddon(it.copy(phaseId = copy)) }
        return copy
    }

    @Query("SELECT * FROM day_overrides")
    abstract fun observeOverrides(): Flow<List<DayOverride>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertOverride(override: DayOverride)

    @Query("DELETE FROM day_overrides WHERE date = :date")
    abstract suspend fun deleteOverride(date: LocalDate)

    @Query("SELECT * FROM day_block_states WHERE date = :date")
    abstract fun observeStates(date: LocalDate): Flow<List<DayBlockStateRow>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertState(row: DayBlockStateRow)

    @Query("DELETE FROM day_block_states WHERE date = :date AND blockId = :blockId")
    abstract suspend fun deleteState(date: LocalDate, blockId: Long)
}

class DayRepository(private val dao: DayDao) {
    fun observePresets(): Flow<List<DayPreset>> = dao.observePresets()
    fun observePreset(id: Long): Flow<DayPreset?> = dao.observePreset(id)
    fun observeBlocks(presetId: Long): Flow<List<DayBlock>> = dao.observeBlocks(presetId)
    fun observeBlocksOf(presetIds: List<Long>): Flow<List<DayBlock>> = dao.observeBlocksOf(presetIds)
    fun observeLinks(presetId: Long): Flow<List<DayBlockLink>> = dao.observeLinks(presetId)
    fun observeLinksOf(presetIds: List<Long>): Flow<List<DayBlockLink>> = dao.observeLinksOf(presetIds)
    fun observePhases(): Flow<List<DayPhase>> = dao.observePhases()
    fun observePhase(id: Long): Flow<DayPhase?> = dao.observePhase(id)
    fun observePhasePlan(): Flow<List<DayPhasePlan>> = dao.observePhasePlan()
    fun observePhaseAddons(): Flow<List<DayPhaseAddon>> = dao.observePhaseAddons()
    fun observeOverrides(): Flow<List<DayOverride>> = dao.observeOverrides()
    fun observeStates(date: LocalDate): Flow<List<DayBlockStateRow>> = dao.observeStates(date)

    suspend fun createPreset(name: String, isAddon: Boolean): Long =
        dao.insertPreset(DayPreset(name = name.trim().ifBlank { if (isAddon) "New add-on" else "New layout" }, isAddon = isAddon))

    suspend fun renamePreset(id: Long, name: String) {
        dao.getPreset(id)?.let { dao.updatePreset(it.copy(name = name)) }
    }

    suspend fun setAddon(id: Long, isAddon: Boolean) {
        dao.getPreset(id)?.let { dao.updatePreset(it.copy(isAddon = isAddon)) }
    }

    suspend fun duplicatePreset(id: Long, newName: String): Long = dao.duplicatePreset(id, newName)
    suspend fun deletePreset(id: Long) = dao.deletePreset(id)

    suspend fun saveBlock(block: DayBlock, links: List<Pair<DayLinkType, Long>>): Long = dao.saveBlock(block, links)
    suspend fun deleteBlock(id: Long) = dao.deleteBlock(id)

    suspend fun createPhase(name: String): Long = dao.insertPhase(DayPhase(name = name.trim().ifBlank { "New phase" }))
    suspend fun updatePhase(phase: DayPhase) = dao.updatePhase(phase)
    suspend fun deletePhase(id: Long) = dao.deletePhase(id)
    suspend fun duplicatePhase(id: Long, newName: String): Long = dao.duplicatePhase(id, newName)

    /** The base layout of a phase's weekday; [presetId] null clears it. */
    suspend fun setPlan(phaseId: Long, weekday: Int, presetId: Long?) {
        if (presetId == null) dao.deletePhasePlan(phaseId, weekday) else dao.upsertPhasePlan(DayPhasePlan(phaseId, weekday, presetId))
    }

    suspend fun setAddon(phaseId: Long, weekday: Int, presetId: Long, on: Boolean) {
        if (on) dao.insertPhaseAddon(DayPhaseAddon(phaseId, weekday, presetId)) else dao.deletePhaseAddon(phaseId, weekday, presetId)
    }

    /** [presetId] null goes back to the plan; 0 means no plan for that date. */
    suspend fun setOverride(date: LocalDate, presetId: Long?) {
        if (presetId == null) dao.deleteOverride(date) else dao.upsertOverride(DayOverride(date, presetId))
    }

    /** [state] null clears the answer. */
    suspend fun setState(date: LocalDate, blockId: Long, state: String?) {
        if (state == null) dao.deleteState(date, blockId) else dao.upsertState(DayBlockStateRow(date, blockId, state))
    }
}
