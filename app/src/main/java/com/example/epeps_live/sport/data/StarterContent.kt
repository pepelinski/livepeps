package com.example.epeps_live.sport.data

import com.example.epeps_live.exercises.data.Exercise
import com.example.epeps_live.exercises.data.ExerciseKind.REPS
import com.example.epeps_live.exercises.data.ExerciseKind.TIMED
import com.example.epeps_live.exercises.data.SportSettings

/** One step of a ready-made routine: an exercise, its amount in reps or seconds, and the rest after it (routines that run by themselves). */
data class StarterStep(val name: String, val amount: Int, val restAfter: Int = 0)

/** A ready-made routine. [autoRun] routines run their timed steps back to back with the rests. */
data class StarterRoutine(val name: String, val category: String, val steps: List<StarterStep>, val autoRun: Boolean = false)

/**
 * One version of the built-in content. A pack is applied to a phone exactly once, the first time the app
 * runs with it, so whatever the owner deletes afterwards stays deleted. New content ships as a new pack with
 * a higher [version]; nothing is ever downloaded, it arrives with the app update.
 *
 * [recategorize] maps routine names to a category for routines already on the phone from an earlier pack. It
 * only changes a routine that is still on the default category, so a category the owner chose is kept.
 *
 * [describe] maps exercise names to a description for exercises already on the phone; it only fills in an empty
 * description, so one the owner wrote is kept.
 */
data class StarterPack(
    val version: Int,
    val exercises: List<Exercise>,
    val routines: List<StarterRoutine>,
    val recategorize: Map<String, String> = emptyMap(),
    val describe: Map<String, String> = emptyMap(),
    /** Routines (by name) taken off phones that received them from an earlier pack. */
    val retire: List<String> = emptyList(),
)

object StarterContent {

    private fun reps(name: String, category: String, min: Int, max: Int, equipment: String = Exercise.NO_EQUIPMENT) =
        Exercise(name = name, category = category, kind = REPS, minValue = min, maxValue = max, equipment = equipment)

    private fun timed(name: String, category: String, minSeconds: Int, maxSeconds: Int, equipment: String = Exercise.NO_EQUIPMENT) =
        Exercise(name = name, category = category, kind = TIMED, minValue = minSeconds, maxValue = maxSeconds, equipment = equipment)

    private fun routine(name: String, category: String, vararg steps: Pair<String, Int>) =
        StarterRoutine(name, category, steps.map { (exercise, amount) -> StarterStep(exercise, amount) })

    /** Pack 1: the original common bodyweight and stretch exercises. */
    private val pack1 = StarterPack(
        version = 1,
        exercises = listOf(
            // Functional
            reps("Push-ups", "Functional", 8, 20),
            reps("Air squats", "Functional", 15, 30),
            reps("Walking lunges", "Functional", 10, 20),
            reps("Burpees", "Functional", 6, 15),
            reps("Glute bridges", "Functional", 12, 25),
            reps("Pull-ups", "Functional", 3, 10, "Pull-up bar"),
            reps("Dumbbell rows", "Functional", 8, 15, "Dumbbells"),
            reps("Goblet squats", "Functional", 10, 15, "Dumbbells"),
            timed("Bear crawl", "Functional", 20, 40),
            // Core
            timed("Plank", "Core", 30, 90),
            timed("Side plank", "Core", 20, 45),
            reps("Sit-ups", "Core", 15, 30),
            reps("Leg raises", "Core", 10, 20),
            reps("Bicycle crunches", "Core", 20, 40),
            reps("Dead bug", "Core", 10, 20),
            timed("Hollow hold", "Core", 15, 40),
            // Balance
            timed("Single-leg stand", "Balance", 30, 60),
            reps("Single-leg deadlift", "Balance", 8, 12),
            timed("Heel-to-toe walk", "Balance", 30, 60),
            // Cardio
            timed("Jumping jacks", "Cardio", 30, 60),
            timed("High knees", "Cardio", 20, 45),
            timed("Mountain climbers", "Cardio", 20, 45),
            timed("Skipping rope", "Cardio", 60, 120, "Jump rope"),
            // Stretch
            timed("Hamstring stretch", "Stretch", 30, 60),
            timed("Quad stretch", "Stretch", 30, 60),
            timed("Hip flexor stretch", "Stretch", 30, 60),
            timed("Child's pose", "Stretch", 30, 90),
            timed("Cat-cow", "Stretch", 30, 60),
            timed("Shoulder stretch", "Stretch", 20, 40),
            timed("Calf stretch", "Stretch", 30, 60),
            timed("Pigeon pose", "Stretch", 30, 90),
        ),
        routines = emptyList(),
    )

