package com.example.epeps_live.gambler

import com.example.epeps_live.exercises.data.Exercise
import com.example.epeps_live.exercises.data.ExerciseKind
import com.example.epeps_live.gambler.domain.Gambler
import com.example.epeps_live.gambler.domain.GamblerFilters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GamblerTest {

    private fun ex(id: Long, name: String, category: String, equipment: String = "None", kind: ExerciseKind = ExerciseKind.REPS, min: Int = 8, max: Int = 12) =
        Exercise(id = id, name = name, category = category, kind = kind, minValue = min, maxValue = max, equipment = equipment)

    private val library = listOf(
        ex(1, "Push-ups", "Functional"),
        ex(2, "Squats", "Functional"),
        ex(3, "Pull-ups", "Functional", equipment = "Pull-up bar"),
        ex(4, "Plank", "Core", kind = ExerciseKind.TIMED, min = 30, max = 60),
        ex(5, "Hamstring stretch", "Stretch", kind = ExerciseKind.TIMED, min = 30, max = 60),
    )

    @Test
    fun noFilters_usesTheWholeLibrary() {
        assertEquals(5, Gambler.pool(library, GamblerFilters()).size)
    }

    @Test
    fun categoryFilter_keepsOnlyThoseCategories() {
        val pool = Gambler.pool(library, GamblerFilters(categories = setOf("Core", "Stretch")))
        assertEquals(setOf(4L, 5L), pool.map { it.id }.toSet())
    }

    @Test
    fun equipmentFilter_keepsOnlyThatEquipment() {
        val pool = Gambler.pool(library, GamblerFilters(equipment = setOf("None")))
        assertEquals(setOf(1L, 2L, 4L, 5L), pool.map { it.id }.toSet())
    }

    @Test
    fun filtersCombine() {
        val pool = Gambler.pool(library, GamblerFilters(categories = setOf("Functional"), equipment = setOf("None")))
        assertEquals(setOf(1L, 2L), pool.map { it.id }.toSet())
    }

    @Test
    fun filtersIgnoreCase() {
        val pool = Gambler.pool(library, GamblerFilters(categories = setOf("core"), equipment = setOf("NONE")))
        assertEquals(listOf(4L), pool.map { it.id })
    }

    @Test
    fun noMatch_givesNoPick() {
        assertNull(Gambler.spin(library, GamblerFilters(categories = setOf("Balance")), null, Random(1)))
        assertNull(Gambler.spin(emptyList(), GamblerFilters(), null, Random(1)))
    }

    @Test
    fun spin_alwaysComesFromThePoolAndAmountIsInRange() {
        val filters = GamblerFilters(categories = setOf("Functional"))
        val random = Random(3)
        repeat(200) {
            val pick = Gambler.spin(library, filters, null, random)!!
            assertEquals("Functional", pick.exercise.category)
            assertTrue(pick.amount in pick.exercise.minValue..pick.exercise.maxValue)
        }
    }

    @Test
    fun spin_neverRepeatsTheLastExerciseWhenThereIsAChoice() {
        val random = Random(9)
        repeat(300) {
            val pick = Gambler.spin(library, GamblerFilters(), lastExerciseId = 2L, random = random)!!
            assertNotEquals(2L, pick.exercise.id)
        }
    }

    @Test
    fun spin_repeatsWhenItIsTheOnlyChoice() {
        val pick = Gambler.spin(library, GamblerFilters(categories = setOf("Core")), lastExerciseId = 4L, random = Random(1))
        assertNotNull(pick)
        assertEquals(4L, pick!!.exercise.id)
    }

    @Test
    fun spin_eventuallyReachesEveryExercise() {
        val random = Random(11)
        var last: Long? = null
        val seen = mutableSetOf<Long>()
        repeat(400) {
            val pick = Gambler.spin(library, GamblerFilters(), last, random)!!
            last = pick.exercise.id
            seen += pick.exercise.id
        }
        assertEquals(setOf(1L, 2L, 3L, 4L, 5L), seen)
    }
}
