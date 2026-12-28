package com.example.epeps_live.settings.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import com.example.epeps_live.feedback.MessageFrequency
import com.example.epeps_live.feedback.MessageKind
import com.example.epeps_live.feedback.MessagePools
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** One app-wide setting by name, kept as text. Being in the database, settings travel with a backup. */
@Entity(tableName = "app_settings")
data class AppSetting(
    @PrimaryKey val key: String,
    val value: String,
)

/** A line of a message kind the owner wrote (or kept from the built-in ones when editing). [kind] is a [MessageKind] name. */
@Entity(tableName = "message_lines")
data class MessageLine(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: String,
    val text: String,
)

@Dao
abstract class SettingsDao {
    @Query("SELECT * FROM app_settings")
    abstract fun observeSettings(): Flow<List<AppSetting>>

    @Query("SELECT * FROM app_settings")
    abstract suspend fun getSettings(): List<AppSetting>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun putSetting(setting: AppSetting)

    @Query("DELETE FROM app_settings WHERE `key` = :key")
    abstract suspend fun deleteSetting(key: String)

    @Query("SELECT * FROM message_lines ORDER BY id")
    abstract fun observeLines(): Flow<List<MessageLine>>

    @Query("SELECT * FROM message_lines ORDER BY id")
    abstract suspend fun getLines(): List<MessageLine>

    @Insert
    abstract suspend fun insertLines(lines: List<MessageLine>)

    @Query("DELETE FROM message_lines WHERE kind = :kind")
    abstract suspend fun deleteLinesOf(kind: String)

    /** Replaces all lines of a kind with [texts] (none = back to the built-in ones). */
    @Transaction
    open suspend fun replaceLines(kind: String, texts: List<String>) {
        deleteLinesOf(kind)
        insertLines(texts.map { MessageLine(kind = kind, text = it) })
    }
}

/** Settings and the owner's own message lines. */
class SettingsRepository(private val dao: SettingsDao) {
    private fun pools(settings: List<AppSetting>, lines: List<MessageLine>): MessagePools {
        val frequency = settings.firstOrNull { it.key == KEY_FREQUENCY }?.value
            ?.let { name -> MessageFrequency.entries.firstOrNull { it.name == name } } ?: MessageFrequency.OFTEN
        val custom = lines.groupBy({ line -> MessageKind.entries.firstOrNull { it.name == line.kind } }, { it.text })
            .filterKeys { it != null }.mapKeys { it.key!! }
        return MessagePools(frequency, custom)
    }

    fun observePools(): Flow<MessagePools> = combine(dao.observeSettings(), dao.observeLines(), ::pools)

    suspend fun loadPools(): MessagePools = pools(dao.getSettings(), dao.getLines())

    suspend fun setFrequency(frequency: MessageFrequency) = dao.putSetting(AppSetting(KEY_FREQUENCY, frequency.name))

    /** Saves the lines of a kind; an empty list removes the owner's lines so the built-in ones are used again. */
    suspend fun saveLines(kind: MessageKind, texts: List<String>) = dao.replaceLines(kind.name, texts.map { it.trim() }.filter { it.isNotEmpty() })

    suspend fun resetLines(kind: MessageKind) = dao.deleteLinesOf(kind.name)

    /** A whole-number setting, or [default] when it was never set. */
    fun observeInt(key: String, default: Int): Flow<Int> =
        dao.observeSettings().map { list -> list.firstOrNull { it.key == key }?.value?.toIntOrNull() ?: default }

    suspend fun putInt(key: String, value: Int) = dao.putSetting(AppSetting(key, value.toString()))

    companion object {
        const val KEY_FREQUENCY = "message_frequency"
        const val KEY_MORNING_END = "daypart_morning_end"
        const val KEY_MIDDAY_END = "daypart_midday_end"
    }
}
