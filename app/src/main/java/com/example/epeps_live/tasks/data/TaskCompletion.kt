package com.example.epeps_live.tasks.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * One time a task was marked done: the day, and whether it was already overdue at that moment. The history behind the
 * task score; it goes with the task when the task is deleted.
 */
@Entity(
    tableName = "task_completions",
    foreignKeys = [ForeignKey(entity = Task::class, parentColumns = ["id"], childColumns = ["taskId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("taskId")],
)
data class TaskCompletion(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val doneOn: LocalDate,
    @ColumnInfo(defaultValue = "0") val late: Boolean = false,
)
