package com.example.epeps_live.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.DeleteColumn
import androidx.room.DeleteTable
import androidx.room.migration.AutoMigrationSpec
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.epeps_live.exercises.data.CategoryColor
import com.example.epeps_live.exercises.data.CategoryColorDao
import com.example.epeps_live.exercises.data.Exercise
import com.example.epeps_live.exercises.data.ExerciseDao
import com.example.epeps_live.exercises.data.SportSettings
import com.example.epeps_live.habits.data.Habit
import com.example.epeps_live.habits.data.HabitDao
import com.example.epeps_live.habits.data.HabitEntry
import com.example.epeps_live.habits.data.ReviewSettings
import com.example.epeps_live.routines.data.Routine
import com.example.epeps_live.routines.data.RoutineDao
import com.example.epeps_live.routines.data.RoutineStep
import com.example.epeps_live.day.data.DayBlock
import com.example.epeps_live.day.data.DayBlockLink
import com.example.epeps_live.day.data.DayBlockStateRow
import com.example.epeps_live.day.data.DayDao
import com.example.epeps_live.day.data.DayOverride
import com.example.epeps_live.day.data.DayPhase
import com.example.epeps_live.day.data.DayPhaseAddon
import com.example.epeps_live.day.data.DayPhasePlan
import com.example.epeps_live.day.data.DayPreset
import com.example.epeps_live.settings.data.AppSetting
import com.example.epeps_live.settings.data.MessageLine
import com.example.epeps_live.settings.data.SettingsDao
import com.example.epeps_live.tasks.data.TaskCompletion
import com.example.epeps_live.goals.data.Goal
import com.example.epeps_live.goals.data.GoalCompletion
import com.example.epeps_live.goals.data.GoalDao
import com.example.epeps_live.tasks.data.Task
import com.example.epeps_live.workouts.data.WorkoutDao
import com.example.epeps_live.workouts.data.WorkoutLog
import com.example.epeps_live.tasks.data.TaskDao
import com.example.epeps_live.timer.data.RoundOverride
import com.example.epeps_live.timer.data.TimerDao
import com.example.epeps_live.timer.data.TimerPreset
import com.example.epeps_live.timer.data.TimerSettings
import java.time.LocalDate

/**
 * The single app-wide database. Every function adds its entities here.
 * Schema changes need a version bump plus a migration; exported schemas live in app/schemas.
 */
@Database(
    entities = [
        Habit::class, HabitEntry::class, ReviewSettings::class,
        TimerPreset::class, RoundOverride::class, TimerSettings::class,
        Exercise::class, SportSettings::class,
        Routine::class, RoutineStep::class,
        Task::class, CategoryColor::class,
        Goal::class, GoalCompletion::class, WorkoutLog::class,
        DayPreset::class, DayBlock::class, DayBlockLink::class, DayPhase::class, DayPhasePlan::class, DayPhaseAddon::class, DayOverride::class, DayBlockStateRow::class,
        AppSetting::class, MessageLine::class, TaskCompletion::class,
    ],
    version = AppDatabase.VERSION,
    autoMigrations = [
        AutoMigration(from = 1, to = 2), // habits.archivedAt
        AutoMigration(from = 2, to = 3), // habits.reminderSilent, reminderIntervalDays, lastReminderDate
        AutoMigration(from = 3, to = 4), // new table review_settings
        AutoMigration(from = 4, to = 5), // new tables timer_presets, timer_round_overrides
        // timer_presets: sound and vibration move to the new table timer_settings, isDraft is added
        AutoMigration(from = 5, to = 6, spec = TimerAlertsMigration::class),
        AutoMigration(from = 6, to = 7), // new tables exercises, sport_settings
        AutoMigration(from = 7, to = 8), // new tables routines, routine_steps
        AutoMigration(from = 8, to = 9), // sport_settings.starterVersion
        AutoMigration(from = 9, to = 10), // routines.category
        AutoMigration(from = 10, to = 11), // new table tasks
        AutoMigration(from = 11, to = 12), // tasks.dueMinutes, tasks.showInWidget
        AutoMigration(from = 12, to = 13), // habits.colorIndex, new table category_colors
        AutoMigration(from = 13, to = 14), // tasks.colorIndex
        AutoMigration(from = 14, to = 15), // new tables goals, goal_completions
        AutoMigration(from = 15, to = 16), // tasks.reminderHours
        AutoMigration(from = 16, to = 17), // new table workout_log
        AutoMigration(from = 17, to = 18), // workout_log.routine, reps, session
        AutoMigration(from = 18, to = 19), // habits.target, habits.unit
        AutoMigration(from = 19, to = 20), // habits.reminderFade, habits.fadeIntervalDays
        AutoMigration(from = 20, to = 21), // new tables day_presets, day_blocks, day_block_links, day_plan, day_overrides, day_block_states
        // day_plan becomes per-phase (day_phases, day_phase_plan, day_phase_addons), day_presets.isAddon, habits.reminderDayOffset
        AutoMigration(from = 21, to = 22, spec = DayPhasesMigration::class),
        AutoMigration(from = 22, to = 23), // new tables app_settings, message_lines, task_completions
        AutoMigration(from = 23, to = 24), // exercises.description, routines.autoRun, routine_steps.restAfter
    ],
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun timerDao(): TimerDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun routineDao(): RoutineDao
    abstract fun taskDao(): TaskDao
    abstract fun goalDao(): GoalDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun dayDao(): DayDao
    abstract fun settingsDao(): SettingsDao
    abstract fun categoryColorDao(): CategoryColorDao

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

        /** The schema version; every schema change raises it and adds an auto-migration above. */
        const val VERSION = 24

        const val FILE_NAME = "epeps_live.db"

        /** Closes the database so its file can be replaced (restoring a backup); the next [get] opens it again. */
        fun close() = synchronized(this) {
            instance?.close()
            instance = null
        }
    }
}

/** The single weekly plan (day_plan) is replaced by one plan per phase; the plan is rebuilt in the new tables. */
@DeleteTable.Entries(DeleteTable(tableName = "day_plan"))
class DayPhasesMigration : AutoMigrationSpec

/** Sound and vibration are no longer per preset; they became timer-wide settings. */
@DeleteColumn.Entries(
    DeleteColumn(tableName = "timer_presets", columnName = "sound"),
    DeleteColumn(tableName = "timer_presets", columnName = "vibration"),
)
class TimerAlertsMigration : AutoMigrationSpec

class Converters {
    @TypeConverter
    fun fromEpochDay(value: Long?): LocalDate? = value?.let(LocalDate::ofEpochDay)

    @TypeConverter
    fun toEpochDay(date: LocalDate?): Long? = date?.toEpochDay()
}








