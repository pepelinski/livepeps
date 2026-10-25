package com.example.epeps_live.exercises.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.epeps_live.exercises.data.Exercise
import com.example.epeps_live.exercises.data.ExerciseKind

private const val DEFAULT_CATEGORY = "General"
private val repsDefaults = 8 to 15
private val timedDefaults = 30 to 60

/**
 * Add or edit one exercise. Category and equipment are free text with the existing values offered as chips,
 * so a new one can simply be typed. [deleteNote] is shown in the delete confirmation (e.g. which routines use it).
 */
@Composable
fun ExerciseDialog(
    initial: Exercise?,
    categories: List<String>,
    equipment: List<String>,
    deleteNote: String?,
    onSave: (Exercise) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category.orEmpty()) }
    var kind by remember { mutableStateOf(initial?.kind ?: ExerciseKind.REPS) }
    var min by remember { mutableStateOf((initial?.minValue ?: repsDefaults.first).toString()) }
    var max by remember { mutableStateOf((initial?.maxValue ?: repsDefaults.second).toString()) }
    var gear by remember { mutableStateOf(initial?.equipment ?: Exercise.NO_EQUIPMENT) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun chooseKind(new: ExerciseKind) {
        if (new == kind) return
        // Untouched default amounts follow the kind; amounts the user typed stay as they are.
        val old = if (kind == ExerciseKind.REPS) repsDefaults else timedDefaults
        if (min == old.first.toString() && max == old.second.toString()) {
            val fresh = if (new == ExerciseKind.REPS) repsDefaults else timedDefaults
            min = fresh.first.toString()
            max = fresh.second.toString()
        }
        kind = new
    }

    val unit = if (kind == ExerciseKind.REPS) "reps" else "s"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New exercise" else "Edit exercise") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)

                OutlinedTextField(category, { category = it }, label = { Text("Category") }, singleLine = true,
                    placeholder = { Text(DEFAULT_CATEGORY) })
                SuggestionRow(categories, selected = category) { category = it }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(kind == ExerciseKind.REPS, { chooseKind(ExerciseKind.REPS) }, label = { Text("Reps") })
                    FilterChip(kind == ExerciseKind.TIMED, { chooseKind(ExerciseKind.TIMED) }, label = { Text("Timed") })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        min, { min = it.filter(Char::isDigit).take(4) },
                        modifier = Modifier.weight(1f), label = { Text("Min") }, suffix = { Text(unit) },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                    OutlinedTextField(
                        max, { max = it.filter(Char::isDigit).take(4) },
                        modifier = Modifier.weight(1f), label = { Text("Max") }, suffix = { Text(unit) },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    )
                }

                OutlinedTextField(gear, { gear = it }, label = { Text("Equipment") }, singleLine = true)
                SuggestionRow(equipment, selected = gear) { gear = it }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    val low = (min.toIntOrNull() ?: 1).coerceAtLeast(1)
                    val high = (max.toIntOrNull() ?: low).coerceAtLeast(low)
                    onSave(
                        Exercise(
                            id = initial?.id ?: 0,
                            name = name.trim(),
                            category = category.trim().ifBlank { DEFAULT_CATEGORY },
                            kind = kind,
                            minValue = low,
                            maxValue = high,
                            equipment = gear.trim().ifBlank { Exercise.NO_EQUIPMENT },
                        ),
                    )
                },
            ) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(
                        onClick = { confirmDelete = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) { Text("Delete") }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )

    if (confirmDelete && onDelete != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete exercise?") },
            text = { Text("\"${initial?.name.orEmpty()}\" will be removed permanently." + (deleteNote?.let { "\n\n$it" } ?: "")) },
            confirmButton = {
                TextButton(
                    onClick = { confirmDelete = false; onDelete() },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
        )
    }
}

/** Existing values as tappable chips under a text field. */
@Composable
private fun SuggestionRow(values: List<String>, selected: String, onPick: (String) -> Unit) {
    if (values.isEmpty()) return
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        values.forEach { value ->
            FilterChip(
                selected = value.equals(selected.trim(), ignoreCase = true),
                onClick = { onPick(value) },
                label = { Text(value) },
            )
        }
    }
}
