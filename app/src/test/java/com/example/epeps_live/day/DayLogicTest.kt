package com.example.epeps_live.day

import com.example.epeps_live.day.data.DayBlock
import com.example.epeps_live.day.data.DayOverride
import com.example.epeps_live.day.data.DayPhase
import com.example.epeps_live.day.data.DayPhaseAddon
import com.example.epeps_live.day.data.DayPhasePlan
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

    private fun phase(id: Long, start: LocalDate?, end: LocalDate?) = DayPhase(id = id, name = "p$id", startDate = start, endDate = end)

    @Test
    fun activePhase_isTheOneWhoseDatesIncludeTheDay() {
        val exams = phase(1, LocalDate.of(2026, 12, 28), LocalDate.of(2027, 2, 28))
        val lectures = phase(2, LocalDate.of(2027, 3, 1), null)
        val phases = listOf(exams, lectures)
        assertNull(DayLogic.activePhase(LocalDate.of(2026, 12, 27), phases))
        assertEquals(exams, DayLogic.activePhase(LocalDate.of(2026, 12, 28), phases))
        assertEquals(exams, DayLogic.activePhase(LocalDate.of(2027, 2, 28), phases))
        assertEquals(lectures, DayLogic.activePhase(LocalDate.of(2027, 3, 1), phases))
        assertEquals(lectures, DayLogic.activePhase(LocalDate.of(2028, 1, 1), phases))
    }

    @Test
    fun activePhase_theLaterStartWins_andAnUndatedPhaseIsOnlyTheFallback() {
        val always = phase(1, null, null)
        val old = phase(2, LocalDate.of(2026, 10, 1), null)
        val recent = phase(3, LocalDate.of(2026, 12, 1), null)
        assertEquals(always, DayLogic.activePhase(LocalDate.of(2026, 9, 1), listOf(always, old, recent)))
        assertEquals(old, DayLogic.activePhase(LocalDate.of(2026, 11, 1), listOf(always, old, recent)))
        assertEquals(recent, DayLogic.activePhase(LocalDate.of(2026, 12, 28), listOf(always, old, recent)))
    }

    @Test
    fun plannedFor_followsTheWeekdayOfThePhase_withItsAddOns() {
        val exams = phase(1, null, null)
        val plan = listOf(DayPhasePlan(1, 1, 10L), DayPhasePlan(1, 2, 10L), DayPhasePlan(1, 6, 11L))
        val addons = listOf(DayPhaseAddon(1, 1, 20L), DayPhaseAddon(1, 2, 21L), DayPhaseAddon(1, 2, 22L), DayPhaseAddon(2, 1, 99L))
        val mon = DayLogic.plannedFor(monday, listOf(exams), plan, addons, emptyList())
        assertEquals(10L, mon.baseId)
        assertEquals(listOf(20L), mon.addonIds)
        assertEquals(listOf(10L, 20L), mon.presetIds)
        val tue = DayLogic.plannedFor(monday.plusDays(1), listOf(exams), plan, addons, emptyList())
        assertEquals(listOf(21L, 22L), tue.addonIds)
        val sat = DayLogic.plannedFor(monday.plusDays(5), listOf(exams), plan, addons, emptyList())
        assertEquals(11L, sat.baseId)
        assertEquals(emptyList<Long>(), sat.addonIds)
        val wed = DayLogic.plannedFor(monday.plusDays(2), listOf(exams), plan, addons, emptyList())
        assertNull(wed.baseId)
        assertEquals(emptyList<Long>(), wed.presetIds)
    }

    @Test
    fun plannedFor_anotherPhaseHasItsOwnPlan_andNoPhaseMeansNoPlan() {
        val exams = phase(1, LocalDate.of(2026, 12, 28), LocalDate.of(2027, 2, 28))
        val lectures = phase(2, LocalDate.of(2027, 3, 1), null)
        val plan = listOf(DayPhasePlan(1, 1, 10L), DayPhasePlan(2, 1, 30L))
        val addons = listOf(DayPhaseAddon(1, 1, 20L), DayPhaseAddon(2, 1, 31L))
        assertEquals(listOf(10L, 20L), DayLogic.plannedFor(monday, listOf(exams, lectures), plan, addons, emptyList()).presetIds)
        val march = LocalDate.of(2027, 3, 1) // a Monday
        assertEquals(listOf(30L, 31L), DayLogic.plannedFor(march, listOf(exams, lectures), plan, addons, emptyList()).presetIds)
        assertEquals(emptyList<Long>(), DayLogic.plannedFor(monday.minusDays(7), listOf(exams, lectures), plan, addons, emptyList()).presetIds)
    }

    @Test
    fun plannedFor_aDateCanChooseItsOwnBase_orNoPlan() {
        val p = phase(1, null, null)
        val plan = listOf(DayPhasePlan(1, 1, 10L))
        val addons = listOf(DayPhaseAddon(1, 1, 20L))
        // another base for the day; the weekday's add-ons still apply
        assertEquals(listOf(12L, 20L), DayLogic.plannedFor(monday, listOf(p), plan, addons, listOf(DayOverride(monday, 12L))).presetIds)
        // "no plan today"
        assertEquals(emptyList<Long>(), DayLogic.plannedFor(monday, listOf(p), plan, addons, listOf(DayOverride(monday, 0L))).presetIds)
        // an override for another date changes nothing
        assertEquals(listOf(10L, 20L), DayLogic.plannedFor(monday, listOf(p), plan, addons, listOf(DayOverride(monday.plusDays(1), 12L))).presetIds)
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

    @Test
    fun relativeName_namesTheDaysAroundToday() {
        assertEquals("Today", DayLogic.relativeName(monday, monday))
        assertEquals("Yesterday", DayLogic.relativeName(monday.minusDays(1), monday))
        assertEquals("Tomorrow", DayLogic.relativeName(monday.plusDays(1), monday))
        assertNull(DayLogic.relativeName(monday.plusDays(2), monday))
    }
}
