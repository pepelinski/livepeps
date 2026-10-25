package com.example.epeps_live.routines.ui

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
import androidx.compose.material3.Button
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
import com.example.epeps_live.exercises.data.CategoryColorRepository
import com.example.epeps_live.routines.data.Routine
import com.example.epeps_live.routines.data.RoutineSummary
import com.example.epeps_live.ui.CategoryCard
import com.example.epeps_live.ui.ColorPickerDialog
import com.example.epeps_live.ui.MainBottomBar

/**
 * The routines, grouped by category into collapsed sections with a count (like the exercise library), so a long
 * list stays calm. Each row has a Start button; tap the row to edit. + creates a routine and opens its editor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutinesScreen(
    viewModel: RoutinesViewModel,
    onSelectTab: (String) -> Unit,
    onBack: () -> Unit,
    onOpenRoutine: (Long) -> Unit,
    onStartRoutine: (Long) -> Unit,
) {
    val summaries by viewModel.summaries.collectAsStateWithLifecycle()
    val colors by viewModel.categoryColors.collectAsStateWithLifecycle()
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    var pickingColorFor by remember { mutableStateOf<String?>(null) }

    pickingColorFor?.let { category ->
        ColorPickerDialog(
            title = "Colour for $category",
            selected = CategoryColorRepository.lookup(colors, category),
            onPick = { viewModel.setCategoryColor(category, it); pickingColorFor = null },
            onDismiss = { pickingColorFor = null },
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Routines") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
        bottomBar = { MainBottomBar("sport", onSelectTab) },
        floatingActionButton = { FloatingActionButton(onClick = { viewModel.create(onOpenRoutine) }) { Text("+") } },
    ) { padding ->
        val list = summaries
        when {
            list == null -> Box(Modifier.fillMaxSize().padding(padding))
            list.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No routines yet. Tap + to create one.", style = MaterialTheme.typography.bodyLarge)
            }
            else -> {
                val byCategory = list
                    .groupBy { it.routine.category.ifBlank { Routine.DEFAULT_CATEGORY } }
                    .toSortedMap(String.CASE_INSENSITIVE_ORDER)
                LazyColumn(
                    Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    byCategory.forEach { (category, items) ->
                        item(key = "category_$category") {
                            val open = expanded[category] == true
                            CategoryCard(
                                title = "$category (${items.size})",
                                colorIndex = CategoryColorRepository.lookup(colors, category),
                                open = open,
                                onToggle = { expanded[category] = !open },
                                onPickColor = { pickingColorFor = category },
                            ) {
                                items.forEachIndexed { index, summary ->
                                    if (index > 0) HorizontalDivider()
                                    RoutineRow(
                                        summary,
                                        onOpen = { onOpenRoutine(summary.routine.id) },
                                        onStart = { onStartRoutine(summary.routine.id) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineRow(summary: RoutineSummary, onOpen: () -> Unit, onStart: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(summary.routine.name.ifBlank { "Routine" }, style = MaterialTheme.typography.bodyLarge)
            Text(
                if (summary.stepCount == 1) "1 exercise" else "${summary.stepCount} exercises",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(onClick = onStart, enabled = summary.stepCount > 0) { Text("Start") }
    }
}
