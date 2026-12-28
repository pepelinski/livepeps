package com.example.epeps_live.day.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.epeps_live.data.Today
import com.example.epeps_live.day.data.DayBlock
import com.example.epeps_live.day.data.DayBlockLink
import com.example.epeps_live.day.data.DayLinkType
import com.example.epeps_live.day.data.DayPhase
import com.example.epeps_live.day.domain.DayLogic
import com.example.epeps_live.ui.ColorDot
import com.example.epeps_live.ui.ColorPalette
import com.example.epeps_live.ui.ColorPickerDialog
import com.example.epeps_live.ui.tintedCardColors
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val phaseDate: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)

private fun phaseDates(phase: DayPhase): String = when {
    phase.startDate != null && phase.endDate != null -> "${phase.startDate.format(phaseDate)} to ${phase.endDate.format(phaseDate)}"
    phase.startDate != null -> "from ${phase.startDate.format(phaseDate)}"
    phase.endDate != null -> "until ${phase.endDate.format(phaseDate)}"
    else -> "no dates (used when no other phase fits)"
}

/**
 * Phases (each with its own weekly plan), base layouts (a whole day) and add-ons (extra blocks merged into a base on
 * the weekdays they are assigned to).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayLayoutsScreen(viewModel: DayViewModel, onBack: () -> Unit, onOpenPreset: (Long) -> Unit, onOpenPhase: (Long) -> Unit) {
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val phases by viewModel.phases.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf<String?>(null) } // "phase", "base" or "addon"
    val active = DayLogic.activePhase(Today.flow.value, phases)

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Layouts") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { Text("Phases", style = MaterialTheme.typography.titleLarge) }
            item {
                Text(
                    "A phase has its own weekly plan, such as an exam period and a lecture period. It switches on by its dates.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(phases, key = { "phase-" + it.id }) { phase ->
                Card(onClick = { onOpenPhase(phase.id) }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(phase.name, style = MaterialTheme.typography.titleMedium)
                            Text(phaseDates(phase), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(if (phase.id == active?.id) "active now" else "Edit", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            item { Button(onClick = { creating = "phase" }, modifier = Modifier.fillMaxWidth()) { Text("New phase") } }

            item { Text("Base layouts", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp)) }
            item { Text("A whole day, such as Weekday or Weekend.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(presets.filter { !it.isAddon }, key = { "base-" + it.id }) { preset -> PresetCard(preset.name, "Edit") { onOpenPreset(preset.id) } }
            item { OutlinedButton(onClick = { creating = "base" }, modifier = Modifier.fillMaxWidth()) { Text("New base layout") } }

            item { Text("Add-ons", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp)) }
            item {
                Text(
                    "A few extra blocks that join a base layout on chosen weekdays, such as Sport on Monday.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(presets.filter { it.isAddon }, key = { "addon-" + it.id }) { preset -> PresetCard(preset.name, "Edit") { onOpenPreset(preset.id) } }
            item { OutlinedButton(onClick = { creating = "addon" }, modifier = Modifier.fillMaxWidth()) { Text("New add-on") } }
        }
    }

    creating?.let { kind ->
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { creating = null },
            title = { Text(when (kind) { "phase" -> "New phase"; "addon" -> "New add-on"; else -> "New base layout" }) },
            text = { OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true) },
            confirmButton = {
                TextButton(
                    onClick = {
                        creating = null
                        if (kind == "phase") viewModel.createPhase(name, onOpenPhase)
                        else viewModel.createPreset(name, isAddon = kind == "addon", onCreated = onOpenPreset)
                    },
                    enabled = name.isNotBlank(),
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { creating = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun PresetCard(name: String, action: String, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(name, style = MaterialTheme.typography.titleMedium)
            Text(action, color = MaterialTheme.colorScheme.primary)
        }
    }
}

private fun pickDate(context: android.content.Context, start: LocalDate, onPicked: (LocalDate) -> Unit) {
    DatePickerDialog(context, { _, y, m, d -> onPicked(LocalDate.of(y, m + 1, d)) }, start.year, start.monthValue - 1, start.dayOfMonth).show()
}

/** One phase: its name, its dates, and for each weekday the base layout and the add-ons. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DayPhaseEditorScreen(phaseId: Long, viewModel: DayViewModel, onBack: () -> Unit, onOpenPhase: (Long) -> Unit) {
    val phase by remember(phaseId) { viewModel.phase(phaseId) }.collectAsStateWithLifecycle(initialValue = null)
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val plan by viewModel.phasePlan.collectAsStateWithLifecycle()
    val addons by viewModel.phaseAddons.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var duplicating by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Edit phase") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        val current = phase
        if (current == null) {
            Box(Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }
        val bases = presets.filter { !it.isAddon }
        val extras = presets.filter { it.isAddon }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                var name by remember(current.id) { mutableStateOf(current.name) }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; viewModel.updatePhase(current.copy(name = it)) },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Active between", style = MaterialTheme.typography.titleMedium)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("From: " + (current.startDate?.format(phaseDate) ?: "open"))
                            Row {
                                if (current.startDate != null) TextButton(onClick = { viewModel.updatePhase(current.copy(startDate = null)) }) { Text("Clear") }
                                TextButton(onClick = { pickDate(context, current.startDate ?: LocalDate.now()) { viewModel.updatePhase(current.copy(startDate = it)) } }) {
                                    Text(if (current.startDate != null) "Change" else "Set")
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Until: " + (current.endDate?.format(phaseDate) ?: "open"))
                            Row {
                                if (current.endDate != null) TextButton(onClick = { viewModel.updatePhase(current.copy(endDate = null)) }) { Text("Clear") }
                                TextButton(onClick = { pickDate(context, current.endDate ?: (current.startDate ?: LocalDate.now()).plusMonths(2)) { viewModel.updatePhase(current.copy(endDate = it)) } }) {
                                    Text(if (current.endDate != null) "Change" else "Set")
                                }
                            }
                        }
                        Text(
                            "Where phases overlap, the one that started last wins. A phase without dates is the fallback.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            item { Text("Weekly plan", style = MaterialTheme.typography.titleLarge) }
            items((1..7).toList(), key = { "weekday-$it" }) { weekday ->
                val base = plan.firstOrNull { it.phaseId == current.id && it.weekday == weekday }?.presetId
                val chosen = addons.filter { it.phaseId == current.id && it.weekday == weekday }.map { it.presetId }.toSet()
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(DayOfWeek.of(weekday).getDisplayName(TextStyle.FULL, Locale.ENGLISH), style = MaterialTheme.typography.titleMedium)
                            BasePicker(bases.firstOrNull { it.id == base }?.name, bases.map { it.id to it.name }) { viewModel.setPlan(current.id, weekday, it) }
                        }
                        if (extras.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                extras.forEach { addon ->
                                    FilterChip(
                                        selected = addon.id in chosen,
                                        onClick = { viewModel.setPhaseAddon(current.id, weekday, addon.id, addon.id !in chosen) },
                                        label = { Text(addon.name) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item { OutlinedButton(onClick = { duplicating = true }, modifier = Modifier.fillMaxWidth()) { Text("Duplicate this phase") } }
            item {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete this phase") }
            }
        }

        if (duplicating) {
            var copyName by remember { mutableStateOf(current.name + " copy") }
            AlertDialog(
                onDismissRequest = { duplicating = false },
                title = { Text("Duplicate phase") },
                text = { OutlinedTextField(copyName, { copyName = it }, label = { Text("Name of the copy") }, singleLine = true) },
                confirmButton = {
                    TextButton(
                        onClick = { duplicating = false; viewModel.duplicatePhase(current.id, copyName, onOpenPhase) },
                        enabled = copyName.isNotBlank(),
                    ) { Text("Duplicate") }
                },
                dismissButton = { TextButton(onClick = { duplicating = false }) { Text("Cancel") } },
            )
        }
        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Delete this phase?") },
                text = { Text("\"${current.name}\" and its weekly plan are removed. The layouts themselves stay, and so do your habits and answers.") },
                confirmButton = {
                    TextButton(onClick = { confirmDelete = false; viewModel.deletePhase(current.id); onBack() }) { Text("Delete") }
                },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
            )
        }
    }
}

@Composable
private fun BasePicker(chosen: String?, options: List<Pair<Long, String>>, onPick: (Long?) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { menu = true }) { Text((chosen ?: "None") + "  ▾") }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            options.forEach { (id, name) -> DropdownMenuItem(text = { Text(name) }, onClick = { menu = false; onPick(id) }) }
            DropdownMenuItem(text = { Text("None") }, onClick = { menu = false; onPick(null) })
        }
    }
}

/** One layout: its name, whether it is an add-on, and its blocks. Tap a block to change it, Add block for a new one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayPresetEditorScreen(presetId: Long, viewModel: DayViewModel, onBack: () -> Unit, onOpenPreset: (Long) -> Unit) {
    val preset by remember(presetId) { viewModel.preset(presetId) }.collectAsStateWithLifecycle(initialValue = null)
    val blocks by remember(presetId) { viewModel.blocksOf(presetId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val links by remember(presetId) { viewModel.linksOf(presetId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val goalNames by viewModel.goalNames.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<DayBlock?>(null) }
    var adding by remember { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var duplicating by remember { mutableStateOf(false) }

    val habitNames = habits.filter { !it.habit.archived }.map { it.habit.id to it.habit.name }
    val taskNames = tasks.map { it.id to it.name.ifBlank { "Task" } }
    val labelOf = { link: DayBlockLink ->
        when (link.type) {
            DayLinkType.HABIT -> habitNames.firstOrNull { it.first == link.targetId }?.second
            DayLinkType.TASK -> taskNames.firstOrNull { it.first == link.targetId }?.second
            DayLinkType.GOAL -> goalNames.firstOrNull { it.first == link.targetId }?.second
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Edit layout") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        val current = preset
        if (current == null) {
            Box(Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                var name by remember(current.id) { mutableStateOf(current.name) }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; viewModel.renamePreset(current.id, it) },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Add-on")
                        Text(
                            if (current.isAddon) "Extra blocks that join a base layout on the weekdays a phase assigns it to."
                            else "A whole day. Switch on to make it an add-on instead.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = current.isAddon, onCheckedChange = { viewModel.setPresetAddon(current.id, it) })
                }
            }
            if (blocks.isEmpty()) {
                item { Text("No blocks yet.", style = MaterialTheme.typography.bodyMedium) }
            }
            items(blocks, key = { it.id }) { block ->
                Card(onClick = { editing = block }, modifier = Modifier.fillMaxWidth(), colors = tintedCardColors(block.colorIndex)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(DayLogic.timeText(block), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(block.title, style = MaterialTheme.typography.titleMedium)
                        val connected = links.filter { it.blockId == block.id }.mapNotNull(labelOf)
                        if (connected.isNotEmpty()) {
                            Text(connected.joinToString(", "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            item { Button(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) { Text("Add block") } }
            item { OutlinedButton(onClick = { duplicating = true }, modifier = Modifier.fillMaxWidth()) { Text("Duplicate this layout") } }
            item {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete this layout") }
            }
        }

        if (adding || editing != null) {
            val block = editing
            BlockDialog(
                initial = block,
                presetId = current.id,
                initialLinks = block?.let { b -> links.filter { it.blockId == b.id }.map { it.type to it.targetId } }.orEmpty(),
                habits = habitNames, tasks = taskNames, goals = goalNames,
                onSave = { saved, chosen -> viewModel.saveBlock(saved, chosen); adding = false; editing = null },
                onDelete = block?.let { b -> { viewModel.deleteBlock(b.id); editing = null } },
                onDismiss = { adding = false; editing = null },
            )
        }
        if (duplicating) {
            var copyName by remember { mutableStateOf(current.name + " copy") }
            AlertDialog(
                onDismissRequest = { duplicating = false },
                title = { Text("Duplicate layout") },
                text = { OutlinedTextField(copyName, { copyName = it }, label = { Text("Name of the copy") }, singleLine = true) },
                confirmButton = {
                    TextButton(
                        onClick = { duplicating = false; viewModel.duplicatePreset(current.id, copyName, onOpenPreset) },
                        enabled = copyName.isNotBlank(),
                    ) { Text("Duplicate") }
                },
                dismissButton = { TextButton(onClick = { duplicating = false }) { Text("Cancel") } },
            )
        }
        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Delete this layout?") },
                text = { Text("\"${current.name}\" and its blocks are removed, and any weekday of a phase that used it has no layout there. Your habits and answers are not touched.") },
                confirmButton = {
                    TextButton(onClick = { confirmDelete = false; viewModel.deletePreset(current.id); onBack() }) { Text("Delete") }
                },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
            )
        }
    }
}

/** Title, start and optional end time, colour, and what the block is connected to. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BlockDialog(
    initial: DayBlock?,
    presetId: Long,
    initialLinks: List<Pair<DayLinkType, Long>>,
    habits: List<Pair<Long, String>>,
    tasks: List<Pair<Long, String>>,
    goals: List<Pair<Long, String>>,
    onSave: (DayBlock, List<Pair<DayLinkType, Long>>) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var start by remember { mutableStateOf(initial?.startMinutes ?: 7 * 60) }
    var end by remember { mutableStateOf(initial?.endMinutes ?: -1) }
    var color by remember { mutableStateOf(initial?.colorIndex ?: ColorPalette.NONE) }
    var chosen by remember { mutableStateOf(initialLinks.toSet()) }
    var pickingColor by remember { mutableStateOf(false) }

    fun hhmm(m: Int) = "%02d:%02d".format(m / 60, m % 60)
    fun pickTime(current: Int, onPicked: (Int) -> Unit) {
        TimePickerDialog(context, { _, h, m -> onPicked(h * 60 + m) }, current / 60, current % 60, true).show()
    }
    fun toggle(type: DayLinkType, id: Long) {
        val key = type to id
        chosen = if (key in chosen) chosen - key else chosen + key
    }

    if (pickingColor) {
        ColorPickerDialog(title = "Colour", selected = color, onPick = { color = it; pickingColor = false }, onDismiss = { pickingColor = false })
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New block" else "Edit block") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Start: ${hhmm(start)}")
                    TextButton(onClick = { pickTime(start) { start = it } }) { Text("Change") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (end >= 0) "End: ${hhmm(end)}" else "End: none")
                    Row {
                        if (end >= 0) TextButton(onClick = { end = -1 }) { Text("Clear") }
                        TextButton(onClick = { pickTime(if (end >= 0) end else start + 30) { end = it } }) { Text(if (end >= 0) "Change" else "Set") }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().clickable { pickingColor = true }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ColorDot(color)
                    Text(if (color == ColorPalette.NONE) "Colour: none" else "Colour")
                }
                LinkChips("Habits", habits, DayLinkType.HABIT, chosen, ::toggle)
                LinkChips("Tasks", tasks, DayLinkType.TASK, chosen, ::toggle)
                LinkChips("Weekly goals", goals, DayLinkType.GOAL, chosen, ::toggle)
                Text(
                    "Answering the block answers what it is connected to. A block with nothing connected is just a marker.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val block = (initial ?: DayBlock(presetId = presetId, startMinutes = start, title = title.trim()))
                        .copy(title = title.trim(), startMinutes = start, endMinutes = if (end > start) end else -1, colorIndex = color)
                    onSave(block, chosen.toList())
                },
                enabled = title.isNotBlank(),
            ) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Delete") }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LinkChips(
    label: String,
    options: List<Pair<Long, String>>,
    type: DayLinkType,
    chosen: Set<Pair<DayLinkType, Long>>,
    onToggle: (DayLinkType, Long) -> Unit,
) {
    if (options.isEmpty()) return
    Text(label, style = MaterialTheme.typography.labelLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { (id, name) ->
            FilterChip(selected = (type to id) in chosen, onClick = { onToggle(type, id) }, label = { Text(name) })
        }
    }
}
