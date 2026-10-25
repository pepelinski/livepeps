package com.example.epeps_live.workouts.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.time.LocalDate

/** What kind of sport session was finished. */
enum class WorkoutKind(val label: String) {
    TIMER("Interval timer"),
    JUMP_ROPE("Jump rope"),
    ROUTINE("Routines"),
    GAMBLER("Gambler"),
}

/**
 * One line of the sport log: an interval timer or jump rope workout that ran to its end (one line), a gambler exercise
 * marked as done (one line), or one exercise of a routine that was stepped through to Finish (one line per exercise,
 * all sharing [session] and carrying the routine's name in [routine]). [name] is the exercise (or "Jump rope" /
 * "Interval timer"); [reps] or [seconds] is the amount done or planned, 0 where it does not apply. A [session] of 0 is a
 * line of its own.
 */
@Entity(tableName = "workout_log")
data class WorkoutLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val kind: WorkoutKind,
    val name: String = "",
    val seconds: Int = 0,
    @ColumnInfo(defaultValue = "'") val routine: String = "",
    @ColumnInfo(defaultValue = "0") val reps: Int = 0,
    @ColumnInfo(defaultValue = "0") val session: Long = 0,
)

@Dao
abstract class WorkoutDao {
    @Insert
    abstract suspend fun insert(entry: WorkoutLog)

    @Insert
    abstract suspend fun insertAll(entries: List<WorkoutLog>)

    @Query("SELECT * FROM workout_log WHERE kind = 'ROUTINE' AND routine = '' AND session = 0")
    abstract suspend fun legacyRoutineLines(): List<WorkoutLog>

    @Query("DELETE FROM workout_log WHERE id = :id")
    abstract suspend fun delete(id: Long)

    @Query("DELETE FROM workout_log WHERE id IN (:ids)")
    abstract suspend fun deleteAll(ids: List<Long>)

    @Query("SELECT * FROM workout_log ORDER BY date DESC, id DESC")
    abstract fun observeAll(): Flow<List<WorkoutLog>>
}

class WorkoutRepository(private val dao: WorkoutDao) {
    fun observeAll(): Flow<List<WorkoutLog>> = dao.observeAll()

    suspend fun delete(ids: List<Long>) = dao.deleteAll(ids)

    suspend fun log(kind: WorkoutKind, name: String, seconds: Int, reps: Int = 0, date: LocalDate = LocalDate.now()) {
        dao.insert(WorkoutLog(date = date, kind = kind, name = name, seconds = seconds, reps = reps))
    }

    /**
     * Before database v18 a finished routine was logged as one line named after the routine. Replaces each such line by one
     * line per exercise the routine has now (same date), so its exercises count in the per-exercise totals. A routine that
     * no longer exists is left as it is. Does nothing once there are no such lines.
     */
    suspend fun expandLegacyRoutineLines(routines: com.example.epeps_live.routines.data.RoutineDao) {
        val legacy = dao.legacyRoutineLines()
        if (legacy.isEmpty()) return
        val all = routines.getRoutines()
        for (line in legacy) {
            val routine = all.firstOrNull { it.name.equals(line.name, ignoreCase = true) } ?: continue
            val steps = routines.observeSteps(routine.id).first()
            if (steps.isEmpty()) continue
            dao.delete(line.id)
            dao.insertAll(
                steps.map {
                    val timed = it.kind == com.example.epeps_live.exercises.data.ExerciseKind.TIMED
                    WorkoutLog(
                        date = line.date, kind = WorkoutKind.ROUTINE, name = it.name, routine = routine.name,
                        reps = if (timed) 0 else it.amount, seconds = if (timed) it.amount else 0, session = -line.id,
                    )
                },
            )
        }
    }

    /** Logs the exercises of one finished routine as a single session. */
    suspend fun logRoutine(routine: String, exercises: List<LoggedExercise>, date: LocalDate = LocalDate.now()) {
        if (exercises.isEmpty()) return
        val session = System.currentTimeMillis()
        dao.insertAll(
            exercises.map {
                WorkoutLog(date = date, kind = WorkoutKind.ROUTINE, name = it.name, seconds = it.seconds, routine = routine, reps = it.reps, session = session)
            },
        )
    }
}

/** An exercise done inside a routine: [seconds] for a timed one, [reps] for a reps one. */
data class LoggedExercise(val name: String, val reps: Int, val seconds: Int)



