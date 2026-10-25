package com.example.epeps_live.routines

import com.example.epeps_live.routines.data.RoutineStep
import com.example.epeps_live.routines.domain.StepOps
import org.junit.Assert.assertEquals
import org.junit.Test

class StepOpsTest {

    private fun steps(vararg exerciseIds: Long) =
        exerciseIds.mapIndexed { index, id -> RoutineStep(routineId = 1, position = index, exerciseId = id, amount = 10) }

    private fun ids(list: List<RoutineStep>) = list.map { it.exerciseId }
    private fun positions(list: List<RoutineStep>) = list.map { it.position }

    @Test
    fun add_appendsAtTheEnd() {
        val result = StepOps.add(steps(5, 6), routineId = 1, exerciseId = 7, amount = 12)
        assertEquals(listOf(5L, 6L, 7L), ids(result))
        assertEquals(listOf(0, 1, 2), positions(result))
        assertEquals(12, result.last().amount)
    }

    @Test
    fun add_sameExerciseTwiceIsAllowed() {
        val result = StepOps.add(steps(5), 1, 5, 10)
        assertEquals(listOf(5L, 5L), ids(result))
    }

    @Test
    fun remove_closesTheGap() {
        val result = StepOps.remove(steps(5, 6, 7), position = 1)
        assertEquals(listOf(5L, 7L), ids(result))
        assertEquals(listOf(0, 1), positions(result))
    }

    @Test
    fun moveUp_swapsWithThePreviousStep() {
        val result = StepOps.move(steps(5, 6, 7), position = 2, delta = -1)
        assertEquals(listOf(5L, 7L, 6L), ids(result))
        assertEquals(listOf(0, 1, 2), positions(result))
    }

    @Test
    fun moveDown_swapsWithTheNextStep() {
        val result = StepOps.move(steps(5, 6, 7), position = 0, delta = 1)
        assertEquals(listOf(6L, 5L, 7L), ids(result))
    }

    @Test
    fun moveBeyondTheEnds_changesNothing() {
        assertEquals(listOf(5L, 6L), ids(StepOps.move(steps(5, 6), 0, -1)))
        assertEquals(listOf(5L, 6L), ids(StepOps.move(steps(5, 6), 1, 1)))
    }

    @Test
    fun setAmount_changesOnlyThatStep() {
        val result = StepOps.setAmount(steps(5, 6, 7), position = 1, amount = 25)
        assertEquals(listOf(10, 25, 10), result.map { it.amount })
        assertEquals(listOf(5L, 6L, 7L), ids(result))
    }

    @Test
    fun operationsOnAnEmptyList_areSafe() {
        assertEquals(emptyList<RoutineStep>(), StepOps.remove(emptyList(), 0))
        assertEquals(emptyList<RoutineStep>(), StepOps.move(emptyList(), 0, 1))
    }
}
