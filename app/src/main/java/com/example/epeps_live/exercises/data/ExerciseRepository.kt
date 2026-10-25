package com.example.epeps_live.exercises.data

import kotlinx.coroutines.flow.Flow

/** The only door to the library: routines and the gambler read exercises through this, never through the DAO. */
class ExerciseRepository(private val dao: ExerciseDao) {
    fun observeAll(): Flow<List<Exercise>> = dao.observeAll()

    suspend fun getAll(): List<Exercise> = dao.getAll()

    suspend fun get(id: Long): Exercise? = dao.get(id)

    /** Inserts a new exercise (id 0) or updates an existing one. */
    suspend fun save(exercise: Exercise) {
        if (exercise.id == 0L) dao.insert(exercise) else dao.update(exercise)
    }

    suspend fun delete(id: Long) = dao.delete(id)

    suspend fun ensureStarter() = dao.loadStarterOnce(StarterExercises.all)
}
