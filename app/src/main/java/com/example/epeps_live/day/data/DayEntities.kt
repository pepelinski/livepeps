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

/** A day layout, such as "Study day" or "Sport day": an ordered list of blocks. */
@Entity(tableName = "day_presets")
data class DayPreset(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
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

/** Which layout a weekday uses by default (1 = Monday ... 7 = Sunday). */
@Entity(tableName = "day_plan")
data class DayPlanEntry(
    @PrimaryKey val weekday: Int,
    val presetId: Long,
)

/** A different layout for one particular date, chosen on that day. */
@Entity(tableName = "day_overrides")
data class DayOverride(
    @PrimaryKey val date: LocalDate,
    /** 0 = no plan at all that day. */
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

    @Query("DELETE FROM day_plan WHERE presetId = :presetId")
    abstract suspend fun deletePlanOf(presetId: Long)

    @Query("DELETE FROM day_overrides WHERE presetId = :presetId")
    abstract suspend fun deleteOverridesOf(presetId: Long)

    /** The preset goes together with its blocks, links and answers (cascade), and every weekday or date that used it. */
    @Transaction
    open suspend fun deletePreset(id: Long) {
        deletePlanOf(id)
        deleteOverridesOf(id)
        deletePresetRow(id)
    }

    @Query("SELECT * FROM day_blocks WHERE presetId = :presetId ORDER BY startMinutes, id")
    abstract fun observeBlocks(presetId: Long): Flow<List<DayBlock>>

    @Query("SELECT * FROM day_blocks WHERE presetId = :presetId ORDER BY startMinutes, id")
    abstract suspend fun getBlocks(presetId: Long): List<DayBlock>

    @Query("SELECT COUNT(*) FROM day_blocks WHERE presetId = :presetId")
    abstract suspend fun countBlocks(presetId: Long): Int

    @Insert
    abstract suspend fun insertBlock(block: DayBlock): Long

    @Update
    abstract suspend fun updateBlock(block: DayBlock)

    @Query("DELETE FROM day_blocks WHERE id = :id")
    abstract suspend fun deleteBlock(id: Long)

    @Query("SELECT l.* FROM day_block_links l JOIN day_blocks b ON b.id = l.blockId WHERE b.presetId = :presetId")
    abstract fun observeLinks(presetId: Long): Flow<List<DayBlockLink>>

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

    /** A copy of a preset with all its blocks and their links, under a new name. Returns the new preset's id. */
    @Transaction
    open suspend fun duplicatePreset(presetId: Long, newName: String): Long {
        val copy = insertPreset(DayPreset(name = newName))
        val links = getLinks(presetId).groupBy { it.blockId }
        for (block in getBlocks(presetId)) {
            val newBlock = insertBlock(block.copy(id = 0, presetId = copy))
            insertLinks(links[block.id].orEmpty().map { it.copy(id = 0, blockId = newBlock) })
        }
        return copy
    }

    @Query("SELECT * FROM day_plan")
    abstract fun observePlan(): Flow<List<DayPlanEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsertPlan(entry: DayPlanEntry)

    @Query("DELETE FROM day_plan WHERE weekday = :weekday")
    abstract suspend fun deletePlan(weekday: Int)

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
    fun observeLinks(presetId: Long): Flow<List<DayBlockLink>> = dao.observeLinks(presetId)
    fun observePlan(): Flow<List<DayPlanEntry>> = dao.observePlan()
    fun observeOverrides(): Flow<List<DayOverride>> = dao.observeOverrides()
    fun observeStates(date: LocalDate): Flow<List<DayBlockStateRow>> = dao.observeStates(date)

    suspend fun createPreset(name: String): Long = dao.insertPreset(DayPreset(name = name.trim().ifBlank { "New layout" }))
    suspend fun renamePreset(id: Long, name: String) {
        dao.getPreset(id)?.let { dao.updatePreset(it.copy(name = name)) }
    }
    suspend fun duplicatePreset(id: Long, newName: String): Long = dao.duplicatePreset(id, newName)
    suspend fun deletePreset(id: Long) = dao.deletePreset(id)

    suspend fun saveBlock(block: DayBlock, links: List<Pair<DayLinkType, Long>>): Long = dao.saveBlock(block, links)
    suspend fun deleteBlock(id: Long) = dao.deleteBlock(id)

    /** [presetId] null clears the weekday. */
    suspend fun setPlan(weekday: Int, presetId: Long?) {
        if (presetId == null) dao.deletePlan(weekday) else dao.upsertPlan(DayPlanEntry(weekday, presetId))
    }

    /** [presetId] null goes back to the weekday's layout; 0 means no plan for that date. */
    suspend fun setOverride(date: LocalDate, presetId: Long?) {
        if (presetId == null) dao.deleteOverride(date) else dao.upsertOverride(DayOverride(date, presetId))
    }

    /** [state] null clears the answer. */
    suspend fun setState(date: LocalDate, blockId: Long, state: String?) {
        if (state == null) dao.deleteState(date, blockId) else dao.upsertState(DayBlockStateRow(date, blockId, state))
    }
}
