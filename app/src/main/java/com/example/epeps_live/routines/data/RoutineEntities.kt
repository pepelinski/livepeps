package com.example.epeps_live.routines.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.epeps_live.exercises.data.Exercise
import com.example.epeps_live.exercises.data.ExerciseKind

/**
 * An ordered list of exercises that is stepped through on its own screen. [category] is free text (Cardio,
 * Strength, Stretching, ...) used to group routines on the Routines screen; new ones start as [DEFAULT_CATEGORY].
 */
@Entity(tableName = "routines")
data class Routine(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(defaultValue = DEFAULT_CATEGORY) val category: String = DEFAULT_CATEGORY,
    /** Timed steps start by themselves and the next step follows when one ends (with the rest between them). */
    @ColumnInfo(defaultValue = "0") val autoRun: Boolean = false,
) {
    companion object {
        const val DEFAULT_CATEGORY = "General"
    }
}

/**
 * One step of a routine: a library exercise and how much of it to do ([amount] is reps or seconds, following
 * the exercise's kind). Deleting the exercise from the library removes it from every routine.
 */
@Entity(
    tableName = "routine_steps",
    primaryKeys = ["routineId", "position"],
    foreignKeys = [
        ForeignKey(entity = Routine::class, parentColumns = ["id"], childColumns = ["routineId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Exercise::class, parentColumns = ["id"], childColumns = ["exerciseId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("exerciseId")],
)
data class RoutineStep(
    val routineId: Long,
    /** 0-based, contiguous. */
    val position: Int,
    val exerciseId: Long,
    val amount: Int,
    /** Seconds of rest after this step; only used when the routine runs automatically. */
    @ColumnInfo(defaultValue = "0") val restAfter: Int = 0,
)

/** A step joined with its exercise, ready to show and to run. */
data class StepRow(
    val position: Int,
    val exerciseId: Long,
    val amount: Int,
    val name: String,
    val kind: ExerciseKind,
    val restAfter: Int = 0,
    val description: String = "",
)

data class RoutineSummary(
    @Embedded val routine: Routine,
    val stepCount: Int,
)
