package com.example.epeps_live.score

import kotlinx.coroutines.flow.Flow

/** One line of a table: a name and one display string per column. */
data class ScoreRow(
    val title: String,
    val values: List<String>,
)

/**
 * A small table about one kind of thing, e.g. the Do habits with columns Total / Current / Longest.
 * Values are plain strings so every function can show what suits it ("12", "3:45", "20 km").
 */
data class ScoreTable(
    val id: String,
    /** The function it belongs to, used as the section heading, e.g. "Habits". */
    val category: String,
    val title: String,
    val columns: List<String>,
    val rows: List<ScoreRow>,
)

/**
 * Implemented once per function that wants to appear on the score screen. The screen knows nothing
 * about habits or sport; it shows whatever tables the registered sources produce.
 */
interface ScoreSource {
    val tables: Flow<List<ScoreTable>>
}
