package com.example.epeps_live.timer.ui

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.epeps_live.timer.data.TimerPreset
import com.example.epeps_live.timer.domain.formatTime
import com.example.epeps_live.timer.service.TimerSession
import com.example.epeps_live.ui.MainBottomBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerListScreen(
    viewModel: TimerViewModel,
    onSelectTab: (String) -> Unit,
    onOpenPreset: (Long) -> Unit,
    onOpenRun: () -> Unit,
) {
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val running by TimerSession.state.collectAsStateWithLifecycle()
    var pendingStart by remember { mutableStateOf<Long?>(null) }
    val startGate = rememberNotificationGate { pendingStart?.let { id -> viewModel.start(id, onOpenRun) } }

    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text("Timer") }) },
        bottomBar = { MainBottomBar("timer", onSelectTab) },
        floatingActionButton = {
            FloatingActionButton(onClick = { viewModel.createPreset(onOpenPreset) }) { Text("+") }
        },
    ) { padding ->
        val list = presets
        when {
            list == null -> Box(Modifier.fillMaxSize().padding(padding))
            list.isEmpty() && running == null -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No timers yet. Tap + to create one.", style = MaterialTheme.typography.bodyLarge)
            }
            else -> LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                running?.let { state ->
                    item(key = "running") {
                        Card(onClick = onOpenRun, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Text("Running: ${state.name}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                Text(if (state.finished) "Workout complete. Tap to open." else "Tap to open the timer.", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
                items(list, key = { it.id }) { preset ->
                    PresetCard(
                        preset,
                        onOpen = { onOpenPreset(preset.id) },
                        onStart = { pendingStart = preset.id; startGate() },
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetCard(preset: TimerPreset, onOpen: () -> Unit, onStart: () -> Unit) {
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(preset.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${formatTime(preset.workSeconds)} work, ${formatTime(preset.restSeconds)} rest, ${preset.rounds} rounds",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Button(onClick = onStart) { Text("Start") }
        }
    }
}
