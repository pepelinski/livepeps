package com.example.epeps_live.sport.data

import com.example.epeps_live.exercises.data.Exercise
import com.example.epeps_live.exercises.data.ExerciseKind.TIMED

/**
 * Pack 4 (2026-12-28): a Jump rope category (10, 15 and 20 minutes of intervals) and a Core category (runner core in
 * 10, 15 and 30 minutes), seven new core exercises, and a short description for the exercises whose name alone does not
 * say where to start and what to move. Every routine here runs by itself: timed steps start on their own, with the rests.
 *
 * The three core routines are my own, in the lengths of three runner-core videos the owner named; they are not copies of
 * those videos, whose exercise lists could not be read.
 */
internal object StarterPack4 {
    private fun core(name: String, min: Int, max: Int, description: String) =
        Exercise(name = name, category = "Core", kind = TIMED, minValue = min, maxValue = max, description = description)

    private fun s(name: String, amount: Int, rest: Int = 0) = StarterStep(name, amount, rest)

    /** [count] copies of the same step. */
    private fun times(count: Int, name: String, amount: Int, rest: Int) = List(count) { s(name, amount, rest) }

    private val newExercises = listOf(
        core("Heel taps", 30, 60, "Lie on your back, knees bent, shoulders lifted. Reach each hand to the same-side heel, alternate."),
        core("Reverse plank", 20, 45, "Sit, hands behind you, fingers toward your feet. Lift the hips until the body is one straight line. Hold."),
        core("Plank jacks", 20, 45, "In a high plank, jump the feet wide and back together. Hips stay level."),
        core("Hollow rock", 20, 45, "In a hollow hold, rock back and forth like a rocking chair. The body stays stiff."),
        core("Windshield wipers", 30, 60, "Lie on your back, legs straight up, arms out. Lower both legs to one side, up, then the other side."),
        core("Plank with leg lift (alternating)", 30, 60, "In a high plank, lift one straight leg to hip height, lower it, switch. Hips stay level."),
        core("Side plank leg lift (both sides)", 40, 90, "On your forearm in a side plank, lift the top leg and lower it. Half the time per side."),
    )

    // ---- Jump rope: 600, 900 and 1200 seconds ----

    private val jumpRope10 = StarterRoutine(
        "Jump rope, 10 min", "Jump rope",
        times(8, "Skipping rope", 50, 15) + s("Skipping rope", 50) + s("Walk on the spot", 30),
        autoRun = true,
    )

    private val jumpRope15 = StarterRoutine(
        "Jump rope, 15 min", "Jump rope",
        listOf(s("Skipping rope", 60)) + times(6, "Skipping rope", 60, 20) + times(6, "Skipping rope", 40, 15) + s("Walk on the spot", 30),
        autoRun = true,
    )

    /** Builds up, holds the long intervals, then gets shorter and sharper toward the end. */
    private val jumpRope20 = StarterRoutine(
        "Jump rope, 20 min build-up", "Jump rope",
        listOf(s("Skipping rope", 60)) +
            listOf(s("Skipping rope", 30, 15), s("Skipping rope", 40, 15), s("Skipping rope", 50, 15), s("Skipping rope", 60, 20), s("Skipping rope", 60, 20)) +
            times(3, "Skipping rope", 75, 25) + times(4, "Skipping rope", 60, 20) +
            times(3, "Skipping rope", 30, 10) + times(2, "Skipping rope", 20, 10) + s("Walk on the spot", 15),
        autoRun = true,
    )

    // ---- Core for runners: 600, 900 and 1800 seconds ----

    private val core10 = StarterRoutine(
        "Runner core, 10 min", "Core",
        listOf(
            s("Plank", 45, 15), s("Mountain climbers", 45, 15), s("Heel taps", 45, 15), s("Flutter kicks", 45, 15),
            s("Hollow hold", 45, 15), s("Side plank leg lift (both sides)", 60, 15), s("Reverse plank", 45, 15),
            s("Plank jacks", 45, 15), s("Hollow rock", 45, 15), s("Windshield wipers", 45),
        ),
        autoRun = true,
    )

