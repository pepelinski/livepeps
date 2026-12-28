package com.example.epeps_live.feedback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MessagePoolsTest {
    private fun share(pools: MessagePools, runs: Int = 6000, block: (Random, MessagePools) -> String?): Double {
        val random = Random(77)
        return (1..runs).count { block(random, pools) != null } / runs.toDouble()
    }

    @Test
    fun theFrequencySettingDecidesHowOftenOrdinaryAnswersGetAMessage() {
        fun yes(f: MessageFrequency) = share(MessagePools(f)) { r, p -> Encouragement.habitYes(2, r, null, p) }
        assertEquals(0.0, yes(MessageFrequency.OFF), 0.0)
        assertEquals(1.0 / 3, yes(MessageFrequency.RARE), 0.04)
        assertEquals(2.0 / 3, yes(MessageFrequency.OFTEN), 0.04)
        assertEquals(1.0, yes(MessageFrequency.ALWAYS), 0.0)
    }

    @Test
    fun off_silencesEverything_evenMilestonesAndLateTasks() {
        val off = MessagePools(MessageFrequency.OFF)
        val random = Random(1)
        repeat(50) {
            assertNull(Encouragement.habitYes(7, random, null, off))
            assertNull(Encouragement.habitNo(30, random, null, off))
            assertNull(Encouragement.taskDone(true, random, null, off))
            assertNull(Encouragement.overdueNudge("t", "overdue", random, null, off))
        }
    }

    @Test
    fun milestonesAndLateTasksStillAlwaysShow_whenOnlyNowAndThen() {
        val rare = MessagePools(MessageFrequency.RARE)
        val random = Random(2)
        repeat(100) {
            assertNotNull(Encouragement.habitYes(14, random, null, rare))
            assertNotNull(Encouragement.habitNo(9, random, null, rare))
            assertNotNull(Encouragement.taskDone(true, random, null, rare))
        }
    }

    @Test
    fun ownLinesReplaceTheBuiltInOnesOfThatKindOnly() {
        val pools = MessagePools(MessageFrequency.ALWAYS, mapOf(MessageKind.HABIT_YES to listOf("Well played.")))
        val random = Random(3)
        repeat(30) {
            assertEquals("Well played.", Encouragement.habitYes(2, random, null, pools))
            assertTrue(Encouragement.habitNo(2, random, null, pools) in Encouragement.NO)
        }
        assertTrue(pools.isCustom(MessageKind.HABIT_YES))
        assertFalse(pools.isCustom(MessageKind.HABIT_NO))
    }

    @Test
    fun placeholdersAreFilledInOwnLinesToo() {
        val pools = MessagePools(
            MessageFrequency.OFTEN,
            mapOf(
                MessageKind.MILESTONE to listOf("{n} days, wow"),
                MessageKind.NUDGE to listOf("{name}: {status}"),
            ),
        )
        assertEquals("7 days, wow", Encouragement.habitYes(7, Random(4), null, pools))
        assertEquals("Bins: overdue by 3 h", Encouragement.overdueNudge("Bins", "overdue by 3 h", Random(5), null, pools))
    }

    @Test
    fun aKindWithOnlyBlankLinesFallsBackToTheBuiltInOnes() {
        val pools = MessagePools(MessageFrequency.ALWAYS, mapOf(MessageKind.HABIT_YES to listOf("  ", "")))
        assertEquals(Encouragement.YES, pools.linesOf(MessageKind.HABIT_YES))
        assertFalse(pools.isCustom(MessageKind.HABIT_NO))
    }

    @Test
    fun sampleFillsThePlaceholdersForThePreview() {
        val pools = MessagePools()
        MessageKind.entries.forEach { kind ->
            val text = Encouragement.sample(kind, pools, Random(6))
            assertFalse("placeholder left in: $text", text.contains("{"))
        }
    }

    @Test
    fun everyKindHasBuiltInLines() {
        MessageKind.entries.forEach { assertTrue(it.name, it.builtIn.isNotEmpty()) }
    }
}
