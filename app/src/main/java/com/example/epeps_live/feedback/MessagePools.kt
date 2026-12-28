package com.example.epeps_live.feedback

/** How often a message pops up after an answer. Milestones, big slips and late tasks always do, unless it is off. */
enum class MessageFrequency(val label: String, val chance: Double) {
    OFF("Off", 0.0),
    RARE("Now and then", 1.0 / 3),
    OFTEN("Often", 2.0 / 3),
    ALWAYS("Always", 1.0),
}

/** The kinds of message, each with its own list of lines (the built-in ones unless the owner wrote their own). */
enum class MessageKind(val label: String, val hint: String, val builtIn: List<String>) {
    HABIT_YES("Habit done", "Shown now and then when you answer yes.", Encouragement.YES),
    MILESTONE("Streak milestone", "Always shown at 3, 7, 14, 21, 30, 50, 100, 200 and 365 days in a row. Use {n} for the number of days.", Encouragement.MILESTONE),
    HABIT_NO("Habit missed", "Shown now and then when you answer no.", Encouragement.NO),
    BIG_SLIP("Long streak lost", "Always shown when a no ends a streak of 7 days or more. Use {n} for the number of days.", Encouragement.BIG_SLIP_MESSAGES),
    TASK_DONE("Task or goal done", "Shown now and then when you finish a task or tick a weekly goal.", Encouragement.TASK_DONE),
    TASK_LATE("Overdue task done", "Always shown when you finish a task that was overdue.", Encouragement.TASK_LATE),
    NUDGE("Overdue reminder", "The once-a-day nudge when you open the Tasks tab with something overdue. Use {name} for the task and {status} for how late it is.", Encouragement.NUDGE),
}

/**
 * Everything that decides which message is shown: how often, and the lines of each kind. A kind without lines of its own
 * uses the built-in ones, so the app never runs out of things to say.
 */
data class MessagePools(
    val frequency: MessageFrequency = MessageFrequency.OFTEN,
    private val custom: Map<MessageKind, List<String>> = emptyMap(),
) {
    fun linesOf(kind: MessageKind): List<String> = custom[kind]?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() } ?: kind.builtIn

    /** Whether the owner wrote their own lines for [kind]. */
    fun isCustom(kind: MessageKind): Boolean = !custom[kind].isNullOrEmpty()
}
