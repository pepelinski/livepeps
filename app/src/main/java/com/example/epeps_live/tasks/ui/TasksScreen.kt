package com.example.epeps_live.tasks.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.epeps_live.tasks.data.Task
import com.example.epeps_live.tasks.domain.TaskSchedule
import com.example.epeps_live.tasks.domain.TaskText
import com.example.epeps_live.tasks.domain.Urgency
import com.example.epeps_live.ui.MainBottomBar
import java.time.LocalDateTime

/** The Tasks tab: everything that repeats, soonest due first, so overdue tasks are at the top. One tap marks one done. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(viewModel: TasksViewModel, onSelectTab: (String) -> Unit, onOpenTask: (Long) -> Unit) {
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val now by viewModel.now.collectAsStateWithLifecycle()

    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text("Tasks") }) },
        bottomBar = { MainBottomBar("tasks", onSelectTab) },
        floatingActionButton = { FloatingActionButton(onClick = { viewModel.create(onOpenTask) }) { Text("+") } },
    ) { padding ->
        val list = tasks
        when {
            list == null -> Box(Modifier.fillMaxSize().padding(padding))
            list.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No recurring tasks yet. Tap + to add one.", style = MaterialTheme.typography.bodyLarge)
            }
            else -> LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(list, key = { it.id }) { task ->
                    TaskCard(task, now, onOpen = { onOpenTask(task.id) }, onDone = { viewModel.markDone(task.id) })
                }
            }
        }
    }
}

@Composable
private fun TaskCard(task: Task, now: LocalDateTime, onOpen: () -> Unit, onDone: () -> Unit) {
    val dueAt = TaskSchedule.dueAt(task)
    val urgency = TaskText.urgency(dueAt, now)
    val dueColor = when (urgency) {
        Urgency.OVERDUE -> MaterialTheme.colorScheme.error
        Urgency.TODAY -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(task.name.ifBlank { "Task" }, style = MaterialTheme.typography.titleMedium)
                Text(TaskText.schedule(task), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    TaskText.due(dueAt, now),
                    style = MaterialTheme.typography.bodyMedium,
                    color = dueColor,
                    fontWeight = if (urgency == Urgency.LATER || urgency == Urgency.SOON) FontWeight.Normal else FontWeight.Bold,
                )
            }
            // Filled when it needs doing soon, outlined when it is not pressing yet.
            if (urgency == Urgency.LATER) OutlinedButton(onClick = onDone) { Text("Done") }
            else Button(onClick = onDone) { Text("Done") }
        }
    }
}
