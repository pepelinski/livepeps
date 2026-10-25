package com.example.epeps_live.sport.data

import androidx.room.withTransaction
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.exercises.data.SportSettings
import com.example.epeps_live.routines.data.Routine
import com.example.epeps_live.routines.data.RoutineStep

/**
 * Brings the built-in exercises and routines onto the phone. Runs at every launch but only does something
 * when there is a pack the phone has not received yet, so a new app version adds its new content automatically
 * (no network involved) and whatever the owner deleted never comes back.
 *
 * It only ever adds: an exercise or routine whose name already exists is left alone, and a routine step whose
 * exercise the owner deleted is simply left out instead of bringing that exercise back.
 */
class StarterContentLoader(private val database: AppDatabase) {
    private val exercises = database.exerciseDao()
    private val routines = database.routineDao()

    suspend fun applyPending() {
        database.withTransaction {
            val settings = exercises.getSettings()
            val packs = StarterContent.pending(settings)
            if (packs.isEmpty()) return@withTransaction
            for (pack in packs) apply(pack)
            exercises.saveSettings(SportSettings(starterLoaded = true, starterVersion = packs.last().version))
        }
    }

    private suspend fun apply(pack: StarterPack) {
        val known = exercises.getAll().map { it.name.lowercase() }.toSet()
        exercises.insertAll(pack.exercises.filter { it.name.lowercase() !in known })

        val idByName = exercises.getAll().associate { it.name.lowercase() to it.id }
        val routineNames = routines.getRoutines().map { it.name.lowercase() }.toMutableSet()
        for (starter in pack.routines) {
            if (starter.name.lowercase() in routineNames) continue
            val resolved = starter.steps.mapNotNull { (name, amount) -> idByName[name.lowercase()]?.let { it to amount } }
            if (resolved.isEmpty()) continue
            val routineId = routines.insertRoutine(Routine(name = starter.name, category = starter.category))
            routines.insertSteps(resolved.mapIndexed { index, (exerciseId, amount) -> RoutineStep(routineId, index, exerciseId, amount) })
            routineNames += starter.name.lowercase()
        }

        // Routines that arrived with an earlier pack and are still uncategorised get filed now.
        for ((name, category) in pack.recategorize) routines.recategorizeIfDefault(name, category)
    }
}
