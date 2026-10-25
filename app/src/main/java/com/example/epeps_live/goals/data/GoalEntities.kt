package com.example.epeps_live.goals.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * Something to do a number of times per week, such as "run 3 times". No day is due; only the count within the
 * Monday-to-Sunday week matters. The optional nudge is one notification on [nudgeWeekday] (1 = Monday) at [nudgeMinutes],
 * sent only when the target is at risk.
 */
@Entity(tableName = "goals")
data class Goal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String = "",
    @ColumnInfo(defaultValue = "3") val targetPerWeek: Int = 3,
    @ColumnInfo(defaultValue = "-1") val colorIndex: Int = -1,
    @ColumnInfo(defaultValue = "0") val nudgeEnabled: Boolean = false,
    @ColumnInfo(defaultValue = "5") val nudgeWeekday: Int = 5,
    @ColumnInfo(defaultValue = "1020") val nudgeMinutes: Int = 17 * 60,
    val createdOn: LocalDate,
)

/** One day on which a goal was done; at most one per goal and day. */
@Entity(
    tableName = "goal_completions",
    foreignKeys = [ForeignKey(entity = Goal::class, parentColumns = ["id"], childColumns = ["goalId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("goalId", "date", unique = true)],
)
data class GoalCompletion(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    val date: LocalDate,
)
