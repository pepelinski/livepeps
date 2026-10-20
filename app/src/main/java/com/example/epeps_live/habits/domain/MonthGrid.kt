package com.example.epeps_live.habits.domain

import java.time.LocalDate
import java.time.YearMonth

/** Lays a month out as calendar cells, Monday first. Null cells pad the first and last week. */
object MonthGrid {
    fun cells(month: YearMonth): List<LocalDate?> {
        val leading = month.atDay(1).dayOfWeek.value - 1
        val days = (1..month.lengthOfMonth()).map { month.atDay(it) }
        val trailing = (7 - (leading + days.size) % 7) % 7
        return List(leading) { null } + days + List(trailing) { null }
    }
}
