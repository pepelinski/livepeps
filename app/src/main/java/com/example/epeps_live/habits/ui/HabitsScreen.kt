package com.example.epeps_live.habits.ui

import androidx.compose.foundation.clickable
import androidx.compose.ui.res.painterResource
import com.example.epeps_live.R
import com.example.epeps_live.ui.MainBottomBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.epeps_live.habits.data.HabitMode
import com.example.epeps_live.habits.data.HabitWithStats
import com.example.epeps_live.habits.data.Outcome

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitsScreen(
    viewModel: HabitsViewModel,
    onSelectTab: (String) -> Unit,
    onOpenHabit: (Long) -> Unit,
    onOpenReview: () -> Unit,
    onOpenScore: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    var showAchieved by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Habits") },
                navigationIcon = { TextButton(onClick = onOpenReview) { Text("Review") } },
                actions = {
                    TextButton(onClick = onOpenScore) { Text("Score") }
                    IconButton(onClick = onOpenSettings) {
                        Icon(painterResource(R.drawable.ic_settings), contentDescription = "Settings")
                    }
                },
            )
        },
        bottomBar = { MainBottomBar("habits", onSelectTab) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) { Text("+") }
        },
    ) { padding ->
        val list = habits
        when {
            list == null -> Box(Modifier.fillMaxSize().padding(padding)) {}
            list.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No habits yet. Tap + to add one.", style = MaterialTheme.typography.bodyLarge)
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                for ((mode, title) in listOf(HabitMode.DO to "Do", HabitMode.AVOID to "Avoid")) {
                    val section = list.filter { it.habit.mode == mode && !it.habit.archived }
                    if (section.isEmpty()) continue
                    item(key = "header_$title") { SectionHeader(title) }
                    items(section, key = { it.habit.id }) { item ->
                        HabitCard(
                            item,
                            onOpen = { onOpenHabit(item.habit.id) },
                            onAnswer = { yes -> viewModel.answer(item, yes) },
                        )
                    }
                }

                val achieved = list.filter { it.habit.archived }
                if (achieved.isNotEmpty()) {
                    item(key = "header_achieved") {
                        Row(
                            Modifier.fillMaxWidth().clickable { showAchieved = !showAchieved },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SectionHeader("Achieved (${achieved.size})")
                            Text(
                                if (showAchieved) "Hide" else "Show",
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                    if (showAchieved) {
                        items(achieved, key = { it.habit.id }) { item ->
                            AchievedCard(item, onOpen = { onOpenHabit(item.habit.id) })
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        HabitFormDialog(
            title = "New habit",
            confirmLabel = "Add",
            onDismiss = { showAdd = false },
            onConfirm = { name, question, mode ->
                viewModel.addHabit(name, question, mode)
                showAdd = false
            },
        )
    }
}

@Composable
private fun AchievedCard(item: HabitWithStats, onOpen: () -> Unit) {
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(item.habit.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "Best streak: ${item.stats.bestStreak}  |  ${item.habit.mode.name.lowercase()} habit",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun HabitCard(item: HabitWithStats, onOpen: () -> Unit, onAnswer: (Boolean) -> Unit) {
    val habit = item.habit
    val stats = item.stats
    // Yes is always a successful day.
    val answeredYes: Boolean? = item.todayOutcome?.let { it == Outcome.SUCCESS }

    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(habit.name, style = MaterialTheme.typography.titleMedium)
            Text(habit.question, style = MaterialTheme.typography.bodyMedium)

            val current = when (habit.mode) {
                HabitMode.DO -> "Streak: ${stats.currentStreak}"
                HabitMode.AVOID -> "${stats.currentStreak} days without"
            }
            Text(
                "$current  |  Best: ${stats.bestStreak}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AnswerButton("Yes", selected = answeredYes == true) { onAnswer(true) }
                AnswerButton("No", selected = answeredYes == false) { onAnswer(false) }
            }
        }
    }
}

@Composable
private fun AnswerButton(label: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) Button(onClick = onClick) { Text(label) }
    else OutlinedButton(onClick = onClick) { Text(label) }
}

/** Shared by "new habit" and "edit habit". */
@Composable
fun HabitFormDialog(
    title: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, question: String, mode: HabitMode) -> Unit,
    initialName: String = "",
    initialQuestion: String = "",
    initialMode: HabitMode = HabitMode.DO,
) {
    var name by remember { mutableStateOf(initialName) }
    var question by remember { mutableStateOf(initialQuestion) }
    var mode by remember { mutableStateOf(initialMode) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(
                    question, { question = it },
                    label = { Text("Question (optional)") },
                    placeholder = { Text("e.g. Did you take a cold shower?") },
                )
                ModeOption("Do it (yes = I did it)", mode == HabitMode.DO) { mode = HabitMode.DO }
                ModeOption("Avoid it (yes = I avoided it)", mode == HabitMode.AVOID) { mode = HabitMode.AVOID }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name, question, mode) }, enabled = name.isNotBlank()) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ModeOption(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected = selected, onClick = onSelect, role = Role.RadioButton),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label, Modifier.padding(start = 8.dp))
    }
}
