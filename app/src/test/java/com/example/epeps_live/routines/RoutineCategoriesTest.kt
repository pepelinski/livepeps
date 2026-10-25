package com.example.epeps_live.routines

import com.example.epeps_live.routines.domain.RoutineCategories
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoutineCategoriesTest {

    @Test
    fun theUsualCategoriesAreAlwaysOffered() {
        val suggestions = RoutineCategories.suggestions(emptyList())
        assertTrue(suggestions.containsAll(listOf("Cardio", "Strength", "Stretching", "Balance")))
    }

    @Test
    fun categoriesInUseAreAddedWithoutDuplicates_ignoringCase() {
        val suggestions = RoutineCategories.suggestions(listOf("cardio", "Mobility", "  Mobility ", "General"))
        assertEquals(1, suggestions.count { it.equals("cardio", ignoreCase = true) })
        assertEquals(1, suggestions.count { it.equals("Mobility", ignoreCase = true) })
        assertTrue("General" in suggestions)
    }

    @Test
    fun blankCategoriesAreIgnored_andTheListIsSorted() {
        val suggestions = RoutineCategories.suggestions(listOf("", "   "))
        assertEquals(suggestions.sortedBy { it.lowercase() }, suggestions)
        assertTrue(suggestions.none { it.isBlank() })
    }
}
