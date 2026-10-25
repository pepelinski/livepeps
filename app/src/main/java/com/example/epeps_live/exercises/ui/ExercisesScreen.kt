package com.example.epeps_live.exercises.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.epeps_live.exercises.data.Exercise
import com.example.epeps_live.exercises.domain.ExerciseFormat
import com.example.epeps_live.ui.MainBottomBar

/** The library: categories as collapsed sections, tap an exercise to edit it, + to add one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisesScreen(viewModel: ExercisesViewModel, onSelectTab: (String) -> Unit, onBack: () -> Unit) {
    val exercises by viewModel.exercises.collectAsStateWithLifecycle()
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    var editing by remember { mutableStateOf<Exercise?>(null) }
    var adding by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Exercises") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
        bottomBar = { MainBottomBar("sport", onSelectTab) },
        floatingActionButton = { FloatingActionButton(onClick = { adding = true }) { Text("+") } },
    ) { padding ->
        val list = exercises
        if (list == null) {
            Box(Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }
        if (list.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No exercises yet. Tap + to add one.", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            val byCategory = list.groupBy { it.category }.toSortedMap(String.CASE_INSENSITIVE_ORDER)
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                byCategory.forEach { (category, items) ->
                    item(key = "category_$category") {
                        val open = expanded[category] == true
                        Card(Modifier.fillMaxWidth()) {
                            Column {
                                Row(
                                    Modifier.fillMaxWidth().clickable { expanded[category] = !open }.padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("$category (${items.size})", style = MaterialTheme.typography.titleMedium)
                                    Text(if (open) "Hide" else "Show", color = MaterialTheme.colorScheme.primary)
                                }
                                if (open) {
                                    items.forEach { exercise ->
                                        HorizontalDivider()
                                        ExerciseRow(exercise) { editing = exercise }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val categories = list.map { it.category }.distinctBy { it.lowercase() }.sortedBy { it.lowercase() }
        val equipment = list.map { it.equipment }.distinctBy { it.lowercase() }.sortedBy { it.lowercase() }

        if (adding) {
            ExerciseDialog(
                initial = null, categories = categories, equipment = equipment, deleteNote = null,
                onSave = { viewModel.save(it); adding = false },
                onDelete = null,
                onDismiss = { adding = false },
            )
        }
        editing?.let { exercise ->
            ExerciseDialog(
                initial = exercise, categories = categories, equipment = equipment,
                deleteNote = "It is also removed from any routine that uses it.",
                onSave = { viewModel.save(it); editing = null },
                onDelete = { viewModel.delete(exercise.id); editing = null },
                onDismiss = { editing = null },
            )
        }
    }
}

@Composable
private fun ExerciseRow(exercise: Exercise, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(exercise.name, style = MaterialTheme.typography.bodyLarge)
            if (exercise.equipment != Exercise.NO_EQUIPMENT) {
                Text(exercise.equipment, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(ExerciseFormat.range(exercise), style = MaterialTheme.typography.titleSmall)
    }
}