    private val core15 = StarterRoutine(
        "Runner core, 15 min", "Core",
        listOf(
            s("Plank", 45, 15), s("Mountain climbers", 45, 15), s("Heel taps", 45, 15), s("Flutter kicks", 45, 15),
            s("Hollow hold", 45, 15), s("Side plank leg lift (both sides)", 45, 15), s("Reverse plank", 45, 15),
            s("Plank jacks", 45, 15), s("Bear plank hold", 45, 15), s("Hollow rock", 45, 15), s("Windshield wipers", 45, 15),
            s("Plank with leg lift (alternating)", 45, 15), s("Mountain climbers", 45, 15), s("Flutter kicks", 45, 15),
            s("Child's pose", 60),
        ),
        autoRun = true,
    )

    private val core30 = StarterRoutine(
        "Runner core, 30 min", "Core",
        listOf(s("Cat-cow", 60), s("Walk on the spot", 60)) +
            List(3) {
                listOf(
                    s("Plank", 45, 15), s("Mountain climbers", 45, 15), s("Heel taps", 45, 15), s("Flutter kicks", 45, 15),
                    s("Hollow hold", 45, 15), s("Windshield wipers", 45, 45),
                )
            }.flatten() +
            listOf(
                s("Side plank leg lift (both sides)", 60, 15), s("Reverse plank", 45, 15), s("Plank with leg lift (alternating)", 60, 15),
                s("Plank jacks", 45, 15), s("Hollow rock", 45, 15),
                s("Hip flexor stretch", 60), s("Hamstring stretch", 60), s("Child's pose", 60),
            ),
        autoRun = true,
    )

    // ---- Descriptions of the existing exercises: where to start, what moves how ----

