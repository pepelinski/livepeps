package com.example.epeps_live.exercises.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** An exercise is counted either in repetitions or as a duration. */
enum class ExerciseKind { REPS, TIMED }

/**
 * One entry of the exercise library, the shared resource that routines and the workout gambler draw from.
 * [minValue] and [maxValue] are repetitions for [ExerciseKind.REPS] and seconds for [ExerciseKind.TIMED]; the
 * gambler picks its random amount from that range. [category] and [equipment] are free text, so the owner
 * can invent their own ("Functional", "Stretch", "Balance", ...); "None" means no equipment.
 */
@Entity(tableName = "exercises")
data class Exercise(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val kind: ExerciseKind,
    val minValue: Int,
    val maxValue: Int,
    val equipment: String = NO_EQUIPMENT,
    /** Optional: the starting position and what moves how, as short as possible. */
    @ColumnInfo(defaultValue = "''") val description: String = "",
) {
    companion object {
        const val NO_EQUIPMENT = "None"
    }
}

/**
 * The single row of sport settings (id is always 0). Remembers which built-in content the phone has received:
 * [starterLoaded] is the original flag from before packs had versions, [starterVersion] the newest pack applied.
 */
@Entity(tableName = "sport_settings")
data class SportSettings(
    @PrimaryKey val id: Int = 0,
    val starterLoaded: Boolean = false,
    @ColumnInfo(defaultValue = "0") val starterVersion: Int = 0,
)
