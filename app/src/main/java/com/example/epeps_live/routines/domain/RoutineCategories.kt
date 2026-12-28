package com.example.epeps_live.routines.domain

/** Category suggestions for the routine editor: the usual ones plus whatever is already in use. */
object RoutineCategories {
    val usual = listOf("Cardio", "Core", "Jump rope", "Strength", "Stretching", "Balance", "Yoga", "Desk")

    fun suggestions(inUse: List<String>): List<String> =
        (usual + inUse.map { it.trim() }.filter { it.isNotEmpty() })
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
}
