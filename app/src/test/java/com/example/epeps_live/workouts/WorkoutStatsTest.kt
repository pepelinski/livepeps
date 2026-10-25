package com.example.epeps_live.workouts

import com.example.epeps_live.workouts.data.WorkoutKind
import com.example.epeps_live.workouts.data.WorkoutLog
import com.example.epeps_live.workouts.domain.WorkoutStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WorkoutStatsTest {
    // Wednesday 2026-10-28; its week starts Monday 26 Oct.
    private val today = LocalDate.of(2026, 10, 28)

    private fun log(date: LocalDate, kind: WorkoutKind, seconds: Int = 0) = WorkoutLog(date = date, kind = kind, seconds = seconds)

    @Test
    fun countRows_splitWeekMonthAndTotal_andAddAnAllRow() {
        val entries = listOf(
            log(LocalDate.of(2026, 10, 26), WorkoutKind.TIMER),
            log(LocalDate.of(2026, 10, 28), WorkoutKind.ROUTINE),
            log(LocalDate.of(2026, 10, 20), WorkoutKind.ROUTINE), // last week, same month
            log(LocalDate.of(2026, 9, 30), WorkoutKind.ROUTINE), // last month
        )
        val rows = WorkoutStats.countRows(entries, today).associate { it.title to it.values }
        assertEquals(listOf("2", "3", "4"), rows["All sport"])
        assertEquals(listOf("1", "1", "1"), rows["Interval timer"])
        assertEquals(listOf("1", "2", "3"), rows["Routines"])
        assertTrue("Jump rope" !in rows)
    }

    @Test
    fun countRows_singleKindHasNoAllRow_andNothingGivesNothing() {
        assertEquals(listOf("Gambler"), WorkoutStats.countRows(listOf(log(today, WorkoutKind.GAMBLER)), today).map { it.title })
        assertTrue(WorkoutStats.countRows(emptyList(), today).isEmpty())
    }

    @Test
    fun weekRunsMondayToSunday() {
        val sunday = LocalDate.of(2026, 10, 25) // the day before this week began
        assertEquals(listOf("0", "1", "1"), WorkoutStats.countRows(listOf(log(sunday, WorkoutKind.TIMER)), today).single().values)
    }

    @Test
    fun timeRows_sumOnlyTimedKinds() {
        val entries = listOf(
            log(today, WorkoutKind.TIMER, 600),
            log(today, WorkoutKind.JUMP_ROPE, 1500),
            log(today, WorkoutKind.ROUTINE, 0),
            log(LocalDate.of(2026, 9, 1), WorkoutKind.TIMER, 3600),
        )
        assertEquals(listOf("35 min", "35 min", "1 h 35 min"), WorkoutStats.timeRows(entries, today).single().values)
        assertTrue(WorkoutStats.timeRows(listOf(log(today, WorkoutKind.ROUTINE)), today).isEmpty())
    }

    @Test
    fun duration_readsNaturally() {
        assertEquals("0 min", WorkoutStats.duration(20))
        assertEquals("59 min", WorkoutStats.duration(59 * 60))
        assertEquals("1 h 05 min", WorkoutStats.duration(65 * 60))
    }
}
