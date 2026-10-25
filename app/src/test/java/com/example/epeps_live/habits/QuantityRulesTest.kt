package com.example.epeps_live.habits

import com.example.epeps_live.habits.data.HabitMode
import com.example.epeps_live.habits.data.Outcome
import com.example.epeps_live.habits.domain.QuantityRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class QuantityRulesTest {
    private val today = LocalDate.of(2026, 10, 28)
    private val yesterday = today.minusDays(1)

    private fun effective(mode: HabitMode, target: Int, amount: Int?, date: LocalDate, stored: Outcome = Outcome.FAILURE) =
        QuantityRules.effective(mode, target, amount, stored, date, today)

    @Test
    fun atLeast_todayIsAYesOnceReached_andUndecidedBefore() {
        assertEquals(Outcome.SUCCESS, effective(HabitMode.DO, 8, 8, today))
        assertEquals(Outcome.SUCCESS, effective(HabitMode.DO, 8, 12, today))
        assertNull(effective(HabitMode.DO, 8, 5, today))
    }

    @Test
    fun atLeast_aPastDayDecidesByTheAmount() {
        assertEquals(Outcome.SUCCESS, effective(HabitMode.DO, 8, 8, yesterday))
        assertEquals(Outcome.FAILURE, effective(HabitMode.DO, 8, 5, yesterday))
        assertEquals(Outcome.FAILURE, effective(HabitMode.DO, 8, 0, yesterday))
    }

    @Test
    fun atMost_todayIsANoOncePassed_andUndecidedBefore() {
        assertNull(effective(HabitMode.AVOID, 2, 2, today))
        assertNull(effective(HabitMode.AVOID, 2, 0, today))
        assertEquals(Outcome.FAILURE, effective(HabitMode.AVOID, 2, 3, today))
    }

    @Test
    fun atMost_aPastDayDecidesByTheAmount() {
        assertEquals(Outcome.SUCCESS, effective(HabitMode.AVOID, 2, 2, yesterday))
        assertEquals(Outcome.SUCCESS, effective(HabitMode.AVOID, 2, 0, yesterday))
        assertEquals(Outcome.FAILURE, effective(HabitMode.AVOID, 2, 3, yesterday))
    }

    @Test
    fun withoutAnAmount_theStoredAnswerCounts_soSwitchingAHabitsTypeLosesNothing() {
        assertEquals(Outcome.SUCCESS, effective(HabitMode.DO, 8, null, yesterday, stored = Outcome.SUCCESS))
        assertEquals(Outcome.FAILURE, effective(HabitMode.DO, 8, null, today, stored = Outcome.FAILURE))
    }

    @Test
    fun amountFor_standsForAYesOrNo_andRoundTripsThroughEffective() {
        for (mode in HabitMode.entries) {
            for (outcome in Outcome.entries) {
                val amount = QuantityRules.amountFor(mode, 3, outcome)
                assertEquals("$mode $outcome", outcome, effective(mode, 3, amount, yesterday))
            }
        }
    }

    @Test
    fun decided_and_progressText() {
        assertTrue(QuantityRules.decided(HabitMode.DO, 8, 8))
        assertFalse(QuantityRules.decided(HabitMode.DO, 8, 7))
        assertFalse(QuantityRules.decided(HabitMode.AVOID, 2, 2))
        assertTrue(QuantityRules.decided(HabitMode.AVOID, 2, 3))
        assertEquals("5 / 8 glasses", QuantityRules.progressText(HabitMode.DO, 8, "glasses", 5))
        assertEquals("2 / max 2 coffees", QuantityRules.progressText(HabitMode.AVOID, 2, " coffees ", 2))
        assertEquals("1 / 3", QuantityRules.progressText(HabitMode.DO, 3, "", 1))
    }
}
