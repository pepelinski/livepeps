package com.example.epeps_live.habits.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

/** The single row of review settings (id is always 0). Missing row means these defaults. */
@Entity(tableName = "review_settings")
data class ReviewSettings(
    @PrimaryKey val id: Int = 0,
    val enabled: Boolean = false,
    /** ISO day of week: 1 = Monday ... 7 = Sunday. */
    val dayOfWeek: Int = 7,
    /** Minutes after midnight, e.g. 1140 = 19:00. */
    val minutes: Int = 19 * 60,
    /** Days between reviews, and how far back the review looks: 7, 14 or 30. */
    val intervalDays: Int = 7,
    val lastReviewDate: LocalDate? = null,
)
