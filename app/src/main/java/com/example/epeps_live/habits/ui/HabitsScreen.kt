package com.example.epeps_live.habits.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import com.example.epeps_live.R
import com.example.epeps_live.ui.ColorDot
import com.example.epeps_live.ui.ColorPalette
import com.example.epeps_live.ui.ColorPickerDialog
import com.example.epeps_live.ui.MainBottomBar
import com.example.epeps_live.ui.tintedCardColors
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.epeps_live.habits.data.AmountSpec
import android.content.Context
import androidx.compose.material3.FilterChip
import androidx.compose.ui.platform.LocalContext
import com.example.epeps_live.habits.data.HabitMode
import com.example.epeps_live.habits.data.HabitType
import com.example.epeps_live.habits.domain.DayPart
import com.example.epeps_live.habits.domain.QuantityRules
import com.example.epeps_live.ui.NumberDialog
import androidx.compose.material3.LinearProgressIndicator
import com.example.epeps_live.habits.data.HabitWithStats
import com.example.epeps_live.habits.data.Outcome

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitsScreen(
    viewModel: HabitsViewModel,
    onSelectTab: (String) -> Unit,
    onOpenHabit: (Long) -> Unit,
    onOpenReview: () -> Unit,
    onOpenScore: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val habits by viewModel.habits.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }
    var showAchieved by rememberSaveable { mutableStateOf(false) }

    // How the list is grouped is remembered: by time of day (default) or Do / Avoid.
    val prefs = LocalContext.current.getSharedPreferences("habits_ui", Context.MODE_PRIVATE)
    var byTime by remember { mutableStateOf(prefs.getBoolean("by_time", true)) }
    val setByTime: (Boolean) -> Unit = { value ->
        byTime = value
        prefs.edit().putBoolean("by_time", value).apply()
    }
    val card: @Composable (HabitWithStats) -> Unit = { item ->
        HabitCard(
            item,
            onOpen = { onOpenHabit(item.habit.id) },
            onAnswer = { yes -> viewModel.answer(item, yes) },
            onChangeAmount = { delta -> viewModel.changeAmount(item, delta) },
            onSetAmount = { amount -> viewModel.setTodayAmount(item, amount) },
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Habits") },
                navigationIcon = { TextButton(onClick = onOpenReview) { Text("Review") } },
                actions = {
                    TextButton(onClick = onOpenScore) { Text("Score") }
                    IconButton(onClick = onOpenSettings) {
                        Icon(painterResource(R.drawable.ic_settings), contentDescription = "Settings")
                    }
                },
            )
        },
        bottomBar = { MainBottomBar("habits", onSelectTab) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) { Text("+") }
        },
    ) { padding ->
        val list = habits
        when {
            list == null -> Box(Modifier.fillMaxSize().padding(padding)) {}
            list.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No habits yet. Tap + to add one.", style = MaterialTheme.typography.bodyLarge)
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "view_switch") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = byTime, onClick = { setByTime(true) }, label = { Text("By time of day") })
                        FilterChip(selected = !byTime, onClick = { setByTime(false) }, label = { Text("Do and avoid") })
                    }
                }
                val active = list.filter { !it.habit.archived }
                if (byTime) {
                    // Along the day: the morning routine first. Inside a group the reminder time decides, then the shortest streak.
                    for (part in DayPart.entries) {
                        val section = active.filter { DayPart.of(it.habit) == part }
                            .sortedWith(compareBy({ it.habit.reminderMinutes }, { it.stats.currentStreak }, { it.habit.id }))
                        if (section.isEmpty()) continue
                        item(key = "part_${part.name}") {
                            GroupHeader(part.label, part.colorIndex, done = section.count { it.todayOutcome != null }, total = section.size)
                        }
                        items(section, key = { it.habit.id }) { item -> card(item) }
                    }
                } else {
                    for ((mode, title) in listOf(HabitMode.DO to "Do", HabitMode.AVOID to "Avoid")) {
                        // Shortest current streak first: the habits being struggled with are on top (on equal streaks, today's unanswered ones first, then creation order).
                        val section = active.filter { it.habit.mode == mode }.sortedWith(compareBy({ it.stats.currentStreak }, { it.todayOutcome != null }))
                        if (section.isEmpty()) continue
                        item(key = "header_$title") {
                            GroupHeader(title, if (mode == HabitMode.DO) 9 else 0, done = section.count { it.todayOutcome != null }, total = section.size)
                        }
                        items(section, key = { it.habit.id }) { item -> card(item) }
                    }
                }

                val achieved = list.filter { it.habit.archived }
                if (achieved.isNotEmpty()) {
                    item(key = "header_achieved") {
                        Row(
                            Modifier.fillMaxWidth().clickable { showAchieved = !showAchieved },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SectionHeader("Achieved (${achieved.size})")
                            Text(
                                if (showAchieved) "Hide" else "Show",
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                    if (showAchieved) {
                        items(achieved, key = { it.habit.id }) { item ->
                            AchievedCard(item, onOpen = { onOpenHabit(item.habit.id) })
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        HabitFormDialog(
            title = "New habit",
            confirmLabel = "Add",
            onDismiss = { showAdd = false },
            onConfirm = { name, question, mode, color, spec ->
                viewModel.addHabit(name, question, mode, color, spec)
                showAdd = false
            },
        )
    }
}

@Composable
private fun AchievedCard(item: HabitWithStats, onOpen: () -> Unit) {
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(item.habit.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "Best streak: ${item.stats.bestStreak}  |  ${item.habit.mode.name.lowercase()} habit",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/**
 * A coloured band over a group of habits: a thick bar in the group's colour, the title, and how many of the group are
 * answered today. It turns green-ish and says "all done" when every habit in the group has an answer.
 */
@Composable
private fun GroupHeader(title: String, colorIndex: Int, done: Int, total: Int) {
    val color = ColorPalette.color(colorIndex) ?: MaterialTheme.colorScheme.outline
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .background(color.copy(alpha = 0.18f), RoundedCornerShape(12.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(8.dp).height(40.dp).background(color, RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp)))
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).padding(start = 12.dp))
        Text(
            if (done == total) "all done" else "$done / $total",
            style = MaterialTheme.typography.titleSmall,
            color = if (done == total) yesColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 14.dp),
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun HabitCard(
    item: HabitWithStats,
    onOpen: () -> Unit,
    onAnswer: (Boolean) -> Unit,
    onChangeAmount: (Int) -> Unit,
    onSetAmount: (Int) -> Unit,
) {
    val habit = item.habit
    val stats = item.stats
    // Yes is always a successful day.
    val answeredYes: Boolean? = item.todayOutcome?.let { it == Outcome.SUCCESS }

    val accent = ColorPalette.color(habit.colorIndex)

    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth(), colors = tintedCardColors(habit.colorIndex)) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            // The habit's colour as a bar down the left edge, when it has one.
            if (accent != null) {
                Box(Modifier.fillMaxHeight().width(6.dp).background(accent, RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp)))
            }
            Column(Modifier.weight(1f).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(habit.name, style = MaterialTheme.typography.titleMedium)
                Text(habit.question, style = MaterialTheme.typography.bodyMedium)

                val current = when (habit.mode) {
                    HabitMode.DO -> "Streak: ${stats.currentStreak}"
                    HabitMode.AVOID -> "${stats.currentStreak} days without"
                }
                Text(
                    "$current  |  Best: ${stats.bestStreak}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )

                if (habit.type == HabitType.QUANTITY) {
                    AmountControls(item, onChangeAmount, onSetAmount)
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AnswerButton("Yes", selected = answeredYes == true) { onAnswer(true) }
                        AnswerButton("No", selected = answeredYes == false) { onAnswer(false) }
                    }
                }
            }
        }
    }
}

/**
 * A quantity habit's card controls: minus, the day's amount against the target (tap it to type an exact amount) and
 * plus, over a thin progress bar. The amount turns green once an "at least" target is reached and red once an "at most"
 * limit is passed.
 */
@Composable
private fun AmountControls(item: HabitWithStats, onChange: (Int) -> Unit, onSet: (Int) -> Unit) {
    val habit = item.habit
    val amount = item.todayValue
    var typing by remember { mutableStateOf(false) }
    val reached = QuantityRules.decided(habit.mode, habit.target, amount)
    val color = when {
        !reached -> MaterialTheme.colorScheme.onSurface
        habit.mode == HabitMode.DO -> yesColor
        else -> noColor
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { onChange(-1) }, enabled = amount > 0) { Text("-") }
            Text(
                QuantityRules.progressText(habit.mode, habit.target, habit.unit, amount),
                style = MaterialTheme.typography.titleMedium,
                color = color,
                modifier = Modifier.clickable { typing = true }.padding(8.dp),
            )
            Button(onClick = { onChange(1) }) { Text("+") }
        }
        LinearProgressIndicator(
            progress = { (amount / habit.target.toFloat()).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
            color = color,
        )
    }
    if (typing) {
        NumberDialog(
            title = habit.name,
            initial = amount,
            range = 0..9999,
            suffix = habit.unit.ifBlank { "" },
            onDismiss = { typing = false },
            onConfirm = { onSet(it); typing = false },
        )
    }
}

