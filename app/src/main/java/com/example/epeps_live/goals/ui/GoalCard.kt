package com.example.epeps_live.goals.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.epeps_live.goals.data.GoalWithProgress
import com.example.epeps_live.tasks.domain.Urgency
import com.example.epeps_live.tasks.ui.urgencyColor
import com.example.epeps_live.ui.ColorPalette
import com.example.epeps_live.ui.tintedCardColors
import java.time.LocalDate

/**
 * A weekly goal on the Tasks tab: its name, "2 of 3 this week", how many weeks in a row the target was met, and a Done
 * today button. The bar at the left is green once the week's target is met and otherwise the goal's own colour.
 */
@Composable
fun GoalCard(item: GoalWithProgress, today: LocalDate, onOpen: () -> Unit, onDoneToday: () -> Unit) {
    val goal = item.goal
    val progress = item.progress
    val green = urgencyColor(Urgency.LATER)
    val bar = if (progress.met) green else ColorPalette.color(goal.colorIndex) ?: MaterialTheme.colorScheme.outlineVariant

    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth(), colors = tintedCardColors(goal.colorIndex)) {
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.fillMaxHeight().width(6.dp).background(bar, RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp)))
            Column(Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(goal.name.ifBlank { "Weekly goal" }, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${progress.done} of ${progress.target} this week",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (progress.met) green else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
                if (progress.weeksInARow > 0) {
                    Text(
                        if (progress.weeksInARow == 1) "1 week in a row" else "${progress.weeksInARow} weeks in a row",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (progress.doneToday) OutlinedButton(onClick = onDoneToday, enabled = false) { Text("Done today") }
            else if (progress.met) OutlinedButton(onClick = onDoneToday) { Text("Done today") }
            else Button(onClick = onDoneToday) { Text("Done today") }
        }
    }
}

