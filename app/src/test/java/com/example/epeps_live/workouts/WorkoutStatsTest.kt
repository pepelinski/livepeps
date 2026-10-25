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
    fun logRows_listNewestFirst_andEndWithATotalOfEverything() {
        val entries = listOf(
            WorkoutLog(id = 1, date = LocalDate.of(2026, 10, 26), kind = WorkoutKind.TIMER, name = "Interval timer", seconds = 600),
            WorkoutLog(id = 2, date = LocalDate.of(2026, 10, 28), kind = WorkoutKind.ROUTINE, name = "HIIT quick"),
            WorkoutLog(id = 3, date = LocalDate.of(2026, 10, 28), kind = WorkoutKind.JUMP_ROPE, name = "Jump rope", seconds = 1200),
        )
        val rows = WorkoutStats.logRows(entries)
        assertEquals(listOf("Jump rope", "Routine: HIIT quick", "Interval timer", "Total (3 sessions)"), rows.map { it.title })
        assertEquals(listOf("Wed 28 Oct", "20 min"), rows[0].values)
        assertEquals(listOf("Wed 28 Oct", "-"), rows[1].values)
        assertEquals(listOf("", "30 min"), rows.last().values)
    }

    @Test
    fun logRows_showOnlyTheNewest_butTheTotalCountsAll() {
        val entries = (1..25).map { WorkoutLog(id = it.toLong(), date = LocalDate.of(2026, 10, 1).plusDays(it.toLong()), kind = WorkoutKind.GAMBLER, name = "x$it") }
        val rows = WorkoutStats.logRows(entries)
        assertEquals(WorkoutStats.LOG_LIMIT + 1, rows.size)
        assertEquals("Gambler: x25", rows.first().title)
        assertEquals("Total (25 sessions)", rows.last().title)
        assertTrue(WorkoutStats.logRows(emptyList()).isEmpty())
    }

    @Test
    fun duration_readsNaturally() {
        assertEquals("0 min", WorkoutStats.duration(20))
        assertEquals("59 min", WorkoutStats.duration(59 * 60))
        assertEquals("1 h 05 min", WorkoutStats.duration(65 * 60))
    }
}

