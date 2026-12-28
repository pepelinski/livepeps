package com.example.epeps_live.day.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.epeps_live.day.domain.BlockState
import com.example.epeps_live.day.domain.DayLogic
import com.example.epeps_live.habits.ui.noColor
import com.example.epeps_live.habits.ui.yesColor
import com.example.epeps_live.ui.ColorPalette
import com.example.epeps_live.ui.MainBottomBar
import com.example.epeps_live.ui.tintedCardColors
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.ENGLISH)

/**
 * Today as the layout planned for it: a timeline of blocks. Tap a block once for done, twice for no, a third time to
 * open it again. A block connected to habits, a task or a goal passes the answer on. The block going on now is outlined.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayScreen(viewModel: DayViewModel, onSelectTab: (String) -> Unit, onOpenLayouts: () -> Unit) {
    val day by viewModel.day.collectAsStateWithLifecycle()
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    var nowMinutes by remember { mutableIntStateOf(LocalTime.now().let { it.hour * 60 + it.minute }) }
    val listState = rememberLazyListState()

    // The "now" marker follows the clock.
    LaunchedEffect(Unit) {
        while (true) {
            val t = LocalTime.now()
            nowMinutes = t.hour * 60 + t.minute
            delay(30_000)
        }
    }

    val blocks = day?.blocks.orEmpty()
    val currentIndex = DayLogic.currentIndex(blocks.map { it.block }, nowMinutes)
    // Open the screen at the block that is going on.
    var scrolled by remember { mutableStateOf(false) }
    LaunchedEffect(blocks.size, currentIndex) {
        if (!scrolled && blocks.isNotEmpty()) {
            currentIndex?.let { listState.scrollToItem((it + 1).coerceAtMost(blocks.size)) }
            scrolled = true
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Today") },
                actions = { TextButton(onClick = onOpenLayouts) { Text("Layouts") } },
            )
        },
        bottomBar = { MainBottomBar("day", onSelectTab) },
    ) { padding ->
        val ui = day
        if (ui == null) {
            Box(Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "header") {
                Header(
                    dateText = ui.date.format(dateFormat),
                    presetName = ui.presetName,
                    presets = presets.map { it.id to it.name },
                    activeId = ui.presetId,
                    done = blocks.count { it.state == BlockState.DONE },
                    total = blocks.size,
                    onPick = viewModel::useForToday,
                )
            }
            if (ui.presetId == null) {
                item(key = "empty") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 16.dp)) {
                        Text("No layout for today.", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Pick one above for today only, or open Layouts to plan your weekdays.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(onClick = onOpenLayouts) { Text("Open Layouts") }
                    }
                }
            } else if (blocks.isEmpty()) {
                item(key = "noblocks") {
                    Text(
                        "This layout has no blocks yet. Add some in Layouts.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }
            }
            items(blocks, key = { it.block.id }) { item ->
                BlockCard(item, isCurrent = currentIndex != null && blocks.getOrNull(currentIndex) == item) { viewModel.tap(item) }
            }
        }
    }
}

@Composable
private fun Header(
    dateText: String,
    presetName: String?,
    presets: List<Pair<Long, String>>,
    activeId: Long?,
    done: Int,
    total: Int,
    onPick: (Long?) -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(dateText, style = MaterialTheme.typography.headlineSmall)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box {
                OutlinedButton(onClick = { menu = true }) { Text((presetName ?: "No layout") + "  ▾") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    presets.forEach { (id, name) ->
                        DropdownMenuItem(
                            text = { Text(if (id == activeId) "$name (today)" else name) },
                            onClick = { menu = false; onPick(id) },
                        )
                    }
                    DropdownMenuItem(text = { Text("No plan today") }, onClick = { menu = false; onPick(0L) })
                    DropdownMenuItem(text = { Text("Back to the weekday's layout") }, onClick = { menu = false; onPick(null) })
                }
            }
            if (total > 0) {
                Text("$done of $total done", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (total > 0) {
            LinearProgressIndicator(progress = { done / total.toFloat() }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)))
        }
    }
}

@Composable
private fun BlockCard(item: DayBlockUi, isCurrent: Boolean, onTap: () -> Unit) {
    val block = item.block
    val accent = ColorPalette.color(block.colorIndex) ?: MaterialTheme.colorScheme.outlineVariant
    val dim = if (item.state == BlockState.PENDING) 1f else 0.72f
    Card(
        onClick = onTap,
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
            StateMark(item.state, Modifier.padding(end = 16.dp))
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
