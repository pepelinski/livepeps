package com.example.epeps_live.timer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.epeps_live.util.formatTime
import com.example.epeps_live.timer.service.TimerSession
import com.example.epeps_live.ui.MainBottomBar

/**
 * The Timer tab: the timer form on top, then Start, then the preset tools (load one, or save what is in
 * the form). Presets are not listed on the screen, they live behind the two buttons.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerScreen(viewModel: TimerViewModel, onSelectTab: (String) -> Unit, onBack: () -> Unit, onOpenRun: () -> Unit) {
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val overrides by viewModel.draftOverrides.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val running by TimerSession.state.collectAsStateWithLifecycle()
    val startGate = rememberNotificationGate { viewModel.start(onOpenRun) }
    var showLoad by remember { mutableStateOf(false) }
    var showSave by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Timer") },
                navigationIcon = { androidx.compose.material3.TextButton(onClick = onBack) { Text("Back") } },
            )
        },
        bottomBar = { MainBottomBar("sport", onSelectTab) },
    ) { padding ->
        val d = draft
        if (d == null) {
            Box(Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }

        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            running?.let { state ->
                Card(onClick = onOpenRun, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Timer running", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Text(
                            if (state.finished) "Workout complete. Tap to open." else "Tap to open it.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            TimerForm(d, overrides, viewModel)

            settings?.let { alerts ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SwitchLine("Sound", "Applies to every timer", alerts.sound) { viewModel.setAlerts(it, alerts.vibration) }
                        SwitchLine("Vibration", null, alerts.vibration) { viewModel.setAlerts(alerts.sound, it) }
                    }
                }
            }

            Button(onClick = startGate, modifier = Modifier.fillMaxWidth()) { Text("Start") }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { showLoad = true }, modifier = Modifier.weight(1f)) { Text("Load preset") }
                OutlinedButton(onClick = { showSave = true }, modifier = Modifier.weight(1f)) { Text("Save as preset") }
            }
        }
    }

    if (showLoad) {
        LoadPresetDialog(
            presets = presets.orEmpty(),
            onPick = { viewModel.loadPreset(it); showLoad = false },
            onDelete = viewModel::deletePreset,
            onDismiss = { showLoad = false },
        )
    }
    if (showSave) {
        SavePresetDialog(
            existingNames = presets.orEmpty().map { it.name },
            onSave = { viewModel.savePreset(it); showSave = false },
            onDismiss = { showSave = false },
        )
    }
}

/** Pick a saved preset to load into the form, or delete one. */
@Composable
private fun LoadPresetDialog(
    presets: List<TimerPreset>,
    onPick: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var toDelete by remember { mutableStateOf<TimerPreset?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Load preset") },
        text = {
            if (presets.isEmpty()) {
                Text("No presets saved yet. Set up a timer and use \"Save as preset\".")
            } else {
                Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                    presets.forEachIndexed { index, preset ->
                        if (index > 0) HorizontalDivider()
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(onClick = { onPick(preset.id) }, modifier = Modifier.weight(1f)) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(preset.name.ifBlank { "Timer" }, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${formatTime(preset.workSeconds)} work, ${formatTime(preset.restSeconds)} rest, ${preset.rounds} rounds",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                            TextButton(
                                onClick = { toDelete = preset },
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            ) { Text("Delete") }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )

    toDelete?.let { preset ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Delete preset?") },
            text = { Text("\"${preset.name}\" will be removed permanently.") },
            confirmButton = {
                TextButton(
                    onClick = { onDelete(preset.id); toDelete = null },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun SavePresetDialog(existingNames: List<String>, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    val replaces = existingNames.any { it.equals(name.trim(), ignoreCase = true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save as preset") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                )
                if (replaces) {
                    Text(
                        "A preset with this name exists. Saving replaces it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name) }, enabled = name.isNotBlank()) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
