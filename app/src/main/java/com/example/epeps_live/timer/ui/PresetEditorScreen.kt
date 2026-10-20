package com.example.epeps_live.timer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.epeps_live.timer.data.RoundOverride
import com.example.epeps_live.timer.data.TimerPreset
import com.example.epeps_live.timer.data.TimerRepository
import com.example.epeps_live.timer.domain.RoundTimes
import com.example.epeps_live.timer.domain.TimerPlan
import com.example.epeps_live.timer.domain.formatTime

/** What the number dialog is currently editing. */
private sealed interface EditTarget {
    data object Work : EditTarget
    data object Rest : EditTarget
    data object Rounds : EditTarget
    data object GetReady : EditTarget
    data class RoundWork(val round: Int) : EditTarget
    data class RoundRest(val round: Int) : EditTarget
}

private const val MAX_SECONDS = 3599

/**
 * Simple by default: work, rest, rounds and get-ready. Every change is saved at once. Per-round times
 * are tucked away under "Customize rounds" and only stored for rounds that differ from the defaults.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresetEditorScreen(
    presetId: Long,
    viewModel: TimerViewModel,
    onBack: () -> Unit,
    onOpenRun: () -> Unit,
) {
    val preset by remember(presetId) { viewModel.preset(presetId) }.collectAsStateWithLifecycle(initialValue = null)
    val overrides by remember(presetId) { viewModel.overrides(presetId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val startGate = rememberNotificationGate { viewModel.start(presetId, onOpenRun) }
    var editing by remember { mutableStateOf<EditTarget?>(null) }
    var showRounds by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Edit timer") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        val p = preset
        if (p == null) {
            Box(Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }
        val byRound = overrides.associateBy { it.roundNumber }
        val plan = TimerRepository.plan(p, byRound.mapValues { RoundTimes(it.value.workSeconds, it.value.restSeconds) })

        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            var name by remember(p.id) { mutableStateOf(p.name) }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; viewModel.updatePreset(p.copy(name = it)) },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StepperRow(
                        "Work", formatTime(p.workSeconds),
                        onMinus = { viewModel.updatePreset(p.copy(workSeconds = (p.workSeconds - 5).coerceAtLeast(1))) },
                        onPlus = { viewModel.updatePreset(p.copy(workSeconds = (p.workSeconds + 5).coerceAtMost(MAX_SECONDS))) },
                        onEdit = { editing = EditTarget.Work },
                    )
                    StepperRow(
                        "Rest", formatTime(p.restSeconds),
                        onMinus = { viewModel.updatePreset(p.copy(restSeconds = (p.restSeconds - 5).coerceAtLeast(0))) },
                        onPlus = { viewModel.updatePreset(p.copy(restSeconds = (p.restSeconds + 5).coerceAtMost(MAX_SECONDS))) },
                        onEdit = { editing = EditTarget.Rest },
                    )
                    StepperRow(
                        "Rounds", p.rounds.toString(),
                        onMinus = { viewModel.updatePreset(p.copy(rounds = (p.rounds - 1).coerceAtLeast(1))) },
                        onPlus = { viewModel.updatePreset(p.copy(rounds = (p.rounds + 1).coerceAtMost(99))) },
                        onEdit = { editing = EditTarget.Rounds },
                    )
                    StepperRow(
                        "Get ready", formatTime(p.getReadySeconds),
                        onMinus = { viewModel.updatePreset(p.copy(getReadySeconds = (p.getReadySeconds - 5).coerceAtLeast(0))) },
                        onPlus = { viewModel.updatePreset(p.copy(getReadySeconds = (p.getReadySeconds + 5).coerceAtMost(60))) },
                        onEdit = { editing = EditTarget.GetReady },
                    )
                    Text(
                        "Total: ${formatTime(TimerPlan.totalSeconds(plan))}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SwitchLine("Sound", p.sound) { viewModel.updatePreset(p.copy(sound = it)) }
                    SwitchLine("Vibration", p.vibration) { viewModel.updatePreset(p.copy(vibration = it)) }
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth().clickable { showRounds = !showRounds },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Customize rounds", style = MaterialTheme.typography.titleMedium)
                            val custom = byRound.keys.count { it <= p.rounds }
                            Text(
                                if (custom == 0) "All rounds the same" else "$custom customized",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        Text(if (showRounds) "Hide" else "Edit", color = MaterialTheme.colorScheme.primary)
                    }
                    if (showRounds) {
                        for (round in 1..p.rounds) {
                            RoundRow(
                                round = round,
                                preset = p,
                                override = byRound[round],
                                onEditWork = { editing = EditTarget.RoundWork(round) },
                                onEditRest = { editing = EditTarget.RoundRest(round) },
                                onReset = { viewModel.setRoundTimes(p.id, round, null, null) },
                            )
                        }
                    }
                }
            }

            Button(onClick = startGate, modifier = Modifier.fillMaxWidth()) { Text("Start") }
            OutlinedButton(
                onClick = { confirmDelete = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("Delete timer") }
        }

        editing?.let { target ->
            val dialog = dialogFor(target, p, byRound)
            NumberDialog(
                title = dialog.title,
                initial = dialog.initial,
                range = dialog.range,
                suffix = dialog.suffix,
                onDismiss = { editing = null },
                onConfirm = {
                    dialog.apply(viewModel, it)
                    editing = null
                },
            )
        }

        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Delete timer?") },
                text = { Text("\"${p.name}\" will be removed permanently.") },
                confirmButton = {
                    TextButton(
                        onClick = { confirmDelete = false; viewModel.deletePreset(p.id); onBack() },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) { Text("Delete") }
                },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
            )
        }
    }
}

@Composable
private fun SwitchLine(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** One round: its work and rest time. Values that differ from the defaults are highlighted. */
@Composable
private fun RoundRow(
    round: Int,
    preset: TimerPreset,
    override: RoundOverride?,
    onEditWork: () -> Unit,
    onEditRest: () -> Unit,
    onReset: () -> Unit,
) {
    val isLast = round == preset.rounds
    val customColor = MaterialTheme.colorScheme.primary
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Round $round", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        TextButton(onClick = onEditWork) {
            Text(
                "Work ${formatTime(override?.workSeconds ?: preset.workSeconds)}",
                color = if (override?.workSeconds != null) customColor else MaterialTheme.colorScheme.onSurface,
            )
        }
        if (isLast) {
            Text("no rest", Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.bodySmall)
        } else {
            TextButton(onClick = onEditRest) {
                Text(
                    "Rest ${formatTime(override?.restSeconds ?: preset.restSeconds)}",
                    color = if (override?.restSeconds != null) customColor else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        TextButton(onClick = onReset, enabled = override != null) { Text("Reset") }
    }
}

private class DialogSpec(
    val title: String,
    val initial: Int,
    val range: IntRange,
    val suffix: String,
    val apply: (TimerViewModel, Int) -> Unit,
)

private fun dialogFor(target: EditTarget, p: TimerPreset, byRound: Map<Int, RoundOverride>): DialogSpec = when (target) {
    EditTarget.Work -> DialogSpec("Work time", p.workSeconds, 1..MAX_SECONDS, "s") { vm, v -> vm.updatePreset(p.copy(workSeconds = v)) }
    EditTarget.Rest -> DialogSpec("Rest time", p.restSeconds, 0..MAX_SECONDS, "s") { vm, v -> vm.updatePreset(p.copy(restSeconds = v)) }
    EditTarget.Rounds -> DialogSpec("Rounds", p.rounds, 1..99, "") { vm, v -> vm.updatePreset(p.copy(rounds = v)) }
    EditTarget.GetReady -> DialogSpec("Get ready", p.getReadySeconds, 0..60, "s") { vm, v -> vm.updatePreset(p.copy(getReadySeconds = v)) }
    is EditTarget.RoundWork -> {
        val current = byRound[target.round]
        DialogSpec("Round ${target.round} work", current?.workSeconds ?: p.workSeconds, 1..MAX_SECONDS, "s") { vm, v ->
            // Equal to the default means "follow the default" again.
            vm.setRoundTimes(p.id, target.round, if (v == p.workSeconds) null else v, current?.restSeconds)
        }
    }
    is EditTarget.RoundRest -> {
        val current = byRound[target.round]
        DialogSpec("Round ${target.round} rest", current?.restSeconds ?: p.restSeconds, 0..MAX_SECONDS, "s") { vm, v ->
            vm.setRoundTimes(p.id, target.round, current?.workSeconds, if (v == p.restSeconds) null else v)
        }
    }
}
