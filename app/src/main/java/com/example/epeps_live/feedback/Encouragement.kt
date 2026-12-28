package com.example.epeps_live.feedback

import kotlin.random.Random

/**
 * The little messages that pop up after you answer a habit or finish a task: encouraging when you did it, funny and
 * a bit disappointed when you did not. Pure code so the rules are tested:
 * - How often a message appears is a setting ([MessageFrequency]; by default about 2 in 3), at random, so it stays a surprise.
 * - It always appears for a streak milestone, for a "no" that ends a long streak, and for finishing an overdue task,
 *   unless messages are switched off.
 * - The same line is never shown twice in a row.
 * - The lines come from [MessagePools]: the built-in ones below, or the owner's own.
 */
object Encouragement {
    /** Streak lengths that always get a message. */
    val MILESTONES = listOf(3, 7, 14, 21, 30, 50, 100, 200, 365)

    /** A "no" that ends a streak of at least this many days always gets a message. */
    const val BIG_SLIP = 7

    private fun chance(pools: MessagePools) = pools.frequency.chance

    /** After a habit answered yes. [newStreak] is the streak including this yes, or null when it is not known. */
    fun habitYes(newStreak: Int?, random: Random, last: String? = null, pools: MessagePools = MessagePools()): String? {
        if (pools.frequency == MessageFrequency.OFF) return null
        val milestone = newStreak != null && newStreak in MILESTONES
        if (!milestone && random.nextDouble() >= chance(pools)) return null
        val pool = if (milestone) pools.linesOf(MessageKind.MILESTONE).map { it.replace("{n}", newStreak.toString()) } else pools.linesOf(MessageKind.HABIT_YES)
        return pick(pool, random, last)
    }

    /** After a habit answered no (for an avoid habit this is a slip). [lostStreak] is the streak it just ended. */
    fun habitNo(lostStreak: Int?, random: Random, last: String? = null, pools: MessagePools = MessagePools()): String? {
        if (pools.frequency == MessageFrequency.OFF) return null
        val big = lostStreak != null && lostStreak >= BIG_SLIP
        if (!big && random.nextDouble() >= chance(pools)) return null
        val pool = if (big) pools.linesOf(MessageKind.BIG_SLIP).map { it.replace("{n}", lostStreak.toString()) } else pools.linesOf(MessageKind.HABIT_NO)
        return pick(pool, random, last)
    }

    /** After a task is marked done; finishing an overdue one always gets a message. */
    fun taskDone(wasOverdue: Boolean, random: Random, last: String? = null, pools: MessagePools = MessagePools()): String? {
        if (pools.frequency == MessageFrequency.OFF) return null
        if (!wasOverdue && random.nextDouble() >= chance(pools)) return null
        return pick(pools.linesOf(if (wasOverdue) MessageKind.TASK_LATE else MessageKind.TASK_DONE), random, last)
    }

    /** A gentle nag about an overdue task, or null when messages are off. The caller limits it to once a day. */
    fun overdueNudge(name: String, status: String, random: Random, last: String? = null, pools: MessagePools = MessagePools()): String? {
        if (pools.frequency == MessageFrequency.OFF) return null
        return pick(pools.linesOf(MessageKind.NUDGE).map { it.replace("{name}", name).replace("{status}", status) }, random, last)
    }

    /** A sample of [kind] with the placeholders filled in, for the "Try one" button. */
    fun sample(kind: MessageKind, pools: MessagePools, random: Random = Random.Default): String =
        pick(
            pools.linesOf(kind).map { it.replace("{n}", "12").replace("{name}", "Clean the bathroom").replace("{status}", "overdue by 2 days") },
            random, null,
        )

    private fun pick(pool: List<String>, random: Random, last: String?): String =
        pool.filter { it != last }.ifEmpty { pool }.random(random)

    val YES = listOf(
        "Nice one. Future you says thanks.",
        "Look at you, being consistent.",
        "Another one in the bag.",
        "That's the stuff. Keep it rolling.",
        "Quietly crushing it.",
        "Small step, big streak energy.",
        "Yes! Your habits are getting suspiciously good.",
        "Boom. Done and dusted.",
        "You said you would, and you did.",
        "Streak: protected.",
        "The couch is jealous.",
        "Keep this up and people will start to notice.",
        "I'd clap, but I'm an app. Consider it clapped.",
        "Wow. Who are you and what did you do with the snooze button?",
        "Adulting: 1, procrastination: 0.",
        "Another win. Don't let it go to your head. (A little is fine.)",
        "If I had a medal, it would be yours. I have a toast. Enjoy.",
        "Look at that. Competence, in the wild.",
        "Brain: lazy. You: not today.",
        "One for the highlight reel. Which doesn't exist. Yet.",
        "Honestly? Respect.",
        "You did the thing. The thing fears you now.",
        "Who needs motivation when you have spite and a streak?",
        "Plot twist: you're actually doing this.",
    )

