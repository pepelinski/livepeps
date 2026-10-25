package com.example.epeps_live.tasks.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.epeps_live.tasks.data.IntervalUnit
import com.example.epeps_live.tasks.data.Task
import com.example.epeps_live.tasks.data.TaskKind
import com.example.epeps_live.habits.ui.SwitchRow
import com.example.epeps_live.tasks.domain.TaskReminders
import com.example.epeps_live.tasks.domain.TaskText
import com.example.epeps_live.ui.ColorDot
import com.example.epeps_live.ui.ColorPickerDialog
import com.example.epeps_live.ui.tintedCardColors
import com.example.epeps_live.ui.DayCircles
import com.example.epeps_live.ui.NumberDialog
import com.example.epeps_live.ui.StepperRow
import com.example.epeps_live.ui.rememberNotificationPermission
import com.example.epeps_live.tasks.domain.TaskSchedule
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val dateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM yyyy")
private val dueFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE d MMM yyyy, HH:mm")

private enum class EditField { INTERVAL, DAY_OF_MONTH }

/**
 * Name, how it repeats, and the next due date. Changing how it repeats starts the schedule again from today;
 * the next due date can also be set by hand. Every change is saved at once.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorScreen(taskId: Long, viewModel: TasksViewModel, onBack: () -> Unit) {
    val task by remember(taskId) { viewModel.task(taskId) }.collectAsStateWithLifecycle(initialValue = null)
    val now by viewModel.now.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<EditField?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Edit task") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        val t = task
        if (t == null) {
            Box(Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }

        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            var name by remember(t.id) { mutableStateOf(t.name) }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; viewModel.save(t.copy(name = it)) },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            var pickingColor by remember { mutableStateOf(false) }
            Card(Modifier.fillMaxWidth(), colors = tintedCardColors(t.colorIndex)) {
                Row(
                    Modifier.fillMaxWidth().clickable { pickingColor = true }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ColorDot(t.colorIndex)
                    Text("Colour", style = MaterialTheme.typography.titleMedium)
                }
            }
            if (pickingColor) {
                ColorPickerDialog(
                    title = "Colour of this task",
                    selected = t.colorIndex,
                    onPick = { viewModel.save(t.copy(colorIndex = it)); pickingColor = false },
                    onDismiss = { pickingColor = false },
                )
            }

            ScheduleCard(t, onChange = viewModel::saveSchedule, onEdit = { editing = it })
            DueCard(t, now, viewModel)
            ReminderCard(t, onChange = viewModel::save, onTest = { viewModel.sendTestNotification(t) })
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    SwitchRow(
                        "Show on the widget",
                        "Lists this task on the home-screen widget",
                        t.showInWidget,
                    ) { viewModel.save(t.copy(showInWidget = it)) }
                }
            }

            Button(onClick = { viewModel.markDone(t.id) }, modifier = Modifier.fillMaxWidth()) { Text("Mark done today") }
            DateButton("Done on another date", maxToday = true, today = now.toLocalDate()) { viewModel.markDone(t.id, it) }

            OutlinedButton(
                onClick = { confirmDelete = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text("Delete task") }
        }

        editing?.let { field ->
            val (title, initial, apply) = when (field) {
                EditField.INTERVAL -> Triple("Every", t.interval) { v: Int -> viewModel.saveSchedule(t.copy(interval = v)) }
                EditField.DAY_OF_MONTH -> Triple("Day of the month", t.dayOfMonth) { v: Int -> viewModel.saveSchedule(t.copy(dayOfMonth = v.coerceIn(1, 31))) }
            }
            NumberDialog(
                title = title,
                initial = initial,
                range = if (field == EditField.DAY_OF_MONTH) 1..31 else 1..999,
                suffix = "",
                onDismiss = { editing = null },
                onConfirm = { apply(it); editing = null },
            )
        }

        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Delete task?") },
                text = { Text("\"${t.name}\" will be removed permanently.") },
                confirmButton = {
                    TextButton(
                        onClick = { confirmDelete = false; viewModel.delete(t.id); onBack() },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) { Text("Delete") }
                },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } },
            )
        }
    }
}

/** Weekly / monthly / after last done, with only the controls that kind needs. */
@Composable
private fun ScheduleCard(task: Task, onChange: (Task) -> Unit, onEdit: (EditField) -> Unit) {
    val context = LocalContext.current
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Repeats", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                KindChip("Weekly", task.kind == TaskKind.WEEKLY) { onChange(task.copy(kind = TaskKind.WEEKLY, interval = 1)) }
                KindChip("Monthly", task.kind == TaskKind.MONTHLY) { onChange(task.copy(kind = TaskKind.MONTHLY, interval = 1)) }
                KindChip("After last done", task.kind == TaskKind.AFTER_LAST) {
                    onChange(task.copy(kind = TaskKind.AFTER_LAST, interval = 30, unit = IntervalUnit.DAYS))
                }
            }

            when (task.kind) {
                TaskKind.WEEKLY -> {
                    StepperRow(
                        "Every", if (task.interval == 1) "week" else "${task.interval} weeks",
                        onMinus = { onChange(task.copy(interval = (task.interval - 1).coerceAtLeast(1))) },
                        onPlus = { onChange(task.copy(interval = task.interval + 1)) },
                        onEdit = { onEdit(EditField.INTERVAL) },
                    )
                    Text("On", style = MaterialTheme.typography.bodyLarge)
                    DayCircles(isSelected = { it + 1 == task.weekday }, onClick = { onChange(task.copy(weekday = it + 1)) })
                }
                TaskKind.MONTHLY -> {
                    StepperRow(
                        "Every", if (task.interval == 1) "month" else "${task.interval} months",
                        onMinus = { onChange(task.copy(interval = (task.interval - 1).coerceAtLeast(1))) },
                        onPlus = { onChange(task.copy(interval = task.interval + 1)) },
                        onEdit = { onEdit(EditField.INTERVAL) },
                    )
                    StepperRow(
                        "On day", TaskText.ordinal(task.dayOfMonth),
                        onMinus = { onChange(task.copy(dayOfMonth = (task.dayOfMonth - 1).coerceAtLeast(1))) },
                        onPlus = { onChange(task.copy(dayOfMonth = (task.dayOfMonth + 1).coerceAtMost(31))) },
                        onEdit = { onEdit(EditField.DAY_OF_MONTH) },
                    )
                    if (task.dayOfMonth > 28) {
                        Text(
                            "In shorter months it falls on the last day.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                TaskKind.AFTER_LAST -> {
                    StepperRow(
                        "After last done", task.interval.toString(),
                        onMinus = { onChange(task.copy(interval = (task.interval - 1).coerceAtLeast(1))) },
                        onPlus = { onChange(task.copy(interval = task.interval + 1)) },
                        onEdit = { onEdit(EditField.INTERVAL) },
                    )
                    // A number that was meant as hours (72) makes no sense as days, so the amount restarts at 1.
                    val fromHours = task.unit == IntervalUnit.HOURS
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KindChip("Hours", task.unit == IntervalUnit.HOURS) {
                            onChange(task.copy(unit = IntervalUnit.HOURS, interval = if (fromHours) task.interval else 72))
                        }
                        KindChip("Days", task.unit == IntervalUnit.DAYS) {
                            onChange(task.copy(unit = IntervalUnit.DAYS, interval = if (fromHours) 1 else task.interval))
                        }
                        KindChip("Weeks", task.unit == IntervalUnit.WEEKS) {
                            onChange(task.copy(unit = IntervalUnit.WEEKS, interval = if (fromHours) 1 else task.interval))
                        }
                        KindChip("Months", task.unit == IntervalUnit.MONTHS) {
                            onChange(task.copy(unit = IntervalUnit.MONTHS, interval = if (fromHours) 1 else task.interval))
                        }
                    }
                    if (fromHours) {
                        Text(
                            "Counted to the minute from the moment you mark it done.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Last done: " + (task.lastDone?.format(dateFormat) ?: "not yet"))
                            TextButton(onClick = { pickDate(context, task.lastDone ?: LocalDate.now(), maxToday = true) { onChange(task.copy(lastDone = it)) } }) {
                                Text("Change")
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The next due moment, and the time of day tasks are due at. Under 72 hours the distance is counted in hours.
 * Changing the date moves only this occurrence; changing the time sets the time of day for this and later ones.
 */
@Composable
private fun DueCard(task: Task, now: LocalDateTime, viewModel: TasksViewModel) {
    val context = LocalContext.current
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Next due", style = MaterialTheme.typography.titleMedium)
            Text(
                TaskSchedule.dueAt(task).format(dueFormat),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                TaskText.due(TaskSchedule.dueAt(task), now),
                style = MaterialTheme.typography.bodyMedium,
                color = urgencyColor(TaskText.urgency(TaskSchedule.dueAt(task), now)),
                fontWeight = FontWeight.Bold,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { pickDate(context, task.dueDate, maxToday = false) { viewModel.save(task.copy(dueDate = it)) } }) {
                    Text("Change date")
                }
                TextButton(onClick = {
                    TimePickerDialog(
                        context,
                        { _, hour, minute -> viewModel.save(task.copy(dueMinutes = hour * 60 + minute)) },
                        task.dueMinutes / 60, task.dueMinutes % 60, true,
                    ).show()
                }) { Text("Change time") }
            }
        }
    }
}

/** Collapsed to one summary line; opens to the switch, the time and the steps before the due date. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderCard(task: Task, onChange: (Task) -> Unit, onTest: () -> Unit) {
    val context = LocalContext.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    var blocked by remember { mutableStateOf(false) }
    val askPermission = rememberNotificationPermission { granted ->
        blocked = !granted
        if (granted) onChange(task.copy(reminderEnabled = true))
    }
    val steps = TaskReminders.parse(task.reminderOffsets)

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.fillMaxWidth().clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Reminders", style = MaterialTheme.typography.titleMedium)
                    Text(TaskReminders.summary(task), style = MaterialTheme.typography.bodyMedium)
                }
                Text(if (expanded) "Hide" else "Edit", color = MaterialTheme.colorScheme.primary)
            }

            if (expanded) {
                SwitchRow("Notify me", null, task.reminderEnabled) { on ->
                    if (on) askPermission() else onChange(task.copy(reminderEnabled = false))
                }
                if (blocked) {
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

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Time: %02d:%02d".format(task.reminderMinutes / 60, task.reminderMinutes % 60))
                    TextButton(onClick = {
                        TimePickerDialog(
                            context,
                            { _, hour, minute -> onChange(task.copy(reminderMinutes = hour * 60 + minute)) },
                            task.reminderMinutes / 60, task.reminderMinutes % 60, true,
                        ).show()
                    }) { Text("Change") }
                }

                Text("Remind me", style = MaterialTheme.typography.bodyLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskReminders.CHOICES.forEach { days ->
                        val selected = days in steps
                        FilterChip(
                            selected = selected,
                            onClick = {
                                val next = if (selected) steps - days else steps + days
                                onChange(task.copy(reminderOffsets = TaskReminders.format(next)))
                            },
                            label = { Text(TaskReminders.label(days)) },
                        )
                    }
                }
                Text("And counting in hours", style = MaterialTheme.typography.bodyLarge)
                val hourSteps = TaskReminders.parse(task.reminderHours)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskReminders.HOUR_CHOICES.forEach { hours ->
                        val selected = hours in hourSteps
                        FilterChip(
                            selected = selected,
                            onClick = {
                                val next = if (selected) hourSteps - hours else hourSteps + hours
                                onChange(task.copy(reminderHours = TaskReminders.format(next)))
                            },
                            label = { Text(TaskReminders.hourLabel(hours)) },
                        )
                    }
                }
                Text(
                    "Hour steps arrive at the exact moment, not at the time above.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onTest) { Text("Send test notification") }
            }
        }
    }
}

@Composable
private fun KindChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

/** A button that opens the date picker; used for "done on another date". */
@Composable
private fun DateButton(label: String, maxToday: Boolean, today: LocalDate, onPicked: (LocalDate) -> Unit) {
    val context = LocalContext.current
    OutlinedButton(onClick = { pickDate(context, today, maxToday, onPicked) }, modifier = Modifier.fillMaxWidth()) { Text(label) }
}

private fun pickDate(context: android.content.Context, start: LocalDate, maxToday: Boolean, onPicked: (LocalDate) -> Unit) {
    val dialog = DatePickerDialog(
        context,
        { _, year, month, day -> onPicked(LocalDate.of(year, month + 1, day)) },
        start.year, start.monthValue - 1, start.dayOfMonth,
    )
    if (maxToday) dialog.datePicker.maxDate = System.currentTimeMillis()
    dialog.show()
}
