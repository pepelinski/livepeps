package com.example.epeps_live.goals.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.TemporalAdjusters

/** How a weekly goal stands: [done] of [target] this week, and how many weeks in a row the target was met. */
data class GoalProgress(val done: Int, val target: Int, val weeksInARow: Int, val doneToday: Boolean) {
    val met: Boolean get() = done >= target
}

/** Pure rules for "N times per week" goals. Weeks run Monday to Sunday. */
object GoalStats {
    fun weekStart(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /**
     * [dates] are the days the goal was done. The streak counts finished weeks (back to the week the goal was created)
     * in which the target was met, plus the current week once it is met.
     */
    fun progress(target: Int, dates: Collection<LocalDate>, createdOn: LocalDate, today: LocalDate): GoalProgress {
        val perWeek = dates.groupingBy { weekStart(it) }.eachCount()
        val thisWeek = weekStart(today)
        val done = perWeek[thisWeek] ?: 0
        val firstWeek = weekStart(createdOn)

        var streak = if (done >= target) 1 else 0
        var week = thisWeek.minusWeeks(1)
        while (!week.isBefore(firstWeek) && (perWeek[week] ?: 0) >= target) {
            streak++
            week = week.minusWeeks(1)
        }
        return GoalProgress(done, target, streak, today in dates)
    }

    /** The longest run of weeks (from the week the goal was created; the current week only once met) in which the target was met. */
    fun bestStreak(target: Int, dates: Collection<LocalDate>, createdOn: LocalDate, today: LocalDate): Int {
        val perWeek = dates.groupingBy { weekStart(it) }.eachCount()
        val thisWeek = weekStart(today)
        var best = 0
        var run = 0
        var week = weekStart(createdOn)
        while (!week.isAfter(thisWeek)) {
            val met = (perWeek[week] ?: 0) >= target
            if (met) run++ else if (week != thisWeek) run = 0
            best = maxOf(best, run)
            week = week.plusWeeks(1)
        }
        return best
    }

    /** Still short of the target with hardly any slack left in the week: needing as many days as remain, or all but one. */
    fun atRisk(target: Int, done: Int, today: LocalDate): Boolean {
        val needed = target - done
        val daysLeft = 7 - (today.dayOfWeek.value - 1) // today counts
        return needed > 0 && needed >= daysLeft - 1
    }

    /** The next moment (strictly after [now]) that falls on [weekday] (1 = Monday) at [minutes] after midnight. */
    fun nextNudge(now: LocalDateTime, weekday: Int, minutes: Int): LocalDateTime {
        val day = DayOfWeek.of(weekday.coerceIn(1, 7))
        var candidate = now.toLocalDate().with(TemporalAdjusters.nextOrSame(day)).atTime(minutes / 60, minutes % 60)
        if (!candidate.isAfter(now)) candidate = candidate.plusWeeks(1)
        return candidate
    }
}

