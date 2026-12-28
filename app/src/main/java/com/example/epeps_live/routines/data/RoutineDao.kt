package com.example.epeps_live.routines.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class RoutineDao {
    @Query("SELECT r.*, (SELECT COUNT(*) FROM routine_steps WHERE routineId = r.id) AS stepCount FROM routines r ORDER BY r.id")
    abstract fun observeSummaries(): Flow<List<RoutineSummary>>

    @Query("SELECT * FROM routines WHERE id = :id")
    abstract fun observeRoutine(id: Long): Flow<Routine?>

    @Query("SELECT * FROM routines WHERE id = :id")
    abstract suspend fun getRoutine(id: Long): Routine?

    @Query("SELECT * FROM routines")
    abstract suspend fun getRoutines(): List<Routine>

    @Query("UPDATE routines SET autoRun = :autoRun WHERE id = :id")
    abstract suspend fun setAutoRun(id: Long, autoRun: Boolean)

    @Query("UPDATE routines SET category = :category WHERE id = :id")
    abstract suspend fun setCategory(id: Long, category: String)

    /** Files a built-in routine under its category, but only if the owner has not chosen one themselves. */
    @Query("UPDATE routines SET category = :category WHERE lower(name) = lower(:name) AND category = :default")
    abstract suspend fun recategorizeIfDefault(name: String, category: String, default: String = Routine.DEFAULT_CATEGORY)

    @Query(
        "SELECT s.position AS position, s.exerciseId AS exerciseId, s.amount AS amount, e.name AS name, e.kind AS kind, s.restAfter AS restAfter, e.description AS description " +
            "FROM routine_steps s INNER JOIN exercises e ON e.id = s.exerciseId " +
            "WHERE s.routineId = :routineId ORDER BY s.position",
    )
    abstract fun observeSteps(routineId: Long): Flow<List<StepRow>>

    @Query("SELECT * FROM routine_steps WHERE routineId = :routineId ORDER BY position")
    abstract suspend fun getSteps(routineId: Long): List<RoutineStep>

    @Insert
    abstract suspend fun insertRoutine(routine: Routine): Long

    @Update
    abstract suspend fun updateRoutine(routine: Routine)

    /** Its steps are removed with it through the foreign key cascade. */
    @Query("DELETE FROM routines WHERE id = :id")
    abstract suspend fun deleteRoutine(id: Long)

    @Query("DELETE FROM routines WHERE lower(name) = lower(:name)")
    abstract suspend fun deleteByName(name: String)

    @Query("DELETE FROM routine_steps WHERE routineId = :routineId")
    abstract suspend fun deleteSteps(routineId: Long)

    @Insert
    abstract suspend fun insertSteps(steps: List<RoutineStep>)

    @Transaction
    open suspend fun replaceSteps(routineId: Long, steps: List<RoutineStep>) {
        deleteSteps(routineId)
        insertSteps(steps)
    }
}
