package com.example.epeps_live.routines

import com.example.epeps_live.routines.data.RoutineStep
import com.example.epeps_live.routines.domain.StepOps
import org.junit.Assert.assertEquals
import org.junit.Test

class StepOpsRestTest {
    private val steps = listOf(RoutineStep(1, 0, 10, 45), RoutineStep(1, 1, 11, 30))

    @Test
    fun setRest_changesOnlyThatStep_andKeepsTheOrder() {
        val changed = StepOps.setRest(steps, 0, 15)
        assertEquals(listOf(15, 0), changed.map { it.restAfter })
        assertEquals(listOf(0, 1), changed.map { it.position })
        assertEquals(listOf(45, 30), changed.map { it.amount })
    }

    @Test
    fun setRest_neverGoesBelowZero() {
        assertEquals(0, StepOps.setRest(steps, 1, -5)[1].restAfter)
    }

    @Test
    fun aMovedStepKeepsItsRest() {
        val withRest = StepOps.setRest(steps, 0, 20)
        val moved = StepOps.move(withRest, 0, 1)
        assertEquals(listOf(11L, 10L), moved.map { it.exerciseId })
        assertEquals(listOf(0, 20), moved.map { it.restAfter })
    }
}
