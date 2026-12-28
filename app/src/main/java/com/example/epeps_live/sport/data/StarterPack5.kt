package com.example.epeps_live.sport.data

import com.example.epeps_live.exercises.data.Exercise
import com.example.epeps_live.exercises.data.ExerciseKind.TIMED

/**
 * Pack 5 (2026-12-28): two core routines built from what the owner copied out of two videos ("Ben runs core": 24 steps,
 * 45 s on / 15 s off; "Philly core": warm-up, six moves at 40 s on / 20 s off, two rounds, cool-down). They run by
 * themselves, so every move is a timed exercise; where the library only had a reps version, a timed one is added.
 * It also takes the three runner-core routines of pack 4 off the phone again ([StarterPack.retire]).
 */
internal object StarterPack5 {
    private fun core(name: String, description: String, min: Int = 30, max: Int = 60) =
        Exercise(name = name, category = "Core", kind = TIMED, minValue = min, maxValue = max, description = description)

    private fun s(name: String, amount: Int, rest: Int = 0) = StarterStep(name, amount, rest)

    private val newExercises = listOf(
        // Ben runs core. Descriptions left empty where the move could not be told from its name.
        core("Plank dive", "In a side plank, top arm to the sky. Thread it under your body, rotating the trunk, then back up. Stay on one side."),
        core("Russian twist (timed)", "Sit, lean back, feet up, knees bent. Turn the chest and hands from side to side."),
        core("Air cycling", "Lie on your back, shoulders lifted. Pedal the legs in the air."),
        core("Row crunch", "Lie on your back, arms overhead. Sit up, pulling the knees in and the arms to the shins, then lie back."),
        core("Row crunch single leg", "Like the row crunch, but one leg stays straight out. Switch legs halfway."),
        core("Leg kicks", ""),
        core("Leg lowers", "Lie on your back, legs straight up. Lower them slowly toward the floor, back stays flat, lift."),
        core("Leg circles", "Lie on your back, one leg straight up. Draw small circles with it, then switch legs."),
        core("Single-leg bridge (timed)", "Lie on your back, one foot flat, the other leg straight up. Lift the hips and hold. Switch sides."),
        core("Clamshell (timed)", "Lie on your side, knees bent, feet together. Open the top knee like a shell, hips still, close."),
        core("Side-lying leg lift (timed)", "Lie on your side, legs straight. Lift the top leg to hip height, toes forward, lower."),
        core("Side-lying leg lift hold", "Lie on your side, legs straight. Lift the top leg to hip height and hold it there."),
        // Philly core
        core("90/90 hip switches", "Sit, both knees bent at 90 degrees, to one side. Turn the knees over to the other side, back and forth.", 30, 60),
        core("Plank walk-outs", "Stand, fold forward. Walk the hands out to a high plank, walk them back, stand up.", 30, 60),
        core("Dead bug (timed)", "Lie on your back, arms and knees up. Lower the opposite arm and leg, back flat, switch."),
        core("Glute bridge march (timed)", "Lie on your back, knees bent, hips lifted. March one knee up at a time, hips stay level."),
        core("Side plank hip dips (timed)", "On your forearm in a side plank. Dip the hip to the floor and lift it again. Half the time per side."),
        core("Bird dog (timed)", "On hands and knees. Reach one arm forward and the opposite leg back, in line with your back. Switch."),
        core("Shoulder taps (timed)", "In a high plank, feet wide. Tap one shoulder with the opposite hand, hips stay still, alternate."),
        core("Dying turtle", "On your back, left knee and hip at 90 degrees, right hand on the knee. Extend left arm and right leg long, return. Switch."),
    )

    /** Ben Runs Core: 24 steps of 45 s on, 15 s off (no rest after the last). Side moves and single-leg moves appear once per side. */
    private val benRunsCore = StarterRoutine(
        "Ben runs core", "Core",
        listOf(
            "Plank", "Side plank", "Side plank", "Reverse plank", "Plank dive", "Plank dive",
            "Russian twist (timed)", "Air cycling", "Row crunch", "Row crunch single leg", "Heel taps", "Hollow hold",
            "Bridge pose", "Single-leg bridge (timed)", "Single-leg bridge (timed)", "Leg kicks", "Leg lowers", "Leg circles",
            "Clamshell (timed)", "Side-lying leg lift (timed)", "Side-lying leg lift hold",
            "Clamshell (timed)", "Side-lying leg lift (timed)", "Side-lying leg lift hold",
        ).mapIndexed { i, name -> s(name, 45, if (i < 23) 15 else 0) },
        autoRun = true,
    )

    private val phillyCore = StarterRoutine(
        "Philly core", "Core",
        listOf(s("90/90 hip switches", 60, 10), s("Cat-cow", 60, 10), s("Plank walk-outs", 60, 20)) +
            List(2) {
                listOf(
                    s("Dead bug (timed)", 40, 20), s("Glute bridge march (timed)", 40, 20), s("Side plank hip dips (timed)", 40, 20),
                    s("Bird dog (timed)", 40, 20), s("Shoulder taps (timed)", 40, 20), s("Dying turtle", 40, 20),
                )
            }.flatten() +
            listOf(
                s("Cat-cow", 45, 5), s("Child's pose", 45, 5), s("Downward dog", 45, 5), s("Cobra pose", 45, 5),
                s("Reclined twist (both sides)", 60),
            ),
        autoRun = true,
    )

    val pack = StarterPack(
        version = 5,
        exercises = newExercises,
        routines = listOf(benRunsCore, phillyCore),
        retire = listOf("Runner core, 10 min", "Runner core, 15 min", "Runner core, 30 min"),
    )
}
