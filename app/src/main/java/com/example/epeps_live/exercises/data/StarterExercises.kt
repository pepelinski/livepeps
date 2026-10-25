package com.example.epeps_live.exercises.data

import com.example.epeps_live.exercises.data.ExerciseKind.REPS
import com.example.epeps_live.exercises.data.ExerciseKind.TIMED

/** Common bodyweight and stretch exercises, added once on first use. Every one of them can be edited or deleted. */
object StarterExercises {
    private fun reps(name: String, category: String, min: Int, max: Int, equipment: String = Exercise.NO_EQUIPMENT) =
        Exercise(name = name, category = category, kind = REPS, minValue = min, maxValue = max, equipment = equipment)

    private fun timed(name: String, category: String, minSeconds: Int, maxSeconds: Int, equipment: String = Exercise.NO_EQUIPMENT) =
        Exercise(name = name, category = category, kind = TIMED, minValue = minSeconds, maxValue = maxSeconds, equipment = equipment)

    val all: List<Exercise> = listOf(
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
    )
}
