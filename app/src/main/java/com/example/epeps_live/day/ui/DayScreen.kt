package com.example.epeps_live.day.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.epeps_live.data.Today
import com.example.epeps_live.day.domain.BlockState
import com.example.epeps_live.day.domain.DayLogic
import com.example.epeps_live.habits.ui.noColor
import com.example.epeps_live.habits.ui.yesColor
import com.example.epeps_live.ui.ColorPalette
import com.example.epeps_live.ui.MainBottomBar
import com.example.epeps_live.ui.tintedCardColors
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

private val dateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)
private val shortDateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)

/** How far a finger has to travel sideways to count as a swipe. */
private const val SWIPE_DISTANCE = 140f

/**
 * A day as the layout planned for it: a timeline of blocks. Tap a block once for done, twice for no, a third time to
 * open it again; a block connected to habits, a task or a goal passes the answer on. Swipe sideways (or use the arrows)
 * to go to the day before or after: past days can still be answered, days ahead only show the plan. The block going on
 * now is outlined.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayScreen(viewModel: DayViewModel, onSelectTab: (String) -> Unit, onOpenLayouts: () -> Unit) {
    val day by viewModel.day.collectAsStateWithLifecycle()
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val offset by viewModel.dayOffset.collectAsStateWithLifecycle()
    var nowMinutes by remember { mutableIntStateOf(LocalTime.now().let { it.hour * 60 + it.minute }) }
    val listState = rememberLazyListState()
    var drag by remember { mutableFloatStateOf(0f) }

    // The "now" marker follows the clock.
    LaunchedEffect(Unit) {
        while (true) {
            val t = LocalTime.now()
            nowMinutes = t.hour * 60 + t.minute
            delay(30_000)
        }
    }

    val ui = day
    val blocks = ui?.blocks.orEmpty()
    val isToday = offset == 0
    val currentIndex = if (isToday) DayLogic.currentIndex(blocks.map { it.block }, nowMinutes) else null
    // Open the screen at the block that is going on, and start at the top on any other day.
    var scrolledFor by remember { mutableStateOf<LocalDate?>(null) }
    LaunchedEffect(ui?.date, blocks.size, currentIndex) {
        if (ui != null && scrolledFor != ui.date && blocks.isNotEmpty()) {
            listState.scrollToItem(if (currentIndex != null) (currentIndex + 1).coerceAtMost(blocks.size) else 0)
            scrolledFor = ui.date
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Day") },
                actions = { TextButton(onClick = onOpenLayouts) { Text("Layouts") } },
            )
        },
        bottomBar = { MainBottomBar("day", onSelectTab) },
    ) { padding ->
        if (ui == null) {
            Box(Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }
        val readOnly = ui.date.isAfter(Today.flow.value)
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { drag = 0f },
                        onDragEnd = {
                            if (drag > SWIPE_DISTANCE) viewModel.shiftDay(-1) else if (drag < -SWIPE_DISTANCE) viewModel.shiftDay(1)
                            drag = 0f
                        },
                        onDragCancel = { drag = 0f },
                        onHorizontalDrag = { _, amount -> drag += amount },
                    )
                },
        ) {
            LazyColumn(
                Modifier.fillMaxSize().graphicsLayer { translationX = drag * 0.35f },
                state = listState,
                contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "header") {
                    Header(
                        date = ui.date,
                        offset = offset,
                        title = ui.title,
                        phaseName = ui.phaseName,
                        presets = presets.filter { !it.isAddon }.map { it.id to it.name },
                        activeBaseId = ui.baseId,
                        done = blocks.count { it.state == BlockState.DONE },
                        total = blocks.size,
                        onShift = viewModel::shiftDay,
                        onToday = viewModel::goToToday,
                        onPick = viewModel::useForChosenDay,
                    )
                }
                if (ui.title == null) {
                    item(key = "empty") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 16.dp)) {
                            Text("Nothing planned for this day.", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (ui.phaseName == null) "No phase is in force on this date. Open Layouts to set up a phase and its weekly plan."
                                else "The phase \"${ui.phaseName}\" has no layout for this weekday. Pick one above for this day, or open Layouts.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(onClick = onOpenLayouts) { Text("Open Layouts") }
                        }
                    }
                } else if (blocks.isEmpty()) {
                    item(key = "noblocks") {
                        Text("These layouts have no blocks yet. Add some in Layouts.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 16.dp))
                    }
                }
                items(blocks, key = { it.block.id }) { item ->
                    BlockCard(
                        item,
                        isCurrent = currentIndex != null && blocks.getOrNull(currentIndex) == item,
                        readOnly = readOnly,
                    ) { viewModel.tap(item) }
                }
            }
        }
    }
}

@Composable
private fun Header(
    date: LocalDate,
    offset: Int,
    title: String?,
    phaseName: String?,
    presets: List<Pair<Long, String>>,
    activeBaseId: Long?,
    done: Int,
    total: Int,
    onShift: (Int) -> Unit,
    onToday: () -> Unit,
    onPick: (Long?) -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val relative = DayLogic.relativeName(date, date.minusDays(offset.toLong()))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { onShift(-1) }) { Text("‹", style = MaterialTheme.typography.headlineMedium) }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(relative ?: date.format(dateFormat), style = MaterialTheme.typography.headlineSmall)
                Text(
                    if (relative != null) date.format(dateFormat) else date.format(shortDateFormat),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = { onShift(1) }) { Text("›", style = MaterialTheme.typography.headlineMedium) }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box {
                OutlinedButton(onClick = { menu = true }) { Text((title ?: "No layout") + "  ▾") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    presets.forEach { (id, name) ->
                        DropdownMenuItem(
                            text = { Text(if (id == activeBaseId) "$name (now)" else name) },
                            onClick = { menu = false; onPick(id) },
                        )
                    }
                    DropdownMenuItem(text = { Text("No plan this day") }, onClick = { menu = false; onPick(0L) })
                    DropdownMenuItem(text = { Text("Back to the weekly plan") }, onClick = { menu = false; onPick(null) })
                }
            }
            if (offset != 0) OutlinedButton(onClick = onToday) { Text("Today") }
        }
        if (phaseName != null || total > 0) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(phaseName ?: "", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                if (total > 0) {
                    Text("$done of $total done", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (total > 0) {
            LinearProgressIndicator(progress = { done / total.toFloat() }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)))
        }
    }
}

@Composable
private fun BlockCard(item: DayBlockUi, isCurrent: Boolean, readOnly: Boolean, onTap: () -> Unit) {
    val block = item.block
    val accent = ColorPalette.color(block.colorIndex) ?: MaterialTheme.colorScheme.outlineVariant
    val dim = when {
        readOnly -> 0.6f
        item.state == BlockState.PENDING -> 1f
        else -> 0.72f
    }
    Card(
        onClick = onTap,
        enabled = !readOnly,
        modifier = Modifier.fillMaxWidth().alpha(dim),
        colors = tintedCardColors(block.colorIndex),
        border = if (isCurrent) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.fillMaxHeight().width(6.dp).background(accent, RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp)))
            Column(Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    DayLogic.timeText(block),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                )
                Text(block.title, style = MaterialTheme.typography.titleMedium)
                // What it is connected to, unless that is just the title again.
                val connected = item.links.map { it.label }.filterNot { it.equals(block.title, ignoreCase = true) }
                if (connected.isNotEmpty()) {
                    Text(
                        connected.joinToString(", "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!readOnly) StateMark(item.state, Modifier.padding(end = 16.dp))
        }
    }
}

/** An empty ring while open, a green tick when done, a red cross for no. */
@Composable
private fun StateMark(state: BlockState, modifier: Modifier = Modifier) {
    val fill = when (state) {
        BlockState.DONE -> yesColor
        BlockState.NO -> noColor
        BlockState.PENDING -> Color.Transparent
    }
    Box(
        modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(fill)
            .then(if (state == BlockState.PENDING) Modifier.border(2.dp, MaterialTheme.colorScheme.outline, CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        when (state) {
            BlockState.DONE -> Text("✓", color = Color.White, style = MaterialTheme.typography.titleLarge)
            BlockState.NO -> Text("✕", color = Color.White, style = MaterialTheme.typography.titleMedium)
            BlockState.PENDING -> {}
        }
    }
}