@Composable
private fun AnswerButton(label: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) Button(onClick = onClick) { Text(label) }
    else OutlinedButton(onClick = onClick) { Text(label) }
}

/** Shared by "new habit" and "edit habit". */
@Composable
fun HabitFormDialog(
    title: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (name: String, question: String, mode: HabitMode, colorIndex: Int, spec: AmountSpec) -> Unit,
    initialName: String = "",
    initialQuestion: String = "",
    initialMode: HabitMode = HabitMode.DO,
    initialColor: Int = ColorPalette.NONE,
    initialType: HabitType = HabitType.YES_NO,
    initialTarget: Int = 1,
    initialUnit: String = "",
) {
    var name by remember { mutableStateOf(initialName) }
    var question by remember { mutableStateOf(initialQuestion) }
    var mode by remember { mutableStateOf(initialMode) }
    var color by remember { mutableStateOf(initialColor) }
    var pickingColor by remember { mutableStateOf(false) }
    var type by remember { mutableStateOf(initialType) }
    var targetText by remember { mutableStateOf(initialTarget.toString()) }
    var unit by remember { mutableStateOf(initialUnit) }
    val target = targetText.toIntOrNull() ?: 0
    val amountType = type == HabitType.QUANTITY

    if (pickingColor) {
        ColorPickerDialog(
            title = "Colour",
            selected = color,
            onPick = { color = it; pickingColor = false },
            onDismiss = { pickingColor = false },
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(
                    question, { question = it },
                    label = { Text("Question (optional)") },
                    placeholder = { Text("e.g. Did you take a cold shower?") },
                )
                ModeOption("A yes / no question", !amountType) { type = HabitType.YES_NO }
                ModeOption("An amount per day (e.g. glasses of water)", amountType) { type = HabitType.QUANTITY }
                if (amountType) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            targetText, { targetText = it.filter(Char::isDigit).take(4) },
                            label = { Text("Target") }, singleLine = true, modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            unit, { unit = it },
                            label = { Text("Unit") }, placeholder = { Text("glasses") }, singleLine = true, modifier = Modifier.weight(1f),
                        )
                    }
                }
                ModeOption(if (amountType) "At least the target (do it)" else "Do it (yes = I did it)", mode == HabitMode.DO) { mode = HabitMode.DO }
                ModeOption(if (amountType) "At most the target (avoid it)" else "Avoid it (yes = I avoided it)", mode == HabitMode.AVOID) { mode = HabitMode.AVOID }
                Row(
                    Modifier.fillMaxWidth().clickable { pickingColor = true }.padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ColorDot(color)
                    Text(if (color == ColorPalette.NONE) "Colour: none" else "Colour")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name, question, mode, color, AmountSpec(type, target.coerceAtLeast(1), unit)) },
                enabled = name.isNotBlank() && (!amountType || target >= 1),
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ModeOption(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected = selected, onClick = onSelect, role = Role.RadioButton),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label, Modifier.padding(start = 8.dp))
    }
}



