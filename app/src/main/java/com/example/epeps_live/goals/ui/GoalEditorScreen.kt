package com.example.epeps_live.goals.ui

import android.app.TimePickerDialog
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.epeps_live.goals.data.Goal
import com.example.epeps_live.goals.data.GoalWithProgress
import com.example.epeps_live.habits.ui.SwitchRow
import com.example.epeps_live.ui.ColorDot
import com.example.epeps_live.ui.ColorPickerDialog
import com.example.epeps_live.ui.NumberDialog
import com.example.epeps_live.ui.StepperRow
import com.example.epeps_live.ui.rememberNotificationPermission
import com.example.epeps_live.ui.tintedCardColors
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val dayFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM")

/**
 * Name, colour, how many times per week, the optional nudge, and the last two weeks as chips you can tap to mark a day
 * done (also how a forgotten day is added or a mistaken one removed). Every change is saved at once.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GoalEditorScreen(goalId: Long, viewModel: GoalsViewModel, onBack: () -> Unit) {
    val item by remember(goalId) { viewModel.goal(goalId) }.collectAsStateWithLifecycle(initialValue = null)
    val today by viewModel.todayDate.collectAsStateWithLifecycle()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var pickingColor by remember { mutableStateOf(false) }
    var editingTarget by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Edit weekly goal") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        val current = item
        if (current == null) {
            Box(Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }
        val goal = current.goal

        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            var name by remember(goal.id) { mutableStateOf(goal.name) }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; viewModel.save(goal.copy(name = it)) },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Card(Modifier.fillMaxWidth(), colors = tintedCardColors(goal.colorIndex)) {
                Row(
                    Modifier.fillMaxWidth().clickable { pickingColor = true }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ColorDot(goal.colorIndex)
                    Text("Colour", style = MaterialTheme.typography.titleMedium)
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StepperRow(
                        label = "Times per week",
                        value = goal.targetPerWeek.toString(),
                        onMinus = { viewModel.save(goal.copy(targetPerWeek = (goal.targetPerWeek - 1).coerceAtLeast(1))) },
                        onPlus = { viewModel.save(goal.copy(targetPerWeek = (goal.targetPerWeek + 1).coerceAtMost(7))) },
                        onEdit = { editingTarget = true },
                    )
                    Text(
                        "${current.progress.done} of ${goal.targetPerWeek} this week. Weeks run Monday to Sunday.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            NudgeCard(goal, onChange = viewModel::save, onTest = { viewModel.sendTestNudge(current) })
            HistoryCard(current, today) { date, done -> viewModel.setDone(current, date, done) }

            OutlinedButton(
                onClick = { confirmDelete = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("Delete goal") }
        }

        if (pickingColor) {
            ColorPickerDialog(
                title = "Colour of this goal",
                selected = goal.colorIndex,
                onPick = { viewModel.save(goal.copy(colorIndex = it)); pickingColor = false },
                onDismiss = { pickingColor = false },
            )
        }
        if (editingTarget) {
            NumberDialog(
                title = "Times per week",
                initial = goal.targetPerWeek,
                range = 1..7,
                suffix = "times",
                onDismiss = { editingTarget = false },
                onConfirm = { viewModel.save(goal.copy(targetPerWeek = it)); editingTarget = false },
            )
        }
        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Delete this goal?") },
                text = { Text("The goal and everything you logged for it are removed.") },
                confirmButton = {
                    TextButton(onClick = { confirmDelete = false; viewModel.delete(goal.id); onBack() }) { Text("Delete") }
                },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
            )
        }
    }
}

/** The last 14 days (today first) as chips; a filled chip is a day the goal was done. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryCard(item: GoalWithProgress, today: LocalDate, onSet: (LocalDate, Boolean) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Last two weeks", style = MaterialTheme.typography.titleMedium)
            Text("Tap a day to mark it done or take it back.", style = MaterialTheme.typography.bodySmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (0L until 14L).map { today.minusDays(it) }.forEach { date ->
                    val done = date in item.dates
                    FilterChip(
                        selected = done,
                        onClick = { onSet(date, !done) },
                        label = { Text(if (date == today) "Today" else date.format(dayFormat)) },
                    )
                }
            }
        }
    }
}

/** Collapsed to one summary line; opens to the switch, the weekday and the time of the weekly check. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NudgeCard(goal: Goal, onChange: (Goal) -> Unit, onTest: () -> Unit) {
    val context = LocalContext.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    var blocked by remember { mutableStateOf(false) }
    val askPermission = rememberNotificationPermission { granted ->
        blocked = !granted
        if (granted) onChange(goal.copy(nudgeEnabled = true))
    }
    val dayName = DayOfWeek.of(goal.nudgeWeekday.coerceIn(1, 7)).getDisplayName(TextStyle.FULL, Locale.getDefault())
    val time = "%02d:%02d".format(goal.nudgeMinutes / 60, goal.nudgeMinutes % 60)

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Nudge", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (goal.nudgeEnabled) "$dayName at $time, only if the target is at risk" else "Off",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Text(if (expanded) "Hide" else "Edit", color = MaterialTheme.colorScheme.primary)
            }
            if (expanded) {
                SwitchRow("Nudge me", "One notification, only when the week is slipping away", goal.nudgeEnabled) { on ->
                    if (on) askPermission() else onChange(goal.copy(nudgeEnabled = false))
                }
                if (blocked) {
                    Text(
                        "Notifications are blocked for this app, so the nudge cannot appear.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    TextButton(onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                        )
                    }) { Text("Open notification settings") }
                }
                Text("Check on", style = MaterialTheme.typography.bodyLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..7).forEach { day ->
                        FilterChip(
                            selected = goal.nudgeWeekday == day,
                            onClick = { onChange(goal.copy(nudgeWeekday = day)) },
                            label = { Text(DayOfWeek.of(day).getDisplayName(TextStyle.SHORT, Locale.getDefault())) },
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Time: $time")
                    TextButton(onClick = {
                        TimePickerDialog(
                            context,
                            { _, hour, minute -> onChange(goal.copy(nudgeMinutes = hour * 60 + minute)) },
                            goal.nudgeMinutes / 60, goal.nudgeMinutes % 60, true,
                        ).show()
                    }) { Text("Change") }
                }
                TextButton(onClick = onTest) { Text("Send test notification") }
            }
        }
    }
}
