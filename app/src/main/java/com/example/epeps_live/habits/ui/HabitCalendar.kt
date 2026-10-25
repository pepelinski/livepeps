package com.example.epeps_live.habits.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.epeps_live.habits.data.Habit
import com.example.epeps_live.habits.data.HabitType
import com.example.epeps_live.habits.data.Outcome
import com.example.epeps_live.habits.domain.MonthGrid
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

internal val yesColor = Color(0xFF2E7D32)
internal val noColor = Color(0xFFC62828)
private val dayFormat: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)

/** Month view of every answer. Tap a day to set it to yes or no, or clear it back to unanswered. */
@Composable
fun HabitCalendar(
    habit: Habit,
    outcomes: Map<LocalDate, Outcome>,
    onSetOutcome: (LocalDate, Outcome?) -> Unit,
    /** Quantity habits: the amount on each day, and how to change one (null clears the day). */
    values: Map<LocalDate, Int> = emptyMap(),
    onSetAmount: (LocalDate, Int?) -> Unit = { _, _ -> },
) {
    val today = remember { LocalDate.now() }
    // Achieved habits are frozen: nothing after the day they were archived can be edited.
    val lastEditable = habit.archivedAt ?: today
    var monthOffset by rememberSaveable { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<LocalDate?>(null) }
    val month = YearMonth.from(today).plusMonths(monthOffset.toLong())

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { monthOffset-- }, enabled = monthOffset > -MAX_MONTHS_BACK) { Text("<") }
            Text(
                "${month.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${month.year}",
                style = MaterialTheme.typography.titleMedium,
            )
            TextButton(onClick = { monthOffset++ }, enabled = monthOffset < 0) { Text(">") }
        }

        Row(Modifier.fillMaxWidth()) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach {
                Text(
                    it,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }

        MonthGrid.cells(month).chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { date ->
                    if (date == null) {
                        Box(Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        DayCell(
                            date = date,
                            outcome = outcomes[date],
                            isToday = date == today,
                            editable = !date.isAfter(lastEditable),
                            modifier = Modifier.weight(1f),
                            onClick = { selected = date },
                        )
                    }
                }
            }
        }

        Legend()
    }

    selected?.takeIf { habit.type == HabitType.QUANTITY }?.let { date ->
        // A quantity day is changed by typing its amount; Clear takes it back to unanswered.
        var text by remember(date) { mutableStateOf(values[date]?.toString().orEmpty()) }
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(date.format(dayFormat)) },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.filter(Char::isDigit).take(4) },
                    label = { Text(habit.unit.ifBlank { "Amount" }) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = { onSetAmount(date, text.toIntOrNull() ?: 0); selected = null }, enabled = text.isNotEmpty()) { Text("Save") }
            },
            dismissButton = {
                Row {
                    if (values[date] != null || outcomes[date] != null) {
                        TextButton(onClick = { onSetAmount(date, null); selected = null }) { Text("Clear") }
                    }
                    TextButton(onClick = { selected = null }) { Text("Cancel") }
                }
            },
        )
    }

    selected?.takeIf { habit.type != HabitType.QUANTITY }?.let { date ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(date.format(dayFormat)) },
            text = { Text(habit.question) },
            confirmButton = {
                Row {
                    TextButton(onClick = { onSetOutcome(date, Outcome.SUCCESS); selected = null }) { Text("Yes") }
                    TextButton(onClick = { onSetOutcome(date, Outcome.FAILURE); selected = null }) { Text("No") }
                }
            },
            dismissButton = {
                Row {
                    if (outcomes[date] != null) {
                        TextButton(onClick = { onSetOutcome(date, null); selected = null }) { Text("Clear") }
                    }
                    TextButton(onClick = { selected = null }) { Text("Cancel") }
                }
            },
        )
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    outcome: Outcome?,
    isToday: Boolean,
    editable: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val background = when (outcome) {
        Outcome.SUCCESS -> yesColor
        Outcome.FAILURE -> noColor
        null -> MaterialTheme.colorScheme.surfaceVariant
    }
    val textColor = if (outcome == null) MaterialTheme.colorScheme.onSurfaceVariant else Color.White
    Box(modifier.aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .alpha(if (editable) 1f else 0.35f)
                .clip(CircleShape)
                .background(background)
                .then(if (isToday) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier)
                .clickable(enabled = editable, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.bodySmall, color = textColor)
        }
    }
}

@Composable
private fun Legend() {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        LegendItem(yesColor, "Yes")
        LegendItem(noColor, "No")
        LegendItem(MaterialTheme.colorScheme.surfaceVariant, "Unanswered")
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.bodySmall)
    }
}

private const val MAX_MONTHS_BACK = 36

