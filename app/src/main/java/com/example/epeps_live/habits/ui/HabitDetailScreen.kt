package com.example.epeps_live.habits.ui

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.epeps_live.habits.data.Habit
import com.example.epeps_live.habits.data.HabitMode
import com.example.epeps_live.habits.data.HabitWithStats
import com.example.epeps_live.habits.data.Outcome
import com.example.epeps_live.habits.data.ReminderSettings
import com.example.epeps_live.habits.data.reminderSettings
import com.example.epeps_live.habits.reminders.ReminderTime
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.roundToInt

private val dateFormat: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

/** Stats on top, settings folded away below, destructive actions last. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitDetailScreen(
    item: HabitWithStats?,
    onBack: () -> Unit,
    onSetReminder: (ReminderSettings) -> Unit,
    onSetOutcome: (LocalDate, Outcome?) -> Unit,
    onEdit: (name: String, question: String, mode: HabitMode) -> Unit,
    onTestNotification: () -> Unit,
    onSetArchived: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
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
        var confirmArchive by rememberSaveable { mutableStateOf(false) }
        var confirmDelete by rememberSaveable { mutableStateOf(false) }
        var showEdit by rememberSaveable { mutableStateOf(false) }

        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(habit.question, style = MaterialTheme.typography.bodyLarge)

            if (habit.archived) {
                Text(
                    "Goal achieved on ${habit.archivedAt?.format(dateFormat) ?: "?"}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            // Compact overview, never more than five rows: current, the three longest, and the total.
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatRow(
                        if (habit.mode == HabitMode.AVOID) "Days without" else "Current streak",
                        stats.currentStreak.toString(),
                    )
                    val longest = stats.runs.filter { it.length > 0 }.sortedByDescending { it.length }.take(3)
                    listOf("Longest streak", "2nd longest", "3rd longest").zip(longest).forEach { (label, run) ->
                        StatRow(label, run.length.toString())
                    }
                    StatRow("Total days success", stats.yesDays.toString())
                }
            }

            Text("History", style = MaterialTheme.typography.titleMedium)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Tap a day to change its answer.", style = MaterialTheme.typography.bodySmall)
                    HabitCalendar(habit, item.outcomes, onSetOutcome)
                }
            }

            if (!habit.archived) {
                ReminderCard(habit, onSetReminder, onTestNotification)
            }

            OutlinedButton(onClick = { showEdit = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Edit habit")
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (habit.archived) {
                    OutlinedButton(
                        onClick = { onSetArchived(false); onBack() },
                        modifier = Modifier.weight(1f),
                    ) { Text("Restore") }
                } else {
                    OutlinedButton(onClick = { confirmArchive = true }, modifier = Modifier.weight(1f)) {
                        Text("Goal achieved")
                    }
                }
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text("Delete") }
            }
        }

        if (showEdit) {
            HabitFormDialog(
                title = "Edit habit",
                confirmLabel = "Save",
                initialName = habit.name,
                initialQuestion = habit.question,
                initialMode = habit.mode,
                onDismiss = { showEdit = false },
                onConfirm = { name, question, mode ->
                    onEdit(name, question, mode)
                    showEdit = false
                },
            )
        }
        if (confirmArchive) {
            AlertDialog(
                onDismissRequest = { confirmArchive = false },
                title = { Text("Goal achieved?") },
                text = {
                    Text("\"${habit.name}\" moves to the Achieved list and its reminder stops. Your history is kept and you can restore it any time.")
                },
                confirmButton = {
                    TextButton(onClick = { confirmArchive = false; onSetArchived(true); onBack() }) { Text("Archive") }
                },
                dismissButton = { TextButton(onClick = { confirmArchive = false }) { Text("Cancel") } },
            )
        }
        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Delete habit?") },
                text = { Text("\"${habit.name}\" and all of its history will be removed permanently.") },
                confirmButton = {
                    TextButton(
                        onClick = { confirmDelete = false; onDelete(); onBack() },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) { Text("Delete") }
                },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
            )
        }
    }
}

/** Collapsed by default so the overview stays calm; the summary line shows the current setting. */
@Composable
private fun ReminderCard(
    habit: Habit,
    onChange: (ReminderSettings) -> Unit,
    onTest: () -> Unit,
) {
    val context = LocalContext.current
    val s = habit.reminderSettings()
    var expanded by rememberSaveable { mutableStateOf(false) }
    var permissionDenied by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            permissionDenied = false
            onChange(s.copy(enabled = true))
        } else {
            permissionDenied = true
        }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Reminder", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (s.enabled) {
                            ReminderTime.describe(s.minutes, s.days, s.intervalDays) + if (s.silent) ", silent" else ""
                        } else {
                            "Off"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Text(if (expanded) "Hide" else "Edit", color = MaterialTheme.colorScheme.primary)
            }

            if (expanded) {
                SwitchRow("Notify me", null, s.enabled) { on ->
                    val granted = ContextCompat.checkSelfPermission(
                        context, Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED
                    when {
                        !on -> onChange(s.copy(enabled = false))
                        granted -> onChange(s.copy(enabled = true))
                        else -> permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                if (permissionDenied) {
                    Text(
                        "Notifications are blocked for this app, so reminders cannot appear.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    TextButton(onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                        )
                    }) { Text("Open notification settings") }
                }

                SwitchRow("Silent", "Pops up, but no sound or vibration", s.silent) { onChange(s.copy(silent = it)) }

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Time: %02d:%02d".format(s.minutes / 60, s.minutes % 60))
                    TextButton(onClick = {
                        TimePickerDialog(
                            context,
                            { _, hour, minute -> onChange(s.copy(minutes = hour * 60 + minute)) },
                            s.minutes / 60,
                            s.minutes % 60,
                            true,
                        ).show()
                    }) { Text("Change") }
                }

                DayPicker(s.days) { onChange(s.copy(days = it)) }

                TaperSlider(s.intervalDays) { onChange(s.copy(intervalDays = it)) }

                TextButton(onClick = onTest) { Text("Send test notification") }
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, hint: String?, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label)
            if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** Left end: a reminder on every selected day. Right end: one reminder every 3 months. */
@Composable
private fun TaperSlider(intervalDays: Int, onChange: (Int) -> Unit) {
    val options = ReminderTime.TAPER_DAYS
    val saved = options.indexOf(intervalDays).takeIf { it >= 0 }
        ?: options.indexOfFirst { it >= intervalDays }.takeIf { it >= 0 }
        ?: options.lastIndex
    var position by remember(saved) { mutableFloatStateOf(saved.toFloat()) }
    val shown = position.roundToInt().coerceIn(0, options.lastIndex)

    Column {
        Text("Frequency: ${ReminderTime.taperLabel(options[shown])}")
        Slider(
            value = position,
            onValueChange = { position = it },
            onValueChangeFinished = { onChange(options[shown]) },
            valueRange = 0f..options.lastIndex.toFloat(),
            steps = options.size - 2,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Every selected day", style = MaterialTheme.typography.bodySmall)
            Text("Every 3 months", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun DayPicker(mask: Int, onChange: (Int) -> Unit) {
    val letters = listOf("M", "T", "W", "T", "F", "S", "S")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        letters.forEachIndexed { index, letter ->
            val selected = (mask shr index) and 1 == 1
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    )
                    .clickable { onChange(mask xor (1 shl index)) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    letter,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
