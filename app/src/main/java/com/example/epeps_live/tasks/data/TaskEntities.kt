package com.example.epeps_live.tasks.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/** How a task's due moment is worked out. */
enum class TaskKind {
    /** Every N weeks on a chosen weekday. */
    WEEKLY,

    /** Every N months on a chosen day of the month (the last day when the month is shorter). */
    MONTHLY,

    /** N hours, days, weeks or months after the last time it was done. */
    AFTER_LAST,
}

enum class IntervalUnit { HOURS, DAYS, WEEKS, MONTHS }

/**
 * Something that has to be done on a repeating schedule, such as a weekly chore, a monthly bill or "train again within
 * 72 hours". It is due at [dueDate] and [dueMinutes] (the time of day); that moment is always the next one, and it stays
 * in the past (the task is overdue) until the task is done, which moves it forward. Which fields count depends on
 * [kind]: [weekday] for WEEKLY, [dayOfMonth] for MONTHLY, [unit] for AFTER_LAST; [interval] is the N of "every N" (or
 * "N after last time") for all three. For an AFTER_LAST task in hours the due time is exact to the minute, set from the
 * moment it was done.
 */
@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kind: TaskKind = TaskKind.WEEKLY,
    val interval: Int = 1,
    val unit: IntervalUnit = IntervalUnit.WEEKS,
    /** ISO day of the week, 1 = Monday ... 7 = Sunday. */
    val weekday: Int = 6,
    val dayOfMonth: Int = 1,
    val dueDate: LocalDate,
    /** The time of day it is due, in minutes after midnight (1080 = 18:00). */
    @ColumnInfo(defaultValue = "1080") val dueMinutes: Int = 18 * 60,
    val lastDone: LocalDate? = null,
    /** Whether the task is listed on the home-screen widget. */
    @ColumnInfo(defaultValue = "1") val showInWidget: Boolean = true,
    /** Palette index of the task's own colour (-1 = none). */
    @ColumnInfo(defaultValue = "-1") val colorIndex: Int = -1,
    @ColumnInfo(defaultValue = "0") val reminderEnabled: Boolean = false,
    /** Minutes after midnight the reminders are sent at. */
    @ColumnInfo(defaultValue = "540") val reminderMinutes: Int = 9 * 60,
    /** Days before the due date that a reminder is sent, comma separated: "0,1" = on the day and the day before. */
    @ColumnInfo(defaultValue = "'0,1'") val reminderOffsets: String = "0,1",
    /** Hours before the due moment that a reminder is sent, comma separated: "24,6,0" (0 = when it is due). */
    @ColumnInfo(defaultValue = "''") val reminderHours: String = "",
)

