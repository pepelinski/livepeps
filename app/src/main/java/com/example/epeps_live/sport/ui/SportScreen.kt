package com.example.epeps_live.sport.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.epeps_live.R
import com.example.epeps_live.ui.MainBottomBar
import com.example.epeps_live.util.formatTime
import com.example.epeps_live.workouts.data.WorkoutLog
import com.example.epeps_live.workouts.domain.ExerciseTotal
import com.example.epeps_live.workouts.domain.WorkoutStats
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)
private const val RECENT_LIMIT = 30

/**
 * The Sport tab: a short menu of what to do, and below it the log of what was done. The log has two views: **Recent**
 * (date, exercise, routine and the reps or time of each line, newest first) and **Per exercise** (how often and the
 * total reps and time of each exercise), both ending in a grand total. The interval timer keeps its own tab.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SportScreen(viewModel: SportViewModel, onSelectTab: (String) -> Unit, onOpen: (String) -> Unit) {
    val log by viewModel.log.collectAsStateWithLifecycle()
    var perExercise by rememberSaveable { mutableStateOf(false) }
    var showAll by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text("Sport") }) },
        bottomBar = { MainBottomBar("sport", onSelectTab) },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { SportTile("Routines", "Step through a list of exercises", R.drawable.ic_list) { onOpen("routines") } }
            item { SportTile("Gambler", "Spin for a random exercise", R.drawable.ic_casino) { onOpen("gambler") } }
            item { SportTile("Jump rope", "Spin for a random jump rope workout", R.drawable.ic_repeat) { onOpen("jumprope") } }
            item { SportTile("Exercises", "Your exercise library", R.drawable.ic_fitness) { onOpen("exercises") } }

            val entries = log
            item {
                Text("Log", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 12.dp))
            }
            if (entries.isNullOrEmpty()) {
                item {
                    Text(
                        "Nothing logged yet. A finished timer, jump rope workout or routine, and a gambler exercise marked Did it, appear here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !perExercise, onClick = { perExercise = false }, label = { Text("Recent") })
                        FilterChip(selected = perExercise, onClick = { perExercise = true }, label = { Text("Per exercise") })
                    }
                }
                if (perExercise) {
                    val totals = WorkoutStats.totalsPerExercise(entries)
                    items(totals, key = { "total-" + it.name.lowercase() }) { TotalLine(it) }
                } else {
                    val newest = WorkoutStats.newestFirst(entries)
                    val shown = if (showAll) newest else newest.take(RECENT_LIMIT)
                    items(shown, key = { "log-" + it.id }) { LogLine(it) }
                    if (newest.size > RECENT_LIMIT) {
                        item {
                            TextButton(onClick = { showAll = !showAll }) {
                                Text(if (showAll) "Show fewer" else "Show all ${newest.size} lines")
                            }
                        }
                    }
                }
                item { GrandTotalCard(entries) }
            }
        }
    }
}

@Composable
private fun SportTile(title: String, subtitle: String, icon: Int, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** What one line did: "12 reps", "0:45", or "-" when neither is known. */
private fun amount(entry: WorkoutLog): String = when {
    entry.reps > 0 -> "${entry.reps} reps"
    entry.seconds > 0 -> formatTime(entry.seconds)
    else -> "-"
}

@Composable
private fun LogLine(entry: WorkoutLog) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(entry.name.ifBlank { entry.kind.label }, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(
                    entry.date.format(dateFormat) + if (entry.routine.isNotBlank()) "  |  ${entry.routine}" else "  |  ${entry.kind.label}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(amount(entry), style = MaterialTheme.typography.bodyLarge)
        }
        HorizontalDivider(Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun TotalLine(total: ExerciseTotal) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(total.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(
                    if (total.times == 1) "1 time" else "${total.times} times",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(totalText(total.reps, total.seconds), style = MaterialTheme.typography.bodyLarge)
        }
        HorizontalDivider(Modifier.padding(top = 8.dp))
    }
}

/** "120 reps", "12 min", or both. */
private fun totalText(reps: Int, seconds: Int): String =
    listOfNotNull(
        if (reps > 0) "$reps reps" else null,
        if (seconds > 0) WorkoutStats.duration(seconds) else null,
    ).joinToString("  |  ").ifBlank { "-" }

@Composable
private fun GrandTotalCard(entries: List<WorkoutLog>) {
    val total = WorkoutStats.grandTotal(entries)
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Total", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (total.sessions == 1) "1 session" else "${total.sessions} sessions",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(totalText(total.reps, total.seconds), style = MaterialTheme.typography.titleMedium)
        }
    }
}
