package com.example.epeps_live.timer.domain

enum class PhaseKind(val label: String) {
    GET_READY("Get ready"),
    WORK("Work"),
    REST("Rest"),
}

/** One stretch of the workout. [round] is 1-based, 0 for the get-ready countdown. */
data class Phase(
    val kind: PhaseKind,
    val seconds: Int,
    val round: Int,
    val totalRounds: Int,
)

/** A round's own times; null follows the preset's default. */
data class RoundTimes(val work: Int?, val rest: Int?)

object TimerPlan {
    /**
     * Turns the settings into the ordered phases of the workout: an optional get-ready, then for each
     * round work followed by rest. There is no rest after the last round, and a rest of 0 is skipped.
     */
    fun build(
        work: Int,
        rest: Int,
        rounds: Int,
        getReady: Int,
        overrides: Map<Int, RoundTimes> = emptyMap(),
    ): List<Phase> {
        val phases = mutableListOf<Phase>()
        if (getReady > 0) phases += Phase(PhaseKind.GET_READY, getReady, 0, rounds)
        for (round in 1..rounds) {
            val times = overrides[round]
            phases += Phase(PhaseKind.WORK, (times?.work ?: work).coerceAtLeast(1), round, rounds)
            val restSeconds = times?.rest ?: rest
            if (round < rounds && restSeconds > 0) phases += Phase(PhaseKind.REST, restSeconds, round, rounds)
        }
        return phases
    }

    fun totalSeconds(plan: List<Phase>): Int = plan.sumOf { it.seconds }
}

/** 75 -> "1:15", 5 -> "0:05". */
fun formatTime(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}
