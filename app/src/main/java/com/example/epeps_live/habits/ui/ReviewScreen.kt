package com.example.epeps_live.habits.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.epeps_live.habits.data.HabitWithStats
import com.example.epeps_live.habits.data.Outcome
import com.example.epeps_live.habits.domain.ReviewDays
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * One row per habit with a circle for each day that was still unanswered when the screen opened.
 * Tap cycles: unanswered, yes (green), no (red), unanswered. The list of days is fixed on entry so a
 * circle does not disappear the moment it is answered.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReviewScreen(
    habits: List<HabitWithStats>?,
    windowDays: Int?,
    onSetOutcome: (habitId: Long, date: LocalDate, outcome: Outcome?) -> Unit,
    onBack: () -> Unit,
) {
    val today = remember { LocalDate.now() }
    var openDays by remember { mutableStateOf<Map<Long, List<LocalDate>>?>(null) }

    LaunchedEffect(habits != null, windowDays) {
        if (openDays == null && habits != null && windowDays != null) {
            openDays = habits
                .filter { !it.habit.archived }
                .associate { it.habit.id to ReviewDays.open(it.habit.createdAt, it.outcomes.keys, today, windowDays) }
                .filterValues { it.isNotEmpty() }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Review") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        val days = openDays
        if (days == null || habits == null) {
            Box(Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }
        if (days.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(16.dp), contentAlignment = Alignment.Center) {
                Text("Nothing to review. Every day in the last $windowDays days is already answered.")
            }
            return@Scaffold
        }

        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Open days of the last $windowDays days. Tap once for yes, twice for no, three times to clear.",
                style = MaterialTheme.typography.bodyMedium,
            )
            for (item in habits) {
                val habitDays = days[item.habit.id] ?: continue
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(item.habit.name, style = MaterialTheme.typography.titleMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            habitDays.forEach { date ->
                                val current = item.outcomes[date]
                                ReviewDay(date, current) { onSetOutcome(item.habit.id, date, nextOutcome(current)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** unanswered -> yes -> no -> unanswered */
private fun nextOutcome(current: Outcome?): Outcome? = when (current) {
    null -> Outcome.SUCCESS
    Outcome.SUCCESS -> Outcome.FAILURE
    Outcome.FAILURE -> null
}

@Composable
private fun ReviewDay(date: LocalDate, outcome: Outcome?, onClick: () -> Unit) {
    val background = when (outcome) {
        Outcome.SUCCESS -> yesColor
        Outcome.FAILURE -> noColor
        null -> MaterialTheme.colorScheme.surfaceVariant
    }
    val textColor = if (outcome == null) MaterialTheme.colorScheme.onSurfaceVariant else Color.White
    Column(
        Modifier.size(40.dp).clip(CircleShape).background(background).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
        )
        Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.bodySmall, color = textColor)
    }
}
