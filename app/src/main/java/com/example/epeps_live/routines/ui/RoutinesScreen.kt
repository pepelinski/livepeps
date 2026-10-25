package com.example.epeps_live.routines.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.epeps_live.routines.data.RoutineSummary
import com.example.epeps_live.ui.MainBottomBar

/** The Routines tab: one card per routine with a Start button; + creates a new one and opens its editor. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutinesScreen(
    viewModel: RoutinesViewModel,
    onSelectTab: (String) -> Unit,
    onBack: () -> Unit,
    onOpenRoutine: (Long) -> Unit,
    onStartRoutine: (Long) -> Unit,
) {
    val summaries by viewModel.summaries.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Routines") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
        bottomBar = { MainBottomBar("sport", onSelectTab) },
        floatingActionButton = { FloatingActionButton(onClick = { viewModel.create(onOpenRoutine) }) { Text("+") } },
    ) { padding ->
        val list = summaries
        when {
            list == null -> Box(Modifier.fillMaxSize().padding(padding))
            list.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No routines yet. Tap + to create one.", style = MaterialTheme.typography.bodyLarge)
            }
            else -> LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(list, key = { it.routine.id }) { summary ->
                    RoutineCard(summary, onOpen = { onOpenRoutine(summary.routine.id) }, onStart = { onStartRoutine(summary.routine.id) })
                }
            }
        }
    }
}

@Composable
private fun RoutineCard(summary: RoutineSummary, onOpen: () -> Unit, onStart: () -> Unit) {
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(summary.routine.name.ifBlank { "Routine" }, style = MaterialTheme.typography.titleMedium)
                Text(
                    if (summary.stepCount == 1) "1 exercise" else "${summary.stepCount} exercises",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Button(onClick = onStart, enabled = summary.stepCount > 0) { Text("Start") }
        }
    }
}
