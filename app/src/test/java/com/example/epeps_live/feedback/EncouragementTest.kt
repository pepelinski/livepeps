package com.example.epeps_live.feedback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class EncouragementTest {

    private fun share(runs: Int = 6000, block: (Random) -> String?): Double {
        val random = Random(2026)
        return (1..runs).count { block(random) != null } / runs.toDouble()
    }

    // ---- how often ----

    @Test
    fun ordinaryYes_showsAboutTwoInThree() {
        val s = share { Encouragement.habitYes(newStreak = 2, random = it) }
        assertTrue("share was $s", s in 0.62..0.71)
    }

    @Test
    fun ordinaryNo_showsAboutTwoInThree() {
        val s = share { Encouragement.habitNo(lostStreak = 2, random = it) }
        assertTrue("share was $s", s in 0.62..0.71)
    }

    @Test
    fun ordinaryTaskDone_showsAboutTwoInThree() {
        val s = share { Encouragement.taskDone(wasOverdue = false, random = it) }
        assertTrue("share was $s", s in 0.62..0.71)
    }

    @Test
    fun milestones_alwaysShow_andNameTheNumber() {
        val random = Random(1)
        Encouragement.MILESTONES.forEach { n ->
            repeat(50) {
                val text = Encouragement.habitYes(newStreak = n, random = random)
                assertNotNull("milestone $n", text)
                assertTrue(text!!.startsWith("$n days"))
            }
        }
    }

    @Test
    fun aBigSlip_alwaysShows_andNamesTheLostStreak() {
        val random = Random(2)
        repeat(100) {
            val text = Encouragement.habitNo(lostStreak = 12, random = random)
            assertNotNull(text)
            assertTrue(text!!.contains("12"))
        }
    }

    @Test
    fun aSmallSlipJustBelowTheLimit_isStillRandom() {
        val s = share { Encouragement.habitNo(lostStreak = Encouragement.BIG_SLIP - 1, random = it) }
        assertTrue("share was $s", s < 0.8)
    }

    @Test
    fun finishingAnOverdueTask_alwaysShows() {
        val random = Random(3)
        repeat(100) { assertNotNull(Encouragement.taskDone(wasOverdue = true, random = random)) }
    }

    @Test
    fun anUnknownStreak_isTreatedAsOrdinary() {
        val s = share { Encouragement.habitYes(newStreak = null, random = it) }
        assertTrue("share was $s", s in 0.62..0.71)
    }

    // ---- which message ----

    @Test
    fun yesMessagesAreEncouraging_noMessagesAreFromTheDisappointedPool() {
        val random = Random(4)
        repeat(200) {
            Encouragement.habitYes(2, random)?.let { assertTrue(it in Encouragement.YES) }
            Encouragement.habitNo(2, random)?.let { assertTrue(it in Encouragement.NO) }
            Encouragement.taskDone(false, random)?.let { assertTrue(it in Encouragement.TASK_DONE) }
            Encouragement.taskDone(true, random)?.let { assertTrue(it in Encouragement.TASK_LATE) }
        }
    }

    @Test
    fun theSameLineIsNeverShownTwiceInARow() {
        val random = Random(5)
        var last: String? = null
        repeat(2000) {
            val text = Encouragement.habitYes(newStreak = 7, random = random, last = last)
            assertNotNull(text)
            assertFalse("repeated: $text", text == last)
            last = text
        }
    }

    @Test
    fun overdueNudge_namesTheTaskAndHowLateItIs() {
        val random = Random(6)
        repeat(50) {
            val text = Encouragement.overdueNudge("Clean the bathroom", "overdue by 2 days", random)
            assertTrue(text!!.contains("Clean the bathroom"))
            assertTrue(text!!.contains("overdue by 2 days"))
        }
    }

    // ---- the content itself ----

    @Test
    fun noMessageHasAnUnfilledPlaceholder_orIsTooLongForTheBar() {
        val random = Random(7)
        val all = Encouragement.YES + Encouragement.NO + Encouragement.TASK_DONE + Encouragement.TASK_LATE +
            Encouragement.MILESTONE.map { it.replace("{n}", "365") } +
            Encouragement.BIG_SLIP_MESSAGES.map { it.replace("{n}", "365") } +
            Encouragement.NUDGE.map { it.replace("{name}", "A reasonably long task name").replace("{status}", "overdue by 71 h") }
        all.forEach {
            assertFalse("placeholder left in: $it", it.contains("{"))
            assertTrue("too long (${it.length}): $it", it.length <= 90)
            assertTrue(it.isNotBlank())
        }
        assertEquals(all.size, all.toSet().size) // no duplicates
        assertNotNull(Encouragement.habitYes(3, random))
    }

    @Test
    fun everyPoolIsBigEnoughToStayFresh() {
        assertTrue(Encouragement.YES.size >= 10)
        assertTrue(Encouragement.NO.size >= 10)
        assertTrue(Encouragement.TASK_DONE.size >= 8)
        assertTrue(Encouragement.TASK_LATE.size >= 5)
        assertTrue(Encouragement.MILESTONE.size >= 3 && Encouragement.BIG_SLIP_MESSAGES.size >= 3 && Encouragement.NUDGE.size >= 3)
    }

    @Test
    fun milestoneListIsSortedAndStartsSmall() {
        assertEquals(Encouragement.MILESTONES.sorted(), Encouragement.MILESTONES)
        assertEquals(3, Encouragement.MILESTONES.first())
    }
}
