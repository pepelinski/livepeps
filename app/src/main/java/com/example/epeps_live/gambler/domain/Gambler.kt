package com.example.epeps_live.gambler.domain

import com.example.epeps_live.exercises.data.Exercise
import com.example.epeps_live.exercises.domain.ExerciseAmounts
import kotlin.random.Random

/** Which exercises may be drawn. An empty set means "no restriction" for that kind of filter. */
data class GamblerFilters(
    val categories: Set<String> = emptySet(),
    val equipment: Set<String> = emptySet(),
) {
    val isEmpty: Boolean get() = categories.isEmpty() && equipment.isEmpty()
}

/** What the gambler landed on: an exercise and how much of it to do (reps or seconds). */
data class GamblerPick(val exercise: Exercise, val amount: Int)

object Gambler {
    /** The exercises that pass the filters (compared ignoring case). */
    fun pool(library: List<Exercise>, filters: GamblerFilters): List<Exercise> {
        val categories = filters.categories.map { it.lowercase() }.toSet()
        val equipment = filters.equipment.map { it.lowercase() }.toSet()
        return library.filter {
            (categories.isEmpty() || it.category.lowercase() in categories) &&
                (equipment.isEmpty() || it.equipment.lowercase() in equipment)
        }
    }

    /**
     * Draws one exercise and an amount from its range. The exercise drawn last time is skipped when there is any
     * other choice, so spinning twice never gives the same one twice in a row. Null when nothing matches.
     */
    fun spin(library: List<Exercise>, filters: GamblerFilters, lastExerciseId: Long?, random: Random): GamblerPick? {
        val pool = pool(library, filters)
        if (pool.isEmpty()) return null
        val candidates = if (pool.size > 1 && lastExerciseId != null) pool.filter { it.id != lastExerciseId } else pool
        val exercise = candidates.random(random)
        return GamblerPick(exercise, ExerciseAmounts.random(exercise, random))
    }
}
