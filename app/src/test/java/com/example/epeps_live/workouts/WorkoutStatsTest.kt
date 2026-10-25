package com.example.epeps_live.workouts

import com.example.epeps_live.workouts.data.WorkoutKind
import com.example.epeps_live.workouts.data.WorkoutLog
import com.example.epeps_live.workouts.domain.ExerciseTotal
import com.example.epeps_live.workouts.domain.WorkoutStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WorkoutStatsTest {
    // Wednesday 2026-10-28; its week starts Monday 26 Oct.
    private val today = LocalDate.of(2026, 10, 28)

    private var nextId = 1L

    /** Like the database, every line gets its own id. */
    private fun log(date: LocalDate, kind: WorkoutKind, seconds: Int = 0) = WorkoutLog(id = nextId++, date = date, kind = kind, seconds = seconds)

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
    fun aRoutineRunCountsAsOneSession_whateverItsNumberOfExercises() {
        val run = (1..5).map { WorkoutLog(id = it.toLong(), date = today, kind = WorkoutKind.ROUTINE, name = "e$it", routine = "HIIT", reps = 10, session = 777) }
        val other = WorkoutLog(id = 6, date = today, kind = WorkoutKind.GAMBLER, name = "Squats", reps = 20)
        assertEquals(2, WorkoutStats.sessionCount(run + other))
        assertEquals(listOf("1", "1", "1"), WorkoutStats.countRows(run, today).single().values)
        assertEquals(GrandTotalCheck(2, 70, 0), WorkoutStats.grandTotal(run + other).let { GrandTotalCheck(it.sessions, it.reps, it.seconds) })
    }

    private data class GrandTotalCheck(val sessions: Int, val reps: Int, val seconds: Int)

    @Test
    fun totalsPerExercise_addUpRepsAndTime_ignoringCase_mostDoneFirst() {
        val entries = listOf(
            WorkoutLog(id = 1, date = today, kind = WorkoutKind.GAMBLER, name = "Push-ups", reps = 15),
            WorkoutLog(id = 2, date = today, kind = WorkoutKind.ROUTINE, name = "push-ups", routine = "Strength", reps = 10, session = 5),
            WorkoutLog(id = 3, date = today, kind = WorkoutKind.ROUTINE, name = "Plank", routine = "Strength", seconds = 45, session = 5),
            WorkoutLog(id = 4, date = today, kind = WorkoutKind.JUMP_ROPE, name = "Jump rope", seconds = 600),
        )
        val totals = WorkoutStats.totalsPerExercise(entries)
        assertEquals(listOf("push-ups", "Jump rope", "Plank"), totals.map { it.name })
        assertEquals(ExerciseTotal("push-ups", 2, 25, 0), totals[0])
        assertEquals(ExerciseTotal("Plank", 1, 0, 45), totals[2])
    }

    @Test
    fun newestFirst_ordersByDateThenByRecency() {
        val a = WorkoutLog(id = 1, date = LocalDate.of(2026, 10, 27), kind = WorkoutKind.TIMER)
        val b = WorkoutLog(id = 2, date = LocalDate.of(2026, 10, 28), kind = WorkoutKind.TIMER)
        val c = WorkoutLog(id = 3, date = LocalDate.of(2026, 10, 28), kind = WorkoutKind.TIMER)
        assertEquals(listOf(3L, 2L, 1L), WorkoutStats.newestFirst(listOf(a, b, c)).map { it.id })
    }

    @Test
    fun recent_showsARoutineRunAsOneLine_andEverythingElseOnItsOwn() {
        val run = (1..3).map {
            WorkoutLog(id = it.toLong(), date = LocalDate.of(2026, 10, 27), kind = WorkoutKind.ROUTINE, name = "e$it", routine = "HIIT quick", seconds = 30, session = 99)
        }
        val gambler = WorkoutLog(id = 4, date = LocalDate.of(2026, 10, 28), kind = WorkoutKind.GAMBLER, name = "Squats", reps = 20)
        val rope = WorkoutLog(id = 5, date = LocalDate.of(2026, 10, 27), kind = WorkoutKind.JUMP_ROPE, name = "Jump rope", seconds = 600)
        val entries = WorkoutStats.recent(run + gambler + rope)
        assertEquals(listOf("Squats", "Jump rope", "HIIT quick"), entries.map { it.title })
        assertEquals("Routine, 3 exercises", entries.last().subtitle)
        assertEquals(90, entries.last().seconds)
        assertEquals("Gambler", entries.first().subtitle)
        assertEquals(listOf(1L, 2L, 3L), entries.last().lineIds) // deleting the run removes every exercise line
        assertEquals(listOf(4L), entries.first().lineIds)
    }

    @Test
    fun totalsByCategory_groupExercisesByTheirLibraryCategory_withOtherLast() {
        val entries = listOf(
            WorkoutLog(id = 1, date = today, kind = WorkoutKind.ROUTINE, name = "Push-ups", routine = "A", reps = 10, session = 1),
            WorkoutLog(id = 2, date = today, kind = WorkoutKind.ROUTINE, name = "Plank", routine = "A", seconds = 45, session = 1),
            WorkoutLog(id = 3, date = today, kind = WorkoutKind.GAMBLER, name = "push-ups", reps = 15),
            WorkoutLog(id = 4, date = today, kind = WorkoutKind.JUMP_ROPE, name = "Jump rope", seconds = 300),
            WorkoutLog(id = 5, date = today, kind = WorkoutKind.GAMBLER, name = "Cat-cow", reps = 8),
        )
        val categories = mapOf("push-ups" to "Strength", "plank" to "Core", "cat-cow" to "Stretch")
        val grouped = WorkoutStats.totalsByCategory(entries) { categories[it.lowercase()] }
        assertEquals(listOf("Core", "Strength", "Stretch", "Other"), grouped.map { it.category })
        assertEquals(ExerciseTotal("push-ups", 2, 25, 0), grouped[1].exercises.single())
        assertEquals("Jump rope", grouped.last().exercises.single().name)
    }

    @Test
    fun duration_readsNaturally() {
        assertEquals("20 s", WorkoutStats.duration(20))
        assertEquals("59 min", WorkoutStats.duration(59 * 60))
        assertEquals("1 h 05 min", WorkoutStats.duration(65 * 60))
    }
}





