package com.example.epeps_live.day

import com.example.epeps_live.day.data.DayBlock
import com.example.epeps_live.day.data.DayOverride
import com.example.epeps_live.day.data.DayPlanEntry
import com.example.epeps_live.day.domain.BlockState
import com.example.epeps_live.day.domain.DayLogic
import com.example.epeps_live.habits.data.Outcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class DayLogicTest {
    private val monday = LocalDate.of(2026, 12, 28)

    @Test
    fun tapGoesDoneThenNoThenOpen() {
        assertEquals(BlockState.DONE, BlockState.PENDING.next())
        assertEquals(BlockState.NO, BlockState.DONE.next())
        assertEquals(BlockState.PENDING, BlockState.NO.next())
    }

    @Test
    fun storedFormRoundTrips_andAnOpenBlockHasNoRow() {
        assertNull(BlockState.PENDING.stored())
        assertEquals(BlockState.DONE, BlockState.fromStored(BlockState.DONE.stored()))
        assertEquals(BlockState.NO, BlockState.fromStored(BlockState.NO.stored()))
        assertEquals(BlockState.PENDING, BlockState.fromStored(null))
        assertEquals(BlockState.PENDING, BlockState.fromStored("junk"))
    }

    @Test
    fun aBlockWithHabitsShowsWhatTheHabitsSay() {
        assertEquals(BlockState.DONE, DayLogic.stateOf(listOf(Outcome.SUCCESS, Outcome.SUCCESS), BlockState.NO))
        assertEquals(BlockState.NO, DayLogic.stateOf(listOf(Outcome.SUCCESS, Outcome.FAILURE), BlockState.DONE))
        assertEquals(BlockState.PENDING, DayLogic.stateOf(listOf(Outcome.SUCCESS, null), BlockState.DONE))
        assertEquals(BlockState.PENDING, DayLogic.stateOf(listOf(null), BlockState.PENDING))
    }

    @Test
    fun aBlockWithoutHabitsShowsItsOwnAnswer() {
        assertEquals(BlockState.DONE, DayLogic.stateOf(emptyList(), BlockState.DONE))
        assertEquals(BlockState.PENDING, DayLogic.stateOf(emptyList(), BlockState.PENDING))
    }

    @Test
    fun presetFollowsTheWeekday_unlessTheDateHasItsOwn() {
        val plan = listOf(DayPlanEntry(1, 10L), DayPlanEntry(2, 20L))
        assertEquals(10L, DayLogic.presetFor(monday, plan, emptyList()))
        assertEquals(20L, DayLogic.presetFor(monday.plusDays(1), plan, emptyList()))
        assertNull(DayLogic.presetFor(monday.plusDays(2), plan, emptyList()))
        assertEquals(30L, DayLogic.presetFor(monday, plan, listOf(DayOverride(monday, 30L))))
        assertNull(DayLogic.presetFor(monday, plan, listOf(DayOverride(monday, 0L))))
        assertEquals(10L, DayLogic.presetFor(monday, plan, listOf(DayOverride(monday.plusDays(1), 30L))))
    }

    private fun block(start: Int, end: Int = -1) = DayBlock(presetId = 1, startMinutes = start, endMinutes = end, title = "b")

    @Test
    fun currentBlock_isTheOneGoingOn() {
        val blocks = listOf(block(300), block(420, 660), block(690))
        assertNull(DayLogic.currentIndex(blocks, 200))
        assertEquals(0, DayLogic.currentIndex(blocks, 300))
        assertEquals(0, DayLogic.currentIndex(blocks, 419))
        assertEquals(1, DayLogic.currentIndex(blocks, 420))
        assertNull(DayLogic.currentIndex(blocks, 670)) // block 2 ended at 11:00, the next starts 11:30
        assertEquals(2, DayLogic.currentIndex(blocks, 700))
    }

    @Test
    fun timeText_showsAnOptionalEnd() {
        assertEquals("05:30", DayLogic.timeText(block(330)))
        assertEquals("07:00 - 11:00", DayLogic.timeText(block(420, 660)))
    }
}
