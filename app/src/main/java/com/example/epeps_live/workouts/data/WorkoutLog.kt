package com.example.epeps_live.workouts.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** What kind of sport session was finished. */
enum class WorkoutKind(val label: String) {
    TIMER("Interval timer"),
    JUMP_ROPE("Jump rope"),
    ROUTINE("Routines"),
    GAMBLER("Gambler"),
}

/**
 * One finished session: an interval timer run to its end, a jump rope workout, a routine stepped through to Finish, or
 * a gambler exercise marked as done. [seconds] is the planned length where it is known (timer, jump rope), else 0.
 */
@Entity(tableName = "workout_log")
data class WorkoutLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: LocalDate,
    val kind: WorkoutKind,
    val name: String = "",
    val seconds: Int = 0,
)

@Dao
abstract class WorkoutDao {
    @Insert
    abstract suspend fun insert(entry: WorkoutLog)

    @Query("SELECT * FROM workout_log ORDER BY date DESC, id DESC")
    abstract fun observeAll(): Flow<List<WorkoutLog>>
}

class WorkoutRepository(private val dao: WorkoutDao) {
    fun observeAll(): Flow<List<WorkoutLog>> = dao.observeAll()

    suspend fun log(kind: WorkoutKind, name: String, seconds: Int, date: LocalDate = LocalDate.now()) {
        dao.insert(WorkoutLog(date = date, kind = kind, name = name, seconds = seconds))
    }
}
