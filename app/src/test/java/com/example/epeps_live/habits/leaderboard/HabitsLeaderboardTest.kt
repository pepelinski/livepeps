package com.example.epeps_live.habits.leaderboard

import com.example.epeps_live.habits.data.Habit
import com.example.epeps_live.habits.data.HabitMode
import com.example.epeps_live.habits.data.HabitWithStats
import com.example.epeps_live.habits.data.Outcome
import com.example.epeps_live.habits.domain.StreakCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HabitsLeaderboardTest {

    private fun d(day: Int): LocalDate = LocalDate.of(2026, 10, day)
    private val today = d(20)

    private fun item(
        name: String,
        start: Int,
        archived: Boolean = false,
        vararg answers: Pair<Int, Outcome>,
    ): HabitWithStats {
        val outcomes = answers.associate { d(it.first) to it.second }
        return HabitWithStats(
            habit = Habit(id = name.hashCode().toLong(), name = name, question = "?", mode = HabitMode.DO, createdAt = d(start), archived = archived),
            todayOutcome = null,
            stats = StreakCalculator.calculate(d(start), outcomes, today),
            outcomes = outcomes,
        )
    }

    private fun board(items: List<HabitWithStats>, id: String) =
        HabitsLeaderboard.boards(items).first { it.id == id }

    @Test
    fun providesThreeBoardsForHabits() {
        val boards = HabitsLeaderboard.boards(emptyList())
        assertEquals(listOf("habits.longest", "habits.current", "habits.total"), boards.map { it.id })
        assertTrue(boards.all { it.category == "Habits" && it.unit == "days" })
    }

    @Test
    fun longestStreaks_mixRunsFromAllHabitsAndKeepEachOne() {
        // "run": days 1..19 = 19 days running. "slip": days 1..9, no on 10, days 11..19 = 9 running
        val items = listOf(
            item("run", 1),
            item("slip", 1, false, 10 to Outcome.FAILURE),
        )
        val entries = board(items, "habits.longest").entries
        assertEquals(listOf(19, 9, 9), entries.map { it.value })
        assertEquals(listOf("run", "slip", "slip"), entries.map { it.title })
    }

    @Test
    fun longestStreaks_marksRunningAndAchieved() {
        val running = board(listOf(item("a", 1)), "habits.longest").entries.single()
        assertTrue(running.detail!!.endsWith("(running)"))
        val achieved = board(listOf(item("a", 1, archived = true)), "habits.longest").entries.single()
        assertTrue(achieved.detail!!.endsWith("(achieved)"))
    }

    @Test
    fun longestStreaks_skipEmptyRuns() {
        // created today with no answers: nothing counted yet
        assertTrue(board(listOf(item("new", 20)), "habits.longest").entries.isEmpty())
    }

    @Test
    fun currentAndTotalBoards_haveOneEntryPerHabit() {
        val items = listOf(item("a", 1), item("b", 10, false, 15 to Outcome.FAILURE))
        assertEquals(listOf(19, 4), board(items, "habits.current").entries.map { it.value }.sortedDescending())
        assertEquals(2, board(items, "habits.total").entries.size)
    }

    @Test
    fun achievedHabitsStayOnTheBoards() {
        val entries = board(listOf(item("done", 1, archived = true)), "habits.total").entries
        assertEquals("Goal achieved", entries.single().detail)
    }
}
