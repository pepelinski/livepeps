package com.example.epeps_live.timer.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/**
 * A timer configuration. Rows with [isDraft] false are the saved presets. Exactly one row is the draft:
 * what the Timer tab's form edits and what Start runs. Loading a preset copies it into the draft;
 * saving copies the draft out as a preset.
 */
@Entity(tableName = "timer_presets")
data class TimerPreset(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val workSeconds: Int = 30,
    val restSeconds: Int = 10,
    val rounds: Int = 8,
    /** Countdown before the first round; 0 = start immediately. */
    val getReadySeconds: Int = 5,
    @ColumnInfo(defaultValue = "0") val isDraft: Boolean = false,
)

/**
 * Per-round adjustment. A null time means "follow the preset's default", so changing the default later
 * still moves every round that was not individually edited. [roundNumber] starts at 1.
 */
@Entity(
    tableName = "timer_round_overrides",
    primaryKeys = ["presetId", "roundNumber"],
    foreignKeys = [
        ForeignKey(
            entity = TimerPreset::class,
            parentColumns = ["id"],
            childColumns = ["presetId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class RoundOverride(
    val presetId: Long,
    val roundNumber: Int,
    val workSeconds: Int?,
    val restSeconds: Int?,
)

/** The single row of timer-wide alert settings (id is always 0). They apply to every timer. */
@Entity(tableName = "timer_settings")
data class TimerSettings(
    @PrimaryKey val id: Int = 0,
    val sound: Boolean = true,
    val vibration: Boolean = true,
)
