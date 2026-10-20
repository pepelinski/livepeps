package com.example.epeps_live.leaderboard

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Shows whichever boards the registered sources provide, one at a time, picked with the chips. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardScreen(boards: List<LeaderboardBoard>?, onBack: () -> Unit) {
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Leaderboard") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        if (boards == null) {
            Box(Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }
        if (boards.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Nothing to rank yet.")
            }
            return@Scaffold
        }
        val board = boards.firstOrNull { it.id == selectedId } ?: boards.first()
        val ranked = Ranking.rank(board.entries)

        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                boards.forEach {
                    FilterChip(
                        selected = it.id == board.id,
                        onClick = { selectedId = it.id },
                        label = { Text(it.title) },
                    )
                }
            }
            Text(
                board.category,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            if (ranked.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No entries yet.") }
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    itemsIndexed(ranked) { index, (rank, entry) ->
                        if (index > 0) HorizontalDivider()
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                rank.toString(),
                                modifier = Modifier.width(36.dp),
                                style = MaterialTheme.typography.titleLarge,
                                color = if (rank <= 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                            Column(Modifier.weight(1f)) {
                                Text(entry.title, style = MaterialTheme.typography.bodyLarge)
                                if (entry.detail != null) {
                                    Text(
                                        entry.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            // Units are plural words ("days", "workouts"); a single one drops the trailing s.
                            val unit = if (entry.value == 1) board.unit.removeSuffix("s") else board.unit
                            Text("${entry.value} $unit", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }
    }
}
