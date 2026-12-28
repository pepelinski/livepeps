package com.example.epeps_live.settings.ui

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.epeps_live.R
import com.example.epeps_live.backup.BackupCard
import com.example.epeps_live.habits.data.ReviewSettings
import com.example.epeps_live.habits.ui.ReviewSettingsSection
import com.example.epeps_live.ui.MainBottomBar

/** The More tab: the overview of how things are going (Score) and the settings that apply to the whole app. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreScreen(onSelectTab: (String) -> Unit, onOpen: (String) -> Unit) {
    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text("More") }) },
        bottomBar = { MainBottomBar("more", onSelectTab) },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MoreTile("Score", "Habits, goals, tasks and sport at a glance", R.drawable.ic_score) { onOpen("score") }
            MoreTile("Settings", "Messages, review, backup and other app-wide choices", R.drawable.ic_settings) { onOpen("settings") }
        }
    }
}

@Composable
private fun MoreTile(title: String, subtitle: String, icon: Int, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** The app-wide settings, one section after the other. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSettingsScreen(
    pools: com.example.epeps_live.feedback.MessagePools,
    onFrequency: (com.example.epeps_live.feedback.MessageFrequency) -> Unit,
    onOpenMessages: () -> Unit,
    dayPartLimits: com.example.epeps_live.habits.domain.DayPartLimits,
    onMorningEnd: (Int) -> Unit,
    onMiddayEnd: (Int) -> Unit,
    reviewSettings: ReviewSettings,
    onChangeReview: (ReviewSettings) -> Unit,
    onTestReview: () -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Settings") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MessagesSection(pools, onFrequency, onOpenMessages)
            HabitsSettingsSection(dayPartLimits, onMorningEnd, onMiddayEnd)
            ReviewSettingsSection(reviewSettings, onChangeReview, onTestReview)
            BackupCard()
        }
    }
}

/** How the habits are grouped by time of day on the Habits tab: where the morning and the midday end. */
@Composable
private fun HabitsSettingsSection(limits: com.example.epeps_live.habits.domain.DayPartLimits, onMorningEnd: (Int) -> Unit, onMiddayEnd: (Int) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    fun pick(current: Int, onPicked: (Int) -> Unit) {
        android.app.TimePickerDialog(context, { _, h, m -> onPicked(h * 60 + m) }, current / 60, current % 60, true).show()
    }
    fun hhmm(m: Int) = "%02d:%02d".format(m / 60, m % 60)
    Text("Habits", style = MaterialTheme.typography.titleMedium)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("The Habits tab groups habits by the time of their reminder into Morning, Midday and Evening.", style = MaterialTheme.typography.bodyMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Morning ends at ${hhmm(limits.morningEnd)}")
                TextButton(onClick = { pick(limits.morningEnd, onMorningEnd) }) { Text("Change") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Midday ends at ${hhmm(limits.middayEnd)}")
                TextButton(onClick = { pick(limits.middayEnd, onMiddayEnd) }) { Text("Change") }
            }
        }
    }
}
