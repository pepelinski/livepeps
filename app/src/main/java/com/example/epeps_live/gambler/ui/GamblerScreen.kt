package com.example.epeps_live.gambler.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.epeps_live.exercises.data.CategoryColorRepository
import com.example.epeps_live.exercises.data.ExerciseKind
import com.example.epeps_live.ui.ColorDot
import com.example.epeps_live.exercises.domain.ExerciseFormat
import com.example.epeps_live.gambler.domain.Gambler
import com.example.epeps_live.gambler.domain.GamblerFilters
import com.example.epeps_live.ui.ExerciseCountdown
import com.example.epeps_live.ui.MainBottomBar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * One tap spins: an exercise and an amount from its range. Timed results come with a countdown. The filters
 * (category, equipment) are folded away until opened. Nothing is stored; it is just for the next set.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GamblerScreen(viewModel: GamblerViewModel, onSelectTab: (String) -> Unit, onBack: () -> Unit) {
    val library by viewModel.library.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val pick by viewModel.pick.collectAsStateWithLifecycle()
    val spins by viewModel.spins.collectAsStateWithLifecycle()
    val loggedSpin by viewModel.loggedSpin.collectAsStateWithLifecycle()
    val alerts by viewModel.alerts.collectAsStateWithLifecycle()
    val colors by viewModel.categoryColors.collectAsStateWithLifecycle()
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var rolling by remember { mutableStateOf(false) }
    var rollName by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    val pool = Gambler.pool(library, filters)
    val timedResult = pick?.exercise?.kind == ExerciseKind.TIMED

    // A countdown only works with the screen on, so keep it on while one is showing.
    val view = LocalView.current
    DisposableEffect(timedResult) {
        view.keepScreenOn = timedResult
        onDispose { view.keepScreenOn = false }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Gambler") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
        bottomBar = { MainBottomBar("sport", onSelectTab) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().heightIn(min = 300.dp).padding(24.dp), contentAlignment = Alignment.Center) {
                    val result = pick
                    when {
                        rolling -> Text(rollName, fontSize = 36.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        result == null -> Text(
                            if (pool.isEmpty()) "Nothing to draw from." else "Tap Spin to get an exercise.",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                        )
                        else -> Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ColorDot(CategoryColorRepository.lookup(colors, result.exercise.category), size = 14.dp)
                                Text(
                                    result.exercise.category + if (result.exercise.equipment != "None") " | ${result.exercise.equipment}" else "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(result.exercise.name, fontSize = 36.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            if (result.exercise.description.isNotBlank()) {
                                Text(
                                    result.exercise.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            if (result.exercise.kind == ExerciseKind.TIMED) {
                                ExerciseCountdown(
                                    seconds = result.amount,
                                    resetKey = spins,
                                    sound = alerts?.sound ?: false,
                                    vibration = alerts?.vibration ?: false,
                                )
                            } else {
                                Text(ExerciseFormat.amount(result.exercise.kind, result.amount), fontSize = 56.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    scope.launch {
                        rolling = true
                        // A short roll through names before it lands, just for the feel of it.
                        repeat(8) {
                            rollName = pool.random().name
                            delay(70)
                        }
                        viewModel.spin()
                        rolling = false
                    }
                },
                enabled = pool.isNotEmpty() && !rolling,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) { Text("Spin", fontSize = 20.sp) }

            if (pick != null && !rolling) {
                OutlinedButton(
                    onClick = viewModel::logDone,
                    enabled = loggedSpin != spins,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (loggedSpin == spins) "Done, counted" else "Did it") }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        Modifier.fillMaxWidth().clickable { showFilters = !showFilters },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Filters", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (filters.isEmpty) "All exercises" else "${pool.size} of ${library.size} exercises",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        Text(if (showFilters) "Hide" else "Edit", color = MaterialTheme.colorScheme.primary)
                    }

                    if (showFilters) {
                        val categories = library.map { it.category }.distinctBy { it.lowercase() }.sortedBy { it.lowercase() }
                        val equipment = library.map { it.equipment }.distinctBy { it.lowercase() }.sortedBy { it.lowercase() }

                        Text("Category", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            categories.forEach { category ->
                                val selected = filters.categories.any { it.equals(category, ignoreCase = true) }
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val next = if (selected) filters.categories.filterNot { it.equals(category, true) }.toSet() else filters.categories + category
                                        viewModel.setFilters(filters.copy(categories = next))
                                    },
                                    label = { Text(category) },
                                )
                            }
                        }

                        Text("Equipment", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            equipment.forEach { gear ->
                                val selected = filters.equipment.any { it.equals(gear, ignoreCase = true) }
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val next = if (selected) filters.equipment.filterNot { it.equals(gear, true) }.toSet() else filters.equipment + gear
                                        viewModel.setFilters(filters.copy(equipment = next))
                                    },
                                    label = { Text(gear) },
                                )
                            }
                        }

                        if (pool.isEmpty()) {
                            Text("No exercise matches these filters.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = { viewModel.setFilters(GamblerFilters()) }, enabled = !filters.isEmpty) { Text("Clear filters") }
                    }
                }
            }
        }
    }
}

