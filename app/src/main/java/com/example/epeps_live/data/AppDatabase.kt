package com.example.epeps_live.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.epeps_live.habits.data.Habit
import com.example.epeps_live.habits.data.HabitDao
import com.example.epeps_live.habits.data.HabitEntry
import com.example.epeps_live.habits.data.ReviewSettings
import java.time.LocalDate

/**
 * The single app-wide database. Every function adds its entities here.
 * Schema changes need a version bump plus a migration; exported schemas live in app/schemas.
 */
@Database(
    entities = [Habit::class, HabitEntry::class, ReviewSettings::class],
    version = 4,
    autoMigrations = [
        AutoMigration(from = 1, to = 2), // habits.archivedAt
        AutoMigration(from = 2, to = 3), // habits.reminderSilent, reminderIntervalDays, lastReminderDate
        AutoMigration(from = 3, to = 4), // new table review_settings
    ],
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "epeps_live.db",
                ).build().also { instance = it }
            }
    }
}

class Converters {
    @TypeConverter
    fun fromEpochDay(value: Long?): LocalDate? = value?.let(LocalDate::ofEpochDay)

    @TypeConverter
    fun toEpochDay(date: LocalDate?): Long? = date?.toEpochDay()
}
