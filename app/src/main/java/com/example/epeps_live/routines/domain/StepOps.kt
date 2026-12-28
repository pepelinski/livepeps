package com.example.epeps_live.routines.domain

import com.example.epeps_live.routines.data.RoutineStep

/** Edits to a routine's step list. Pure, so the ordering rules are tested; positions are always kept 0..n-1. */
object StepOps {
    fun add(steps: List<RoutineStep>, routineId: Long, exerciseId: Long, amount: Int): List<RoutineStep> =
        numbered(ordered(steps) + RoutineStep(routineId, steps.size, exerciseId, amount))

    fun remove(steps: List<RoutineStep>, position: Int): List<RoutineStep> =
        numbered(ordered(steps).filter { it.position != position })

    /** Moves a step by [delta] places (-1 up, +1 down); at the ends nothing changes. */
    fun move(steps: List<RoutineStep>, position: Int, delta: Int): List<RoutineStep> {
        val list = ordered(steps).toMutableList()
        val from = list.indexOfFirst { it.position == position }
        val to = from + delta
        if (from >= 0 && to in list.indices) list.add(to, list.removeAt(from))
        return numbered(list)
    }

    fun setAmount(steps: List<RoutineStep>, position: Int, amount: Int): List<RoutineStep> =
        numbered(ordered(steps).map { if (it.position == position) it.copy(amount = amount) else it })

    fun setRest(steps: List<RoutineStep>, position: Int, seconds: Int): List<RoutineStep> =
        numbered(ordered(steps).map { if (it.position == position) it.copy(restAfter = seconds.coerceAtLeast(0)) else it })

    /** The steps in their current order, by position. */
    private fun ordered(steps: List<RoutineStep>): List<RoutineStep> = steps.sortedBy { it.position }

    /** Gives every step the position of its place in [list], so the order of the list is what counts. */
    private fun numbered(list: List<RoutineStep>): List<RoutineStep> =
        list.mapIndexed { index, step -> step.copy(position = index) }
}
