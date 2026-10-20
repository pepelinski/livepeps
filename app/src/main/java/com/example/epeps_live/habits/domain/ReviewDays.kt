package com.example.epeps_live.habits.domain

import java.time.LocalDate

object ReviewDays {
    /**
     * The days a review should offer for one habit: unanswered days in the last [windowDays] days, up to
     * yesterday (today is still in progress), and never before the habit existed. Oldest first.
     */
    fun open(createdAt: LocalDate, answered: Set<LocalDate>, today: LocalDate, windowDays: Int): List<LocalDate> {
        val windowStart = today.minusDays(windowDays.toLong())
        val first = if (createdAt.isAfter(windowStart)) createdAt else windowStart
        val days = mutableListOf<LocalDate>()
        var day = first
        while (day.isBefore(today)) {
            if (day !in answered) days += day
            day = day.plusDays(1)
        }
        return days
    }
}
