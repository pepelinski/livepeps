package com.example.epeps_live.habits.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/** DO: yes continues the streak. AVOID: no continues the streak ("days without"). */
enum class HabitMode { DO, AVOID }

/**
 * YES_NO: a daily question. QUANTITY: an amount per day against a target (DO = at least, AVOID = at most); the amount is
 * turned into the usual yes / no by `QuantityRules`.
 */
enum class HabitType { YES_NO, QUANTITY }

/** Neutral result of a day, so streak code is identical for DO and AVOID habits. */
enum class Outcome { SUCCESS, FAILURE }

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val question: String,
    val mode: HabitMode,
    val type: HabitType = HabitType.YES_NO,
    val reminderEnabled: Boolean = false,
    /** Minutes after midnight, e.g. 480 = 08:00. */
    val reminderMinutes: Int = 8 * 60,
    /** Bitmask, bit 0 = Monday ... bit 6 = Sunday. */
    val reminderDays: Int = 0b1111111,
    val createdAt: LocalDate,
    /** Archived means "goal achieved": hidden from daily use, history kept, reminders off. */
    val archived: Boolean = false,
    val archivedAt: LocalDate? = null,
    /** Notification still appears on screen but never makes a sound or vibrates. */
    @ColumnInfo(defaultValue = "0") val reminderSilent: Boolean = false,
    /** Tapering: minimum days between reminders. 1 = every selected day. */
    @ColumnInfo(defaultValue = "1") val reminderIntervalDays: Int = 1,
    /** Day the last reminder was due; the next one is counted from here when tapering. */
    val lastReminderDate: LocalDate? = null,
    /** Position in the colour palette, or -1 for no colour. Shown on the habit's card and as its notification accent. */
    @ColumnInfo(defaultValue = "-1") val colorIndex: Int = -1,
    /** QUANTITY only: the amount per day to reach (DO) or not to pass (AVOID). */
    @ColumnInfo(defaultValue = "1") val target: Int = 1,
    /** QUANTITY only: what is counted, e.g. "glasses". */
    @ColumnInfo(defaultValue = "''") val unit: String = "",
    /** Reminders get rarer by themselves as the streak grows (see `ReminderFade`). */
    @ColumnInfo(defaultValue = "0") val reminderFade: Boolean = false,
    /** The minimum days between reminders that fading asks for right now; 1 = no fading yet. Kept up to date by the app. */
    @ColumnInfo(defaultValue = "1") val fadeIntervalDays: Int = 1,
    /** 0: the reminder asks about today. -1: it asks about yesterday (something done late in the evening, answered the next morning). */
    @ColumnInfo(defaultValue = "0") val reminderDayOffset: Int = 0,
)

/** Days between reminders: the manual setting, or what fading asks for when that is larger. */
fun Habit.effectiveIntervalDays(): Int = if (reminderFade) maxOf(reminderIntervalDays, fadeIntervalDays) else reminderIntervalDays

/** Everything the user can configure about a habit's reminder, edited as one unit. */
data class ReminderSettings(
    val enabled: Boolean,
    val minutes: Int,
    val days: Int,
    val silent: Boolean,
    val intervalDays: Int,
    val fade: Boolean = false,
    val askAboutYesterday: Boolean = false,
)

fun Habit.reminderSettings() = ReminderSettings(
    enabled = reminderEnabled,
    minutes = reminderMinutes,
    days = reminderDays,
    silent = reminderSilent,
    intervalDays = reminderIntervalDays,
    fade = reminderFade,
    askAboutYesterday = reminderDayOffset < 0,
)

/** One row per habit and day. No row means the day is unanswered. */
@Entity(
    tableName = "habit_entries",
    foreignKeys = [
        ForeignKey(
            entity = Habit::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["habitId", "date"], unique = true)],
)
data class HabitEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val date: LocalDate,
    val outcome: Outcome,
    /** The day's amount for a QUANTITY habit; null for YES_NO. */
    val value: Double? = null,
    val note: String? = null,
)


