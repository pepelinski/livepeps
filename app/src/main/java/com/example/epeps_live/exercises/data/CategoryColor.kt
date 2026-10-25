package com.example.epeps_live.exercises.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The colour of a category, by name. One table serves both the exercise library and the routines, so "Cardio" is
 * the same colour in both. [name] is stored in lower case; [colorIndex] is a position in the colour palette.
 */
@Entity(tableName = "category_colors")
data class CategoryColor(
    @PrimaryKey val name: String,
    val colorIndex: Int,
)

@Dao
abstract class CategoryColorDao {
    @Query("SELECT * FROM category_colors")
    abstract fun observeAll(): Flow<List<CategoryColor>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsert(color: CategoryColor)

    @Query("DELETE FROM category_colors WHERE name = :name")
    abstract suspend fun delete(name: String)
}

class CategoryColorRepository(private val dao: CategoryColorDao) {
    /** Category name (lower case) to palette index. */
    fun observe(): Flow<Map<String, Int>> = dao.observeAll().map { rows -> rows.associate { it.name to it.colorIndex } }

    /** [colorIndex] below zero clears the colour. */
    suspend fun set(category: String, colorIndex: Int) {
        val key = key(category)
        if (colorIndex < 0) dao.delete(key) else dao.upsert(CategoryColor(key, colorIndex))
    }

    companion object {
        /** Categories match ignoring case and surrounding spaces. */
        fun key(category: String): String = category.trim().lowercase()

        /** The palette index for [category] in [colors], or -1 (no colour). */
        fun lookup(colors: Map<String, Int>, category: String): Int = colors[key(category)] ?: -1
    }
}
