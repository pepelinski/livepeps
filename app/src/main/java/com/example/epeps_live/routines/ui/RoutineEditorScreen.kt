package com.example.epeps_live.routines.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.epeps_live.exercises.data.Exercise
import com.example.epeps_live.exercises.data.ExerciseKind
import com.example.epeps_live.exercises.domain.ExerciseFormat
import com.example.epeps_live.routines.data.StepRow
import com.example.epeps_live.exercises.data.CategoryColorRepository
import com.example.epeps_live.routines.domain.RoutineCategories
import com.example.epeps_live.ui.ColorDot
import com.example.epeps_live.ui.ColorPickerDialog
import com.example.epeps_live.ui.NumberDialog
import com.example.epeps_live.ui.SuggestionRow

/**
 * Name, the ordered steps, and Add / Start / Delete. Tapping a step opens a short list of actions (change
 * amount, move, remove), which keeps the rows themselves quiet. Every change is saved at once.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineEditorScreen(
    routineId: Long,
    viewModel: RoutinesViewModel,
    onBack: () -> Unit,
    onStart: () -> Unit,
) {
    val routine by remember(routineId) { viewModel.routine(routineId) }.collectAsStateWithLifecycle(initialValue = null)
    val steps by remember(routineId) { viewModel.steps(routineId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val library by viewModel.library.collectAsStateWithLifecycle()
    val summaries by viewModel.summaries.collectAsStateWithLifecycle()
    val colors by viewModel.categoryColors.collectAsStateWithLifecycle()
    var pickingColor by remember { mutableStateOf(false) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var acting by remember { mutableStateOf<StepRow?>(null) }
    var editingAmount by remember { mutableStateOf<StepRow?>(null) }
    var editingRest by remember { mutableStateOf<StepRow?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Edit routine") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        val r = routine
        if (r == null) {
            Box(Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }

        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            var name by remember(r.id) { mutableStateOf(r.name) }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; viewModel.rename(r.id, it) },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            var category by remember(r.id) { mutableStateOf(r.category) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it; viewModel.setCategory(r.id, it) },
                    label = { Text("Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                SuggestionRow(RoutineCategories.suggestions(summaries.orEmpty().map { it.routine.category }), category) {
                    category = it
                    viewModel.setCategory(r.id, it)
                }
                // The colour belongs to the category, so it is the same for every routine in it (and the exercises).
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = category.isNotBlank()) { pickingColor = true }.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ColorDot(CategoryColorRepository.lookup(colors, category))
                    Text("Colour of this category", style = MaterialTheme.typography.bodyLarge)
                }
            }
            if (pickingColor) {
                ColorPickerDialog(
                    title = "Colour for ${category.ifBlank { "General" }}",
                    selected = CategoryColorRepository.lookup(colors, category),
                    onPick = { viewModel.setCategoryColor(category.ifBlank { "General" }, it); pickingColor = false },
                    onDismiss = { pickingColor = false },
                )
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Run by itself", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "Timed steps start on their own and the next one follows, with the rest you set per step. Reps steps still wait for Next.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                androidx.compose.material3.Switch(checked = r.autoRun, onCheckedChange = { viewModel.setAutoRun(r.id, it) })
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(vertical = 8.dp)) {
                    if (steps.isEmpty()) {
                        Text("No exercises yet. Add some below.", Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                    steps.forEachIndexed { index, step ->
                        if (index > 0) HorizontalDivider()
                        Row(
                            Modifier.fillMaxWidth().clickable { acting = step }.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${index + 1}", Modifier.width(28.dp), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Text(step.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            Text(ExerciseFormat.amount(step.kind, step.amount), style = MaterialTheme.typography.titleSmall)
                            if (r.autoRun && step.restAfter > 0) {
                                Text("  + ${step.restAfter} s rest", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            OutlinedButton(onClick = { picking = true }, modifier = Modifier.fillMaxWidth()) { Text("Add exercise") }
            Button(onClick = onStart, enabled = steps.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("Start") }
            OutlinedButton(
                onClick = { confirmDelete = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("Delete routine") }
        }

        if (picking) {
            ExercisePickerDialog(
                library = library,
                colors = colors,
                count = steps.size,
                onPick = { viewModel.addStep(r.id, it) },
                onDone = { picking = false },
            )
        }

        acting?.let { step ->
            AlertDialog(
                onDismissRequest = { acting = null },
                title = { Text(step.name) },
                text = {
                    Column {
                        ActionButton("Change amount") { editingAmount = step; acting = null }
                        if (r.autoRun) ActionButton("Rest after this step") { editingRest = step; acting = null }
                        ActionButton("Move up", enabled = step.position > 0) { viewModel.moveStep(r.id, step.position, -1); acting = null }
                        ActionButton("Move down", enabled = step.position < steps.lastIndex) { viewModel.moveStep(r.id, step.position, 1); acting = null }
                        ActionButton("Remove", danger = true) { viewModel.removeStep(r.id, step.position); acting = null }
                    }
                },
                confirmButton = { TextButton(onClick = { acting = null }) { Text("Close") } },
            )
        }

        editingAmount?.let { step ->
            NumberDialog(
                title = if (step.kind == ExerciseKind.REPS) "${step.name}: reps" else "${step.name}: seconds",
                initial = step.amount,
                range = 1..3599,
                suffix = if (step.kind == ExerciseKind.REPS) "reps" else "s",
                onDismiss = { editingAmount = null },
                onConfirm = { viewModel.setAmount(r.id, step.position, it); editingAmount = null },
            )
        }

        editingRest?.let { step ->
            NumberDialog(
                title = "${step.name}: rest after",
                initial = step.restAfter,
                range = 0..600,
                suffix = "s",
                onDismiss = { editingRest = null },
                onConfirm = { viewModel.setRest(r.id, step.position, it); editingRest = null },
            )
        }

        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Delete routine?") },
                text = { Text("\"${r.name}\" will be removed permanently. Your exercises are not affected.") },
                confirmButton = {
                    TextButton(
                        onClick = { confirmDelete = false; viewModel.delete(r.id); onBack() },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) { Text("Delete") }
                },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
            )
        }
    }
}

@Composable
private fun ActionButton(label: String, enabled: Boolean = true, danger: Boolean = false, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        colors = if (danger) ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error) else ButtonDefaults.textButtonColors(),
    ) {
        Text(label, Modifier.fillMaxWidth())
    }
}

/** The library as a list, grouped by category. Stays open so several exercises can be added in a row. */
@Composable
private fun ExercisePickerDialog(
    library: List<Exercise>,
    colors: Map<String, Int>,
    count: Int,
    onPick: (Exercise) -> Unit,
    onDone: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text("Add exercises") },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                Text(
                    if (count == 1) "1 exercise in this routine. Tap to add more." else "$count exercises in this routine. Tap to add more.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                library.groupBy { it.category }.toSortedMap(String.CASE_INSENSITIVE_ORDER).forEach { (category, items) ->
                    Row(Modifier.padding(top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ColorDot(CategoryColorRepository.lookup(colors, category), size = 12.dp)
                        Text(category, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    items.forEach { exercise ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onPick(exercise) }.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(exercise.name, style = MaterialTheme.typography.bodyLarge)
                            Text(ExerciseFormat.range(exercise), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDone) { Text("Done") } },
    )
}
