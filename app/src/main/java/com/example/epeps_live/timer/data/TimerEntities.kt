package com.example.epeps_live.timer.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

/** A saved interval timer: every round uses these times unless a [RoundOverride] says otherwise. */
@Entity(tableName = "timer_presets")
data class TimerPreset(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val workSeconds: Int = 30,
    val restSeconds: Int = 10,
    val rounds: Int = 8,
    /** Countdown before the first round; 0 = start immediately. */
    val getReadySeconds: Int = 5,
    val sound: Boolean = true,
    val vibration: Boolean = true,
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
