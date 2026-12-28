package com.example.epeps_live.sport

import com.example.epeps_live.exercises.data.Exercise
import com.example.epeps_live.exercises.data.ExerciseKind
import com.example.epeps_live.exercises.data.SportSettings
import com.example.epeps_live.sport.data.StarterContent
import com.example.epeps_live.sport.data.StarterPack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StarterContentTest {

    private val packs = StarterContent.packs
    private val allExercises = packs.flatMap { it.exercises }

    @Test
    fun versionsAreUniqueAndIncrease() {
        assertEquals(packs.map { it.version }.sorted(), packs.map { it.version })
        assertEquals(packs.size, packs.map { it.version }.toSet().size)
        assertEquals(1, packs.first().version)
    }

    @Test
    fun firstPackIsTheOriginalStarterList() {
        val first = packs.first().exercises
        assertEquals(31, first.size)
        assertTrue(first.map { it.category }.toSet().containsAll(listOf("Functional", "Core", "Balance", "Cardio", "Stretch")))
        assertTrue(first.any { it.name == "Push-ups" } && first.any { it.name == "Plank" })
    }

    @Test
    fun exerciseNamesAreUniqueAcrossAllPacks() {
        val names = allExercises.map { it.name.lowercase() }
        assertEquals(names.size, names.toSet().size)
    }

    @Test
    fun everyRangeIsValid() {
        assertTrue(allExercises.all { it.minValue >= 1 && it.maxValue >= it.minValue })
    }

    @Test
    fun theLibraryCoversWhatWasAskedFor() {
        val categories = allExercises.map { it.category }.toSet()
        assertTrue(categories.containsAll(listOf("Functional", "Core", "Balance", "Cardio", "Stretch", "Yoga", "Desk")))
        assertTrue(allExercises.size >= 100)
        assertTrue(allExercises.any { it.kind == ExerciseKind.REPS } && allExercises.any { it.kind == ExerciseKind.TIMED })
        assertTrue(allExercises.any { it.equipment != Exercise.NO_EQUIPMENT } && allExercises.any { it.equipment == Exercise.NO_EQUIPMENT })
        // push-up variations, core and stability work
        assertTrue(allExercises.count { it.name.contains("push-ups", ignoreCase = true) } >= 6)
        assertTrue(allExercises.count { it.category == "Core" } >= 15)
    }

    @Test
    fun routinesCoverTheRequestedKinds() {
        val names = packs.flatMap { it.routines }.map { it.name }
        assertTrue(names.any { it.startsWith("HIIT") })
        assertTrue(names.any { it.startsWith("Morning yoga") })
        assertTrue(names.contains("Evening wind-down, short") && names.contains("Evening wind-down, long"))
        assertTrue(names.any { it.startsWith("Desk") })
        assertTrue(names.contains("Push-up builder") && names.contains("Core basics") && names.contains("Stability and balance"))
    }

    @Test
    fun routineNamesAreUniqueAndEveryRoutineHasSteps() {
        val routines = packs.flatMap { it.routines }
        assertEquals(routines.size, routines.map { it.name.lowercase() }.toSet().size)
        assertTrue(routines.all { it.steps.isNotEmpty() })
    }

    @Test
    fun everyRoutineStepNamesARealExerciseAndStaysInItsRange() {
        val problems = mutableListOf<String>()
        packs.forEach { pack ->
            // a pack may use exercises of its own and of earlier packs
            val available = packs.filter { it.version <= pack.version }.flatMap { it.exercises }.associateBy { it.name.lowercase() }
            pack.routines.forEach { routine ->
                routine.steps.forEach { (name, amount) ->
                    val exercise = available[name.lowercase()]
                    when {
                        exercise == null -> problems += "${routine.name}: unknown exercise \"$name\""
                        // From pack 4 on a routine may go beyond an exercise's range: the range only steers the gambler.
                        pack.version <= 3 && amount !in exercise.minValue..exercise.maxValue ->
                            problems += "${routine.name}: $name $amount is outside ${exercise.minValue}-${exercise.maxValue}"
                    }
                }
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    // ---- which packs a phone still has to receive ----

    @Test
    fun aFreshInstallReceivesEveryPackInOrder() {
        assertEquals(packs.map { it.version }, StarterContent.pending(null).map { it.version })
        assertEquals(packs.map { it.version }, StarterContent.pending(SportSettings()).map { it.version })
    }

    @Test
    fun aPhoneFromBeforeVersionsCountsAsVersionOneAndOnlyGetsTheNewPacks() {
        val legacy = SportSettings(starterLoaded = true, starterVersion = 0)
        assertEquals(listOf(2, 3, 4, 5), StarterContent.pending(legacy).map { it.version })
    }

    @Test
    fun aPhoneThatHasPackTwoGetsTheCategoryPackAndTheNewerOnes() {
        val withTwo = SportSettings(starterLoaded = true, starterVersion = 2)
        assertEquals(listOf(3, 4, 5), StarterContent.pending(withTwo).map { it.version })
    }

    // ---- routine categories ----

    private val routines = packs.flatMap { it.routines }

    @Test
    fun everyStarterRoutineHasACategoryOtherThanTheDefault() {
        assertTrue(routines.all { it.category.isNotBlank() && it.category != "General" })
        assertEquals(
            setOf("Cardio", "Strength", "Balance", "Yoga", "Desk", "Jump rope", "Core"),
            routines.map { it.category }.toSet(),
        )
    }

    @Test
    fun routinesAreFiledUnderTheRightCategory() {
        val byName = routines.associate { it.name to it.category }
        assertTrue(byName.filterKeys { it.startsWith("HIIT") }.values.all { it == "Cardio" })
        assertTrue(byName.filterKeys { it.startsWith("Morning yoga") || it.startsWith("Evening") }.values.all { it == "Yoga" })
        assertTrue(byName.filterKeys { it.startsWith("Desk") }.values.all { it == "Desk" })
        assertEquals("Balance", byName["Stability and balance"])
        assertEquals("Strength", byName["Push-up builder"])
        assertEquals("Strength", byName["Core basics"])
    }

    @Test
    fun theCategoryPackCoversEveryRoutineAndAddsNothingElse() {
        val pack3 = packs.first { it.version == 3 }
        assertTrue(pack3.exercises.isEmpty() && pack3.routines.isEmpty())
        // it files the routines of pack 2 that were already on phones; later packs file their own routines themselves
        assertEquals(packs.first { it.version == 2 }.routines.associate { it.name to it.category }, pack3.recategorize)
    }

    @Test
    fun aPhoneThatHasEverythingReceivesNothing_soDeletedContentStaysDeleted() {
        val current = SportSettings(starterLoaded = true, starterVersion = packs.last().version)
        assertTrue(StarterContent.pending(current).isEmpty())
    }

    @Test
    fun aFutureUpdateOnlyBringsItsOwnNewPack() {
        val next = packs.last().version + 1
        val future = packs + StarterPack(version = next, exercises = emptyList(), routines = emptyList())
        val current = SportSettings(starterLoaded = true, starterVersion = packs.last().version)
        assertEquals(listOf(next), StarterContent.pending(current, future).map { it.version })
    }
}