    /**
     * Pack 2: push-up variations, more core and stability work, HIIT moves, yoga poses and desk exercises,
     * plus ready-made routines (HIIT, morning and evening yoga, desk breaks, bodyweight). Poses that are done
     * on each side say "(both sides)" in the name, and their amount is the time for both sides together.
     */
    private val pack2 = StarterPack(
        version = 2,
        exercises = listOf(
            // Functional: push-up variations and bodyweight strength
            reps("Knee push-ups", "Functional", 8, 15),
            reps("Wide push-ups", "Functional", 8, 15),
            reps("Diamond push-ups", "Functional", 5, 12),
            reps("Pike push-ups", "Functional", 6, 12),
            reps("Decline push-ups", "Functional", 6, 12, "Chair"),
            reps("Tricep dips", "Functional", 8, 15, "Chair"),
            reps("Reverse lunges", "Functional", 10, 20),
            reps("Lateral lunges", "Functional", 8, 16),
            reps("Split squats", "Functional", 8, 15),
            timed("Wall sit", "Functional", 30, 75, "Wall"),
            reps("Calf raises", "Functional", 15, 30),
            reps("Superman", "Functional", 10, 15),
            reps("Inchworm", "Functional", 6, 12),
            reps("Step-ups", "Functional", 10, 20, "Chair"),
            // Cardio: HIIT moves
            timed("Squat jumps", "Cardio", 20, 45),
            timed("Skater jumps", "Cardio", 20, 45),
            timed("Butt kicks", "Cardio", 20, 45),
            timed("Fast feet", "Cardio", 20, 40),
            timed("Shadow boxing", "Cardio", 30, 60),
            timed("Walk on the spot", "Cardio", 60, 180),
            // Core
            reps("Plank shoulder taps", "Core", 20, 40),
            reps("Russian twists", "Core", 20, 40),
            timed("Flutter kicks", "Core", 20, 40),
            reps("V-ups", "Core", 8, 15),
            reps("Reverse crunch", "Core", 10, 20),
            reps("Bird dog", "Core", 10, 20),
            reps("Side plank hip dips", "Core", 10, 20),
            reps("Plank up-downs", "Core", 10, 20),
            reps("Crunches", "Core", 15, 30),
            reps("Toe taps", "Core", 20, 40),
            timed("Bear plank hold", "Core", 20, 40),
            // Balance and stability
            timed("Tandem stance", "Balance", 30, 60),
            reps("Single-leg calf raise", "Balance", 10, 20),
            reps("Single-leg squat to chair", "Balance", 5, 10, "Chair"),
            reps("Standing knee raises", "Balance", 10, 20),
            timed("T-balance", "Balance", 20, 40),
            reps("Side-lying leg lift", "Balance", 12, 20),
            reps("Clamshells", "Balance", 12, 20),
            reps("Wall angels", "Balance", 10, 15, "Wall"),
            reps("Glute bridge march", "Balance", 10, 20),
            reps("Single-leg glute bridge", "Balance", 8, 15),
            reps("Good mornings", "Balance", 12, 20),
            // Yoga
            timed("Mountain pose", "Yoga", 20, 40),
            timed("Forward fold", "Yoga", 30, 60),
            timed("Downward dog", "Yoga", 30, 60),
            timed("Cobra pose", "Yoga", 20, 40),
            reps("Sun salutation", "Yoga", 3, 6),
            timed("Low lunge (both sides)", "Yoga", 40, 90),
            timed("Warrior II (both sides)", "Yoga", 40, 90),
            timed("Triangle pose (both sides)", "Yoga", 40, 80),
            timed("Chair pose", "Yoga", 20, 40),
            timed("Tree pose (both sides)", "Yoga", 40, 80),
            timed("Boat pose", "Yoga", 20, 40),
            timed("Bridge pose", "Yoga", 20, 45),
            timed("Thread the needle (both sides)", "Yoga", 40, 90),
            timed("Sphinx pose", "Yoga", 30, 60),
            timed("Standing side bend (both sides)", "Yoga", 30, 60),
            timed("Seated forward fold", "Yoga", 30, 90),
            timed("Butterfly pose", "Yoga", 30, 90),
            timed("Reclined twist (both sides)", "Yoga", 40, 90),
            timed("Happy baby", "Yoga", 30, 60),
            timed("Legs up the wall", "Yoga", 60, 180, "Wall"),
            timed("Savasana", "Yoga", 60, 180),
            timed("Supine figure-four (both sides)", "Yoga", 40, 90),
            // Desk: for breaks from sitting
            timed("Neck rolls", "Desk", 20, 40),
            timed("Neck side stretch (both sides)", "Desk", 30, 60),
            reps("Shoulder rolls", "Desk", 10, 15),
            reps("Chin tucks", "Desk", 10, 15),
            reps("Scapular squeezes", "Desk", 10, 15),
            timed("Chest opener", "Desk", 20, 40),
            timed("Seated spinal twist (both sides)", "Desk", 30, 60, "Chair"),
            reps("Seated cat-cow", "Desk", 8, 12, "Chair"),
            timed("Seated figure-four (both sides)", "Desk", 40, 90, "Chair"),
            timed("Wrist flexor stretch (both arms)", "Desk", 30, 60),
            reps("Wrist circles", "Desk", 10, 15),
            timed("Ankle circles", "Desk", 20, 40),
            reps("Chair squats", "Desk", 10, 20, "Chair"),
            reps("Standing calf raises", "Desk", 15, 25),
            timed("Overhead reach and side bend", "Desk", 20, 40),
            timed("Arm circles", "Desk", 20, 40),
            reps("Hip circles", "Desk", 8, 12),
            reps("Desk push-ups", "Desk", 8, 15, "Desk"),
        ),
        routines = listOf(
            // HIIT: timed moves you start yourself, so you set the rest between them
            routine(
                "HIIT quick", "Cardio",
                "Jumping jacks" to 40, "Squat jumps" to 40, "Mountain climbers" to 40,
                "Burpees" to 10, "High knees" to 40, "Plank" to 40,
            ),
            routine(
                "HIIT classic", "Cardio",
                "Jumping jacks" to 45, "Squat jumps" to 40, "Push-ups" to 15, "Mountain climbers" to 45,
                "Skater jumps" to 40, "Burpees" to 10, "High knees" to 45, "Plank shoulder taps" to 30,
                "Bear crawl" to 30, "Flutter kicks" to 30,
            ),
            routine(
                "HIIT low impact", "Cardio",
                "Air squats" to 20, "Knee push-ups" to 12, "Reverse lunges" to 16, "Plank shoulder taps" to 24,
                "Glute bridge march" to 16, "Bird dog" to 16, "Wall sit" to 40, "Side plank" to 30,
            ),
            // Morning yoga
            routine(
                "Morning yoga, 5 min", "Yoga",
                "Mountain pose" to 20, "Forward fold" to 30, "Cat-cow" to 40, "Downward dog" to 30,
                "Cobra pose" to 20, "Child's pose" to 30, "Low lunge (both sides)" to 60,
                "Sun salutation" to 3, "Standing side bend (both sides)" to 30,
            ),
            routine(
                "Morning yoga, 10 min", "Yoga",
                "Child's pose" to 30, "Cat-cow" to 60, "Thread the needle (both sides)" to 60, "Downward dog" to 45,
                "Low lunge (both sides)" to 60, "Warrior II (both sides)" to 60, "Triangle pose (both sides)" to 50,
                "Chair pose" to 30, "Sun salutation" to 5, "Forward fold" to 45, "Cobra pose" to 30,
                "Seated spinal twist (both sides)" to 40, "Mountain pose" to 30,
            ),
            // Evening wind-down
            routine(
                "Evening wind-down, short", "Yoga",
                "Child's pose" to 60, "Reclined twist (both sides)" to 60, "Seated forward fold" to 60,
                "Happy baby" to 45, "Legs up the wall" to 120, "Savasana" to 60,
            ),
            routine(
                "Evening wind-down, long", "Yoga",
                "Cat-cow" to 60, "Child's pose" to 60, "Pigeon pose" to 90, "Hip flexor stretch" to 60,
                "Hamstring stretch" to 60, "Butterfly pose" to 60, "Seated forward fold" to 90,
                "Reclined twist (both sides)" to 60, "Supine figure-four (both sides)" to 60, "Happy baby" to 60,
                "Legs up the wall" to 180, "Savasana" to 120,
            ),
            // Desk activators
            routine(
                "Desk reset, 2 min", "Desk",
                "Neck rolls" to 20, "Shoulder rolls" to 12, "Seated spinal twist (both sides)" to 30,
                "Wrist flexor stretch (both arms)" to 30, "Standing calf raises" to 15, "Overhead reach and side bend" to 20,
            ),
            routine(
                "Desk activator, 5 min", "Desk",
                "Neck side stretch (both sides)" to 40, "Chin tucks" to 12, "Scapular squeezes" to 12,
                "Chest opener" to 30, "Seated cat-cow" to 10, "Seated figure-four (both sides)" to 60,
                "Chair squats" to 15, "Hip flexor stretch" to 40, "Forward fold" to 30, "Wrist circles" to 12,
                "Ankle circles" to 20, "Arm circles" to 30,
            ),
            routine(
                "Desk stretch, 8 min", "Desk",
                "Neck rolls" to 30, "Neck side stretch (both sides)" to 60, "Shoulder stretch" to 30, "Chest opener" to 40,
                "Wall angels" to 12, "Seated spinal twist (both sides)" to 60, "Seated figure-four (both sides)" to 90,
                "Hip flexor stretch" to 60, "Hamstring stretch" to 45, "Calf stretch" to 45, "Forward fold" to 45,
                "Chair squats" to 20, "Standing calf raises" to 20,
            ),
            // Bodyweight
            routine(
                "Push-up builder", "Strength",
                "Knee push-ups" to 12, "Push-ups" to 12, "Wide push-ups" to 10, "Diamond push-ups" to 8,
                "Pike push-ups" to 8, "Decline push-ups" to 8, "Tricep dips" to 12, "Plank" to 45,
            ),
            routine(
                "Core basics", "Strength",
                "Plank" to 45, "Dead bug" to 14, "Bird dog" to 14, "Bicycle crunches" to 24, "Flutter kicks" to 30,
                "Side plank" to 30, "Hollow hold" to 25, "Reverse crunch" to 12,
            ),
            routine(
                "Stability and balance", "Balance",
                "Single-leg stand" to 45, "Tandem stance" to 45, "Single-leg deadlift" to 10, "Single-leg calf raise" to 14,
                "Side-lying leg lift" to 14, "Clamshells" to 14, "Glute bridge march" to 16, "Single-leg glute bridge" to 10,
                "Bear plank hold" to 30, "T-balance" to 30,
            ),
            routine(
                "Bodyweight full body", "Strength",
                "Air squats" to 20, "Push-ups" to 12, "Reverse lunges" to 16, "Glute bridges" to 20, "Plank" to 40,
                "Superman" to 12, "Inchworm" to 8, "Step-ups" to 14, "Mountain climbers" to 30,
            ),
        ),
    )

    /**
     * Pack 3 adds no exercises or routines: it files the routines pack 2 already put on existing phones under their
     * categories (Cardio, Strength, Balance, Yoga, Desk). Fresh installs get the categories from pack 2 directly.
     */
    private val pack3 = StarterPack(
        version = 3,
        exercises = emptyList(),
        routines = emptyList(),
        recategorize = pack2.routines.associate { it.name to it.category },
    )

    /** All packs, oldest first. Add a new pack here with a higher version to ship new content with an update. */
    val packs: List<StarterPack> = listOf(pack1, pack2, pack3, StarterPack4.pack, StarterPack5.pack)

    /**
     * The packs a phone still has to receive. A phone that got the first starter list before versions existed has
     * [SportSettings.starterLoaded] set and counts as version 1. Packs at or below the recorded version are never
     * applied again, which is why deleting built-in content sticks.
     */
    fun pending(settings: SportSettings?, all: List<StarterPack> = packs): List<StarterPack> {
        val current = when {
            settings == null -> 0
            settings.starterVersion == 0 && settings.starterLoaded -> 1
            else -> settings.starterVersion
        }
        return all.filter { it.version > current }.sortedBy { it.version }
    }
}
