package com.example.epeps_live.day.domain

import com.example.epeps_live.day.data.DayBlock
import com.example.epeps_live.day.data.DayOverride
import com.example.epeps_live.day.data.DayPlanEntry
import com.example.epeps_live.habits.data.Outcome
import java.time.LocalDate

/** How a block stands today. */
enum class BlockState {
    PENDING,
    DONE,
    NO,
    ;

    /** One tap goes forward: open, done, no, open again. */
    fun next(): BlockState = when (this) {
        PENDING -> DONE
        DONE -> NO
        NO -> PENDING
    }

    /** What is stored for a block (an open block has no row). */
    fun stored(): String? = when (this) {
        PENDING -> null
        DONE -> "DONE"
        NO -> "NO"
    }

    companion object {
        fun fromStored(value: String?): BlockState = when (value) {
            "DONE" -> DONE
            "NO" -> NO
            else -> PENDING
        }
    }
}

/** Pure rules of the Day view, kept apart from the screens so they can be tested. */
object DayLogic {
    /**
     * A block connected to habits always shows what the habits say today, so answering a habit anywhere in the app updates
     * the block: all yes is done, any no is no, anything else is open. A block without habits shows its own stored answer.
     */
    fun stateOf(habitOutcomes: List<Outcome?>, stored: BlockState): BlockState = when {
        habitOutcomes.isEmpty() -> stored
        habitOutcomes.any { it == Outcome.FAILURE } -> BlockState.NO
        habitOutcomes.all { it == Outcome.SUCCESS } -> BlockState.DONE
        else -> BlockState.PENDING
    }

    /**
     * The layout used on [date]: the one chosen for that date, else the one of its weekday. Null when there is none (an
     * override of 0 means "no plan today" even when the weekday has one).
     */
    fun presetFor(date: LocalDate, plan: List<DayPlanEntry>, overrides: List<DayOverride>): Long? {
        val chosen = overrides.firstOrNull { it.date == date }
        if (chosen != null) return chosen.presetId.takeIf { it != 0L }
        return plan.firstOrNull { it.weekday == date.dayOfWeek.value }?.presetId
    }

    /** The block that is going on at [nowMinutes] (minutes after midnight), or null in a gap or before the first. */
    fun currentIndex(blocks: List<DayBlock>, nowMinutes: Int): Int? {
        val index = blocks.indexOfLast { it.startMinutes <= nowMinutes }
        if (index < 0) return null
        val block = blocks[index]
        val end = if (block.endMinutes >= 0) block.endMinutes else blocks.getOrNull(index + 1)?.startMinutes ?: (24 * 60)
        return if (nowMinutes < end) index else null
    }

    /** "05:30" or "07:00 - 11:00". */
    fun timeText(block: DayBlock): String {
        fun hhmm(m: Int) = "%02d:%02d".format(m / 60, m % 60)
        return if (block.endMinutes >= 0) "${hhmm(block.startMinutes)} - ${hhmm(block.endMinutes)}" else hhmm(block.startMinutes)
    }
}
