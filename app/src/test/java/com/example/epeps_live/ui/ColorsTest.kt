package com.example.epeps_live.ui

import com.example.epeps_live.exercises.data.CategoryColorRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ColorsTest {

    @Test
    fun thePaletteIsA5By4GridOf20DistinctColours() {
        assertEquals(20, ColorPalette.colors.size)
        assertEquals(20, ColorPalette.colors.toSet().size)
        assertEquals(5, ColorPalette.COLUMNS)
        assertEquals(4, ColorPalette.colors.chunked(ColorPalette.COLUMNS).size)
        assertEquals(true, ColorPalette.colors.chunked(ColorPalette.COLUMNS).all { it.size == 5 })
    }

    @Test
    fun colorLookup_handlesNoneAndOutOfRange() {
        assertNull(ColorPalette.color(ColorPalette.NONE))
        assertNull(ColorPalette.color(20))
        assertNull(ColorPalette.color(999))
        assertNotNull(ColorPalette.color(0))
        assertNotNull(ColorPalette.color(19))
    }

    @Test
    fun categoryKey_ignoresCaseAndSpaces() {
        assertEquals("cardio", CategoryColorRepository.key("  Cardio "))
        assertEquals(CategoryColorRepository.key("YOGA"), CategoryColorRepository.key("yoga"))
    }

    @Test
    fun categoryLookup_findsTheColourForAnySpellingAndDefaultsToNone() {
        val colors = mapOf("cardio" to 3, "yoga" to 11)
        assertEquals(3, CategoryColorRepository.lookup(colors, "Cardio"))
        assertEquals(11, CategoryColorRepository.lookup(colors, " YOGA "))
        assertEquals(ColorPalette.NONE, CategoryColorRepository.lookup(colors, "Desk"))
    }
}
