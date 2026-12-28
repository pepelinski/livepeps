package com.example.epeps_live.settings.ui

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import com.example.epeps_live.feedback.MessageFrequency
import com.example.epeps_live.feedback.MessageKind
import com.example.epeps_live.feedback.MessagePools

/** The Messages block of the Settings screen: how often a message pops up, and the way to the lines themselves. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MessagesSection(pools: MessagePools, onFrequency: (MessageFrequency) -> Unit, onEdit: () -> Unit) {
    Text("Messages", style = MaterialTheme.typography.titleMedium)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("The little line that pops up when you answer a habit or finish a task.", style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MessageFrequency.entries.forEach { option ->
                    FilterChip(selected = pools.frequency == option, onClick = { onFrequency(option) }, label = { Text(option.label) })
                }
            }
            Text(
                when (pools.frequency) {
                    MessageFrequency.OFF -> "No messages at all."
                    MessageFrequency.ALWAYS -> "A message after every answer."
                    else -> "Some answers get a message; streak milestones, long streaks lost and late tasks always do."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onEdit, modifier = Modifier.fillMaxWidth()) { Text("Edit the messages") }
        }
    }
}

/** The kinds of message, each opening its list of lines. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageKindsScreen(pools: MessagePools, onBack: () -> Unit, onOpenKind: (MessageKind) -> Unit) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Messages") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(
                    "Pick a kind to read, change, add or remove its lines. Your own lines replace the built-in ones for that kind.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(MessageKind.entries.toList(), key = { it.name }) { kind ->
                Card(onClick = { onOpenKind(kind) }, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(kind.label, style = MaterialTheme.typography.titleMedium)
                            Text(
                                pools.linesOf(kind).size.toString() + " lines" + if (pools.isCustom(kind)) ", your own" else ", built in",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text("Edit", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

/** The lines of one kind: tap a line to change or delete it, add new ones, try one out, or go back to the built-in lines. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageEditorScreen(
    kind: MessageKind,
    pools: MessagePools,
    onSave: (List<String>) -> Unit,
    onReset: () -> Unit,
    onTryOne: () -> Unit,
    onBack: () -> Unit,
) {
    val lines = pools.linesOf(kind)
    var editing by remember { mutableStateOf<Int?>(null) } // index in lines, or -1 for a new line
    var confirmReset by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(kind.label) },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { Text(kind.hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { editing = -1 }) { Text("Add a line") }
                    OutlinedButton(onClick = onTryOne) { Text("Try one") }
                }
            }
            items(lines.size, key = { "$it-${lines[it]}" }) { index ->
                Card(onClick = { editing = index }, modifier = Modifier.fillMaxWidth()) {
                    Text(lines[index], modifier = Modifier.fillMaxWidth().padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (pools.isCustom(kind)) {
                item {
                    OutlinedButton(
                        onClick = { confirmReset = true },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) { Text("Back to the built-in lines") }
                }
            }
        }
    }

    editing?.let { index ->
        var text by remember(index) { mutableStateOf(lines.getOrNull(index).orEmpty()) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (index < 0) "New line" else "Edit line") },
            text = {
                OutlinedTextField(
                    text, { text = it.replace("\n", " ") },
                    label = { Text("Line") },
                    supportingText = { Text("Keep it short: ${text.length} of 90 characters") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val updated = if (index < 0) lines + text.trim() else lines.toMutableList().also { it[index] = text.trim() }
                        onSave(updated)
                        editing = null
                    },
                    enabled = text.isNotBlank(),
                ) { Text("Save") }
            },
            dismissButton = {
                Row {
                    if (index >= 0 && lines.size > 1) {
                        TextButton(
                            onClick = { onSave(lines.filterIndexed { i, _ -> i != index }); editing = null },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        ) { Text("Delete") }
                    }
                    TextButton(onClick = { editing = null }) { Text("Cancel") }
                }
            },
        )
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Back to the built-in lines?") },
            text = { Text("Your own lines for \"${kind.label}\" are removed and the built-in ones are used again.") },
            confirmButton = { TextButton(onClick = { confirmReset = false; onReset() }) { Text("Reset") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Cancel") } },
        )
    }
}
