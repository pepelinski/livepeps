package com.example.epeps_live.timer.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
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
import com.example.epeps_live.timer.data.RoundOverride
import com.example.epeps_live.timer.data.TimerPreset
import com.example.epeps_live.timer.data.TimerRepository
import com.example.epeps_live.timer.domain.PhaseKind
import com.example.epeps_live.timer.domain.RoundTimes
import com.example.epeps_live.timer.domain.TimerPlan
import com.example.epeps_live.ui.NumberDialog
import com.example.epeps_live.ui.StepperRow
import com.example.epeps_live.util.formatTime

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
 * The timer form: work, rest, rounds and get-ready, with the total, and the per-round times tucked away
 * under "Customize rounds". Every change is saved at once, so the form always shows the last-used timer.
 */
@Composable
fun TimerForm(draft: TimerPreset, overrides: List<RoundOverride>, viewModel: TimerViewModel) {
    var editing by remember { mutableStateOf<EditTarget?>(null) }
    var showRounds by rememberSaveable { mutableStateOf(false) }
    val p = draft
    val byRound = overrides.associateBy { it.roundNumber }
    val plan = TimerRepository.plan(p, byRound.mapValues { RoundTimes(it.value.workSeconds, it.value.restSeconds) })

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StepperRow(
                    "Work", formatTime(p.workSeconds),
                    onMinus = { viewModel.updateDraft(p.copy(workSeconds = (p.workSeconds - 5).coerceAtLeast(1))) },
                    onPlus = { viewModel.updateDraft(p.copy(workSeconds = (p.workSeconds + 5).coerceAtMost(MAX_SECONDS))) },
                    onEdit = { editing = EditTarget.Work },
                )
                StepperRow(
                    "Rest", formatTime(p.restSeconds),
                    onMinus = { viewModel.updateDraft(p.copy(restSeconds = (p.restSeconds - 5).coerceAtLeast(0))) },
                    onPlus = { viewModel.updateDraft(p.copy(restSeconds = (p.restSeconds + 5).coerceAtMost(MAX_SECONDS))) },
                    onEdit = { editing = EditTarget.Rest },
                )
                StepperRow(
                    "Rounds", p.rounds.toString(),
                    onMinus = { viewModel.updateDraft(p.copy(rounds = (p.rounds - 1).coerceAtLeast(1))) },
                    onPlus = { viewModel.updateDraft(p.copy(rounds = (p.rounds + 1).coerceAtMost(99))) },
                    onEdit = { editing = EditTarget.Rounds },
                )
                StepperRow(
                    "Get ready", formatTime(p.getReadySeconds),
                    onMinus = { viewModel.updateDraft(p.copy(getReadySeconds = (p.getReadySeconds - 5).coerceAtLeast(0))) },
                    onPlus = { viewModel.updateDraft(p.copy(getReadySeconds = (p.getReadySeconds + 5).coerceAtMost(60))) },
                    onEdit = { editing = EditTarget.GetReady },
                )
                Text(
                    "Total: ${formatTime(TimerPlan.totalSeconds(plan))}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                // Spell out what the total is made of; the last round has no rest, so it is not rounds x (work + rest).
                val parts = listOf("work" to PhaseKind.WORK, "rest" to PhaseKind.REST, "get ready" to PhaseKind.GET_READY)
                    .map { (label, kind) -> label to plan.filter { it.kind == kind }.sumOf { it.seconds } }
                    .filter { it.second > 0 }
                Text(
                    parts.joinToString(" + ") { "${it.first} ${formatTime(it.second)}" } + ". No rest after the last round.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
}

@Composable
internal fun SwitchLine(label: String, hint: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall)
        }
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
    EditTarget.Work -> DialogSpec("Work time", p.workSeconds, 1..MAX_SECONDS, "s") { vm, v -> vm.updateDraft(p.copy(workSeconds = v)) }
    EditTarget.Rest -> DialogSpec("Rest time", p.restSeconds, 0..MAX_SECONDS, "s") { vm, v -> vm.updateDraft(p.copy(restSeconds = v)) }
    EditTarget.Rounds -> DialogSpec("Rounds", p.rounds, 1..99, "") { vm, v -> vm.updateDraft(p.copy(rounds = v)) }
    EditTarget.GetReady -> DialogSpec("Get ready", p.getReadySeconds, 0..60, "s") { vm, v -> vm.updateDraft(p.copy(getReadySeconds = v)) }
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