    val MILESTONE = listOf(
        "{n} days in a row. That's not luck, that's you.",
        "{n} days! I'd high-five you if I had hands.",
        "{n} days straight. Legendary behaviour.",
        "{n} days. Okay, now you're just showing off.",
        "{n} days in a row. Are you secretly a robot? Teach me.",
        "{n} days straight. My statistics are blushing.",
        "{n} days! I'd throw confetti, but my budget is zero pixels.",
        "{n} days. That's commitment. Or stubbornness. Same thing here.",
    )

    val NO = listOf(
        "Oh. Well. That happened.",
        "I'm not angry, just... a little disappointed.",
        "Noted. The streak and I will be in the corner.",
        "Tomorrow is a fresh start. Today is a... lesson.",
        "Hm. Bold choice.",
        "Even the best skip a day. Don't make it a hobby.",
        "Your future self just sighed.",
        "That's okay. Mostly. Kind of.",
        "The habit looked at you. Quietly. Sadly.",
        "Alright, alright. Back on the horse tomorrow.",
        "Plot twist: you can do better. You know it.",
        "No judgement. (Some judgement.)",
        "Bold of you to assume tomorrow-you has more willpower.",
        "I'd judge you, but I'm a calendar with opinions.",
        "Well. At least you were honest with me.",
        "The habit isn't mad. It's just compiling its disappointment.",
        "Noted. Filed under 'character building'.",
        "Not your finest hour. Hopefully your finest hour is later.",
        "Okay, that one's on you. And a bit on me, for not stopping you.",
        "Tomorrow: same app, new you. Allegedly.",
        "A tiny setback. A huge chance to be dramatic about it.",
        "I'll pretend I didn't see that. (I saw that.)",
        "Even I, a phone app, believe in you. Weird, right?",
        "Cool. Cool cool cool. Back at it tomorrow.",
    )

    val BIG_SLIP_MESSAGES = listOf(
        "{n} days gone, just like that. Tomorrow we rebuild.",
        "Oof. {n} days, over. Deep breath, restart.",
        "That was a {n}-day streak. It lived well.",
        "{n} days, gone. We don't talk about it. We rebuild.",
        "RIP {n}-day streak. Gone, not forgotten. Mostly forgotten by Thursday.",
        "That {n}-day streak had a good run. Now go get a better one.",
    )

    val TASK_DONE = listOf(
        "Done. One less thing nagging you.",
        "Task crushed. Go reward yourself.",
        "Checked off. Feels good, right?",
        "Look at you, being an adult.",
        "That's off the list.",
        "Handled. Next!",
        "Productivity level: unreasonable.",
        "Smooth. Very smooth.",
        "Chore defeated.",
        "Done! The to-do list weeps with joy.",
        "Look who finally did the thing.",
        "One task down, a lifetime of laundry to go.",
        "Crossed off. Reward yourself with a snack. A small one.",
        "Chore: deleted. Dignity: intact.",
        "Another task bites the dust.",
        "Well, that wasn't so bad. (It was a bit bad.)",
        "Task completed. Please hold your applause. Or don't.",
        "You, a task, and a clear conscience. Beautiful.",
    )

    val TASK_LATE = listOf(
        "Better late than never. Mostly.",
        "Finally! The task and I were getting worried.",
        "Overdue, but not forgotten. Well done.",
        "It took a while, but it's done. Good job.",
        "Better late than guilt-ridden.",
        "Late, but it counts.",
        "It's done! Late, but fashionably so.",
        "Procrastination: defeated. Eventually.",
        "The deadline called. It's willing to forgive you.",
        "Late is just early with extra suspense.",
        "You did it! Slowly, but you did it.",
        "Overdue no more. The guilt can go home.",
    )

    val NUDGE = listOf(
        "\"{name}\" is {status}. Just saying.",
        "\"{name}\" has been waiting: {status}. Awkward.",
        "Still no \"{name}\"? ({status})",
        "\"{name}\" misses you. {status}.",
        "\"{name}\" is {status}. It won't do itself.",
        "\"{name}\" has been patient: {status}. Don't test it.",
        "Remember \"{name}\"? It remembers you. ({status})",
        "\"{name}\": {status}. A friendly poke from your app.",
    )
}
