package com.example.epeps_live.workouts.score

import com.example.epeps_live.data.Today
import com.example.epeps_live.score.ScoreSource
import com.example.epeps_live.score.ScoreTable
import com.example.epeps_live.workouts.data.WorkoutRepository
import com.example.epeps_live.workouts.domain.WorkoutStats
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** The sport tables on the Score screen: how many sessions, and how long the timed ones took. Empty until something is logged. */
class SportScoreSource(repository: WorkoutRepository) : ScoreSource {
    override val tables: Flow<List<ScoreTable>> = combine(repository.observeAll(), Today.flow) { log, today ->
        buildList {
            val counts = WorkoutStats.countRows(log, today)
            if (counts.isNotEmpty()) add(ScoreTable("sport-sessions", "Sport", "Sessions", listOf("Week", "Month", "Total"), counts))
            val time = WorkoutStats.timeRows(log, today)
            if (time.isNotEmpty()) add(ScoreTable("sport-time", "Sport", "Time", listOf("Week", "Month", "Total"), time))
            val entries = WorkoutStats.logRows(log)
            if (entries.isNotEmpty()) add(ScoreTable("sport-log", "Sport", "Log", listOf("Date", "Time"), entries))
        }
    }
}

