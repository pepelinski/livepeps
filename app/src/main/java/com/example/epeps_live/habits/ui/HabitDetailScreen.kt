package com.example.epeps_live.habits.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.epeps_live.habits.data.HabitMode
import com.example.epeps_live.habits.data.HabitWithStats
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val dateFormat: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

/** First version: shows what the streak engine already knows. More stats get added here later. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitDetailScreen(item: HabitWithStats?, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(item?.habit?.name ?: "Habit") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        if (item == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Habit not found.")
            }
            return@Scaffold
        }
        val habit = item.habit
        val stats = item.stats

        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(habit.question, style = MaterialTheme.typography.bodyLarge)

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatRow(
                        if (habit.mode == HabitMode.AVOID) "Days without" else "Current streak",
                        stats.currentStreak.toString(),
                    )
                    StatRow("Best streak", stats.bestStreak.toString())
                    StatRow("Days answered yes", stats.totalSuccess.toString())
                    StatRow("Days answered no", stats.totalFailure.toString())
                    StatRow("Unanswered days", stats.unansweredDays.toString())
                    StatRow("Tracking since", habit.createdAt.format(dateFormat))
                }
            }

            val runs = stats.runs.filter { it.length > 0 }.sortedByDescending { it.length }.take(10)
            if (runs.isNotEmpty()) {
                Text("Longest streaks", style = MaterialTheme.typography.titleMedium)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        runs.forEach { run ->
                            val range = "${run.start.format(dateFormat)} - ${run.end.format(dateFormat)}"
                            StatRow(
                                label = if (run.running) "$range (running)" else range,
                                value = "${run.length} days",
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}
