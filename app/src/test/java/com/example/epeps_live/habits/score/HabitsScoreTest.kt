package com.example.epeps_live.habits.score

import com.example.epeps_live.habits.data.Habit
import com.example.epeps_live.habits.data.HabitMode
import com.example.epeps_live.habits.data.HabitWithStats
import com.example.epeps_live.habits.data.Outcome
import com.example.epeps_live.habits.domain.StreakCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HabitsScoreTest {

    private fun d(day: Int): LocalDate = LocalDate.of(2026, 10, day)
    private val today = d(20)

    private fun item(
        name: String,
        mode: HabitMode,
        start: Int = 1,
        archived: Boolean = false,
        vararg answers: Pair<Int, Outcome>,
    ): HabitWithStats {
        val outcomes = answers.associate { d(it.first) to it.second }
        return HabitWithStats(
            habit = Habit(id = name.hashCode().toLong(), name = name, question = "?", mode = mode, createdAt = d(start), archived = archived),
            todayOutcome = null,
            stats = StreakCalculator.calculate(d(start), outcomes, today),
            outcomes = outcomes,
        )
    }

    @Test
    fun noHabits_noTables() {
        assertTrue(HabitsScore.tables(emptyList()).isEmpty())
    }

    @Test
    fun doComesBeforeAvoid_andEachHasTheThreeColumns() {
        val tables = HabitsScore.tables(listOf(item("a", HabitMode.AVOID), item("b", HabitMode.DO)))
        assertEquals(listOf("Do", "Avoid"), tables.map { it.title })
        assertTrue(tables.all { it.category == "Habits" && it.columns == listOf("Total", "Current", "Longest") })
    }

    @Test
    fun aTypeWithoutHabits_getsNoTable() {
        val tables = HabitsScore.tables(listOf(item("a", HabitMode.DO)))
        assertEquals(listOf("Do"), tables.map { it.title })
    }

    @Test
    fun rowShowsTotalCurrentAndLongest() {
        // days 1..9 count, no on 10, days 11..19 count: total 18, current 9, longest 9
        val row = HabitsScore.tables(listOf(item("x", HabitMode.DO, 1, false, 10 to Outcome.FAILURE)))
            .single().rows.single()
        assertEquals("x", row.title)
        assertEquals(listOf("18", "9", "9"), row.values)
    }

    @Test
    fun habitsKeepTheirOrderWithinAType() {
        val rows = HabitsScore.tables(listOf(item("first", HabitMode.DO), item("second", HabitMode.DO))).single().rows
        assertEquals(listOf("first", "second"), rows.map { it.title })
    }

    @Test
    fun achievedHabitsStayInTheirTypeAtTheEnd_andAreMarked() {
        val rows = HabitsScore.tables(
            listOf(item("old", HabitMode.DO, 1, true), item("active", HabitMode.DO)),
        ).single().rows
        assertEquals(listOf("active", "old (achieved)"), rows.map { it.title })
    }
}
