package com.example.epeps_live.day.domain

import com.example.epeps_live.day.data.DayBlock
import com.example.epeps_live.day.data.DayOverride
import com.example.epeps_live.day.data.DayPhase
import com.example.epeps_live.day.data.DayPhaseAddon
import com.example.epeps_live.day.data.DayPhasePlan
import com.example.epeps_live.habits.data.Outcome
import java.time.LocalDate

/** How a block stands on a day. */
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

/** What a date is planned as: the phase in force, its base layout and the add-ons merged into it. */
data class PlannedDay(val phase: DayPhase?, val baseId: Long?, val addonIds: List<Long>) {
    /** Every layout whose blocks make up the day, base first. */
    val presetIds: List<Long> get() = listOfNotNull(baseId) + addonIds
}

/** Pure rules of the Day view, kept apart from the screens so they can be tested. */
object DayLogic {
    /**
     * A block connected to habits always shows what the habits say, so answering a habit anywhere in the app updates the
     * block: all yes is done, any no is no, anything else is open. A block without habits shows its own stored answer.
     */
    fun stateOf(habitOutcomes: List<Outcome?>, stored: BlockState): BlockState = when {
        habitOutcomes.isEmpty() -> stored
        habitOutcomes.any { it == Outcome.FAILURE } -> BlockState.NO
        habitOutcomes.all { it == Outcome.SUCCESS } -> BlockState.DONE
        else -> BlockState.PENDING
    }

    /**
     * The phase in force on [date]: one whose dates include it (an empty start or end is open). Several can match; the one
     * that started last wins, and a phase without dates only wins when no dated phase matches.
     */
    fun activePhase(date: LocalDate, phases: List<DayPhase>): DayPhase? =
        phases
            .filter { (it.startDate == null || !date.isBefore(it.startDate)) && (it.endDate == null || !date.isAfter(it.endDate)) }
            .maxWithOrNull(compareBy<DayPhase>({ it.startDate != null }, { it.startDate ?: LocalDate.MIN }, { it.id }))

    /**
     * What [date] is planned as: the weekly plan of the phase in force, unless the date has its own base layout (an override
     * of 0 means no plan that day at all). Add-ons follow the weekday of the phase either way, except on a "no plan" day.
     */
    fun plannedFor(
        date: LocalDate,
        phases: List<DayPhase>,
        plan: List<DayPhasePlan>,
        addons: List<DayPhaseAddon>,
        overrides: List<DayOverride>,
    ): PlannedDay {
        val phase = activePhase(date, phases)
        val weekday = date.dayOfWeek.value
        val chosen = overrides.firstOrNull { it.date == date }
        if (chosen != null && chosen.presetId == 0L) return PlannedDay(phase, null, emptyList())
        val base = chosen?.presetId ?: phase?.let { p -> plan.firstOrNull { it.phaseId == p.id && it.weekday == weekday }?.presetId }
        val extras = phase?.let { p -> addons.filter { it.phaseId == p.id && it.weekday == weekday }.map { it.presetId }.distinct() }.orEmpty()
        return PlannedDay(phase, base, extras)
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

    /** "Yesterday", "Today", "Tomorrow", else the weekday and date; the caller formats the date. */
    fun relativeName(date: LocalDate, today: LocalDate): String? = when (date.toEpochDay() - today.toEpochDay()) {
        -1L -> "Yesterday"
        0L -> "Today"
        1L -> "Tomorrow"
        else -> null
    }
}