    val descriptions: Map<String, String> = mapOf(
        // Balance
        "Clamshells" to "Lie on your side, knees bent, feet together. Open the top knee like a shell, hips still, then close.",
        "Glute bridge march" to "Lie on your back, knees bent, hips lifted. March one knee up at a time, hips stay level.",
        "Good mornings" to "Stand, hands behind your head, knees soft. Hinge at the hips with a flat back, then stand tall.",
        "Heel-to-toe walk" to "Walk in a straight line, each heel touching the toes of the other foot.",
        "Side-lying leg lift" to "Lie on your side, legs straight. Lift the top leg to hip height, toes forward, lower slowly.",
        "Single-leg calf raise" to "Stand on one foot, fingertips on a wall. Rise onto the toes, lower slowly.",
        "Single-leg deadlift" to "Stand on one leg, knee soft. Hinge forward, free leg straight back, until your body is flat. Rise.",
        "Single-leg glute bridge" to "Lie on your back, one foot flat, the other leg straight up. Push the foot down to lift the hips.",
        "Single-leg squat to chair" to "Stand on one leg in front of a chair. Lower slowly until you touch it, stand up.",
        "Single-leg stand" to "Stand tall on one foot, eyes ahead, the other knee slightly lifted. Hold.",
        "Standing knee raises" to "Stand tall. Lift one knee to hip height, lower, alternate sides.",
        "T-balance" to "Stand on one leg, hinge forward, arms wide, free leg back. Your body makes a T.",
        "Tandem stance" to "Stand with one foot right in front of the other, heel to toes. Hold your balance.",
        "Wall angels" to "Back, head and arms against a wall, elbows bent. Slide the arms up and down like a snow angel.",
        // Cardio
        "Butt kicks" to "Jog on the spot, kicking your heels up toward your glutes.",
        "Fast feet" to "Knees slightly bent, weight on the balls of your feet. Take very quick tiny steps on the spot.",
        "High knees" to "Run on the spot, driving the knees up to hip height.",
        "Mountain climbers" to "Start in a high plank. Drive one knee at a time toward your chest, fast, hips low.",
        "Shadow boxing" to "Stand in a boxing stance, knees soft. Throw light punches into the air and keep moving.",
        "Skater jumps" to "Leap sideways from one foot to the other like a speed skater, land softly, swing the arms.",
        "Skipping rope" to "Small hops on the balls of your feet. Turn the rope with your wrists, elbows close to the body.",
        "Squat jumps" to "Squat down, then jump straight up. Land softly back into the squat.",
        // Core
        "Bear plank hold" to "On hands and toes, knees bent just above the floor under your hips, back flat. Hold.",
        "Bicycle crunches" to "Lie on your back, hands behind your head. Bring one elbow to the opposite knee, alternate like pedalling.",
        "Bird dog" to "On hands and knees. Reach one arm forward and the opposite leg back, in line with your back. Hold, switch.",
        "Crunches" to "Lie on your back, knees bent. Curl the shoulders off the floor, then lower.",
        "Dead bug" to "Lie on your back, arms up, knees over hips. Lower the opposite arm and leg, lower back pressed down, switch.",
        "Flutter kicks" to "Lie on your back, legs straight and just off the floor. Kick them up and down in small alternating beats.",
        "Hollow hold" to "Lie on your back. Lift shoulders and straight legs off the floor, lower back pressed down, arms by your ears.",
        "Leg raises" to "Lie on your back, legs straight. Lift them to vertical, lower slowly, lower back flat.",
        "Plank" to "On forearms and toes, body in one straight line. Hold.",
        "Plank shoulder taps" to "In a high plank, feet wide. Tap one shoulder with the opposite hand, hips stay still.",
        "Plank up-downs" to "From a forearm plank, push up to a high plank one hand at a time, then lower back down.",
        "Reverse crunch" to "Lie on your back, knees over hips. Curl the hips off the floor toward your chest, lower slowly.",
        "Russian twists" to "Sit, lean back a little, feet up or down. Twist your torso from side to side, hands together.",
        "Side plank" to "Lie on your side, prop up on the forearm and lift the hips into a straight line. Hold, switch sides.",
        "Side plank hip dips" to "In a side plank on the forearm, lower the hip toward the floor and lift it back up.",
        "Sit-ups" to "Lie on your back, knees bent. Curl all the way up to sitting, lower with control.",
        "Toe taps" to "Lie on your back, knees over hips. Lower one foot to tap the floor, bring it back, alternate.",
        "V-ups" to "Lie flat, arms overhead. Lift straight legs and torso together to touch your toes, lower.",
        // Desk
        "Ankle circles" to "Sit, lift one foot. Draw slow circles with your toes, both directions, then switch.",
        "Chair squats" to "Stand in front of a chair. Sit down slowly until you touch it, then stand up.",
        "Chest opener" to "Sit or stand tall. Clasp your hands behind your back, straighten the arms and lift them slightly.",
        "Chin tucks" to "Sit tall. Pull your chin straight back, as if making a double chin. Hold, release.",
        "Desk push-ups" to "Hands on the desk edge, body straight, feet back. Lower your chest to the desk, push away.",
        "Hip circles" to "Stand, hands on your hips. Draw big circles with your hips, both directions.",
        "Overhead reach and side bend" to "Stand, fingers interlaced overhead. Lean to one side, hold, then the other.",
        "Scapular squeezes" to "Sit or stand tall, arms by your sides. Pull the shoulder blades together and down, hold, release.",
        "Seated cat-cow" to "Sit, hands on your knees. Arch your back and lift the chest, then round the back and tuck the chin.",
        "Seated figure-four (both sides)" to "Sit tall, ankle on the opposite knee. Lean forward with a flat back until you feel the hip. Switch.",
        "Seated spinal twist (both sides)" to "Sit tall. Turn your torso, hand on the opposite knee, other hand behind you. Hold, switch.",
        "Wrist flexor stretch (both arms)" to "Arm out, palm up. Gently pull the fingers down with the other hand. Switch arms.",
        // Functional
        "Bear crawl" to "On hands and feet, knees just off the floor. Crawl forward with opposite hand and foot together.",
        "Burpees" to "Squat, hands down, jump your feet back to a plank, do a push-up, jump the feet in, jump up.",
        "Decline push-ups" to "Push-up with your feet on a chair or sofa. Lower the chest, push up.",
        "Diamond push-ups" to "Push-up with the hands close under your chest, thumbs and index fingers forming a diamond.",
        "Dumbbell rows" to "Hinge forward, one hand on a bench. Pull the dumbbell to your hip, elbow close, lower.",
        "Glute bridges" to "Lie on your back, knees bent, feet flat. Push the hips up until the body is in one line, lower.",
        "Goblet squats" to "Hold one dumbbell at your chest. Squat deep, chest up, then stand.",
        "Inchworm" to "Stand, fold forward, walk your hands out to a plank, walk the feet toward the hands, stand up.",
        "Knee push-ups" to "Push-up from your knees, body in one line from knees to head.",
        "Lateral lunges" to "Step wide to the side, bend that knee, other leg straight. Push back to the middle.",
        "Pike push-ups" to "Hips high like an upside-down V. Bend the elbows to lower your head toward the floor, push up.",
        "Reverse lunges" to "Step one foot back, lower the back knee to just above the floor, push through the front foot to stand.",
        "Split squats" to "Feet apart, one in front and one behind. Lower straight down on the back knee, stand up. Switch.",
        "Step-ups" to "Step onto a sturdy chair with one foot, stand up fully, step down. Alternate legs.",
        "Superman" to "Lie face down, arms forward. Lift arms, chest and legs off the floor, hold a moment, lower.",
        "Tricep dips" to "Hands on a chair behind you, legs out front. Bend the elbows to lower your hips, push back up.",
        "Walking lunges" to "Step forward into a lunge, push off the back foot into the next step and keep walking.",
        "Wall sit" to "Back against a wall, knees at 90 degrees as if sitting on a chair. Hold.",
        "Wide push-ups" to "Push-up with the hands wider than your shoulders.",
        // Stretch
        "Calf stretch" to "Hands on a wall, one leg back, heel down, knee straight. Lean in, hold, switch.",
        "Cat-cow" to "On hands and knees. Alternate arching the back with the head up, and rounding it with the chin to the chest.",
        "Child's pose" to "Kneel, sit back on your heels, fold forward with the arms stretched out in front. Rest.",
        "Hamstring stretch" to "Sit with one leg straight, the other foot at the inner thigh. Fold forward from the hips, back flat. Switch.",
        "Hip flexor stretch" to "Kneel on one knee, the other foot forward. Tuck the pelvis and push the hips forward. Switch.",
        "Pigeon pose" to "From all fours, bring one knee forward behind the wrist, shin across, the other leg back. Fold forward. Switch.",
        "Quad stretch" to "Stand, hold one ankle to your glute, knees together, hips forward. Switch.",
        "Shoulder stretch" to "Pull one arm across your chest with the other arm. Hold, switch.",
        // Yoga
        "Boat pose" to "Sit, lean back and lift the feet so the shins are parallel to the floor, arms forward. Hold.",
        "Bridge pose" to "Lie on your back, knees bent. Lift the hips, roll the shoulders under, hold.",
        "Butterfly pose" to "Sit with the soles of your feet together and the knees out. Sit tall or fold gently forward.",
        "Chair pose" to "Stand, bend the knees as if sitting back, arms overhead, weight in the heels.",
        "Cobra pose" to "Lie face down, hands under the shoulders. Lift the chest, elbows slightly bent, hips on the floor.",
        "Downward dog" to "Hands and feet on the floor, hips high in an upside-down V. Press the heels down, head between the arms.",
        "Forward fold" to "Stand, hinge at the hips and fold forward, knees soft, head heavy.",
        "Happy baby" to "Lie on your back, knees bent toward the armpits, hold the outsides of the feet, rock gently.",
        "Legs up the wall" to "Lie on your back with your legs up a wall, hips close to it. Relax.",
        "Low lunge (both sides)" to "Step one foot forward, back knee down, hips sinking forward, arms up. Switch.",
        "Mountain pose" to "Stand tall, feet together, arms by your sides, shoulders relaxed. Breathe.",
        "Reclined twist (both sides)" to "Lie on your back, drop both knees to one side, arms wide, look the other way. Switch.",
        "Savasana" to "Lie flat on your back, arms and legs relaxed, eyes closed. Do nothing.",
        "Seated forward fold" to "Sit with your legs straight. Fold forward from the hips and reach for your feet.",
        "Sphinx pose" to "Lie face down, forearms on the floor, elbows under the shoulders. Lift the chest gently.",
        "Standing side bend (both sides)" to "Stand, one arm overhead. Lean sideways, hold, switch.",
        "Sun salutation" to "A flow: reach up, fold forward, step back to plank, lower, cobra, downward dog, step forward, rise.",
        "Supine figure-four (both sides)" to "Lie on your back, ankle on the opposite knee, pull the thigh toward your chest. Switch.",
        "Thread the needle (both sides)" to "On all fours, slide one arm under your chest to the other side, shoulder and ear to the floor. Switch.",
        "Tree pose (both sides)" to "Stand on one foot, the sole of the other against the inner calf or thigh, hands together. Switch.",
        "Triangle pose (both sides)" to "Wide stance, front leg straight. Reach forward, then down to the shin, the other arm up. Switch.",
        "Warrior II (both sides)" to "Wide stance, front knee bent over the ankle, arms out level, gaze over the front hand. Switch.",
    )

    val pack = StarterPack(
        version = 4,
        exercises = newExercises,
        routines = listOf(jumpRope10, jumpRope15, jumpRope20, core10, core15, core30),
        describe = descriptions,
    )
}
