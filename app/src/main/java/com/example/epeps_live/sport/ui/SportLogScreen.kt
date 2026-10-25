package com.example.epeps_live.sport.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import com.example.epeps_live.exercises.data.CategoryColorRepository
import com.example.epeps_live.ui.CategoryCard
import com.example.epeps_live.ui.ColorPickerDialog
import com.example.epeps_live.workouts.domain.RecentEntry
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
 * The sport log, opened from the Sport menu. Two views: **Recent** (date, exercise, routine and the reps or time of each
 * line, newest first) and **Per exercise** (how often and the total reps and time of each exercise), both ending in a
 * grand total.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SportLogScreen(viewModel: SportViewModel, onSelectTab: (String) -> Unit, onBack: () -> Unit) {
    val log by viewModel.log.collectAsStateWithLifecycle()
    var perExercise by rememberSaveable { mutableStateOf(false) }
    var showAll by rememberSaveable { mutableStateOf(false) }
    val categoryOf by viewModel.categoryOf.collectAsStateWithLifecycle()
    val colors by viewModel.categoryColors.collectAsStateWithLifecycle()
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    var pickingColorFor by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<RecentEntry?>(null) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Log") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
        bottomBar = { MainBottomBar("sport", onSelectTab) },
    ) { padding ->
        val entries = log
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (entries.isNullOrEmpty()) {
                item {
                    Text(
                        if (entries == null) "" else "Nothing logged yet. A finished timer, jump rope workout or routine, and a gambler exercise marked Did it, appear here.",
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
                    val groups = WorkoutStats.totalsByCategory(entries) { categoryOf[it.trim().lowercase()] }
                    items(groups, key = { "category-" + it.category }) { group ->
                        val open = expanded[group.category] == true
                        CategoryCard(
                            title = "${group.category} (${group.exercises.size})",
                            colorIndex = CategoryColorRepository.lookup(colors, group.category),
                            open = open,
                            onToggle = { expanded[group.category] = !open },
                            onPickColor = { pickingColorFor = group.category },
                        ) {
                            group.exercises.forEachIndexed { index, total ->
                                if (index > 0) HorizontalDivider()
                                TotalLine(total)
                            }
                        }
                    }
                } else {
                    val newest = WorkoutStats.recent(entries)
                    val shown = if (showAll) newest else newest.take(RECENT_LIMIT)
                    items(shown, key = { it.key }) { RecentLine(it) { deleting = it } }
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
        deleting?.let { entry ->
            AlertDialog(
                onDismissRequest = { deleting = null },
                title = { Text("Delete this entry?") },
                text = { Text("${entry.title} (${entry.date.format(dateFormat)}) is removed from the log and from the totals.") },
                confirmButton = { TextButton(onClick = { viewModel.delete(entry.lineIds); deleting = null }) { Text("Delete") } },
                dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
            )
        }
        pickingColorFor?.let { category ->
            ColorPickerDialog(
                title = "Colour for $category",
                selected = CategoryColorRepository.lookup(colors, category),
                onPick = { viewModel.setCategoryColor(category, it); pickingColorFor = null },
                onDismiss = { pickingColorFor = null },
            )
        }
    }
}

@Composable
private fun RecentLine(entry: RecentEntry, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(entry.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text(
                    entry.date.format(dateFormat) + "  |  " + entry.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(totalText(entry.reps, entry.seconds), style = MaterialTheme.typography.bodyLarge)
        }
        HorizontalDivider(Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun TotalLine(total: ExerciseTotal) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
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




