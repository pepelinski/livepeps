package com.example.epeps_live.habits.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class MonthGridTest {

    @Test
    fun october2026_startsOnThursday() {
        val cells = MonthGrid.cells(YearMonth.of(2026, 10))
        assertEquals(35, cells.size)
        assertNull(cells[2])
        assertEquals(LocalDate.of(2026, 10, 1), cells[3])
        assertEquals(LocalDate.of(2026, 10, 31), cells[33])
        assertNull(cells[34])
    }

    @Test
    fun monthStartingOnMonday_hasNoLeadingPadding() {
        // June 2026 starts on a Monday
        val cells = MonthGrid.cells(YearMonth.of(2026, 6))
        assertEquals(LocalDate.of(2026, 6, 1), cells[0])
    }

    @Test
    fun gridIsAlwaysWholeWeeks() {
        for (month in 1..12) {
            assertEquals(0, MonthGrid.cells(YearMonth.of(2026, month)).size % 7)
        }
    }
}
