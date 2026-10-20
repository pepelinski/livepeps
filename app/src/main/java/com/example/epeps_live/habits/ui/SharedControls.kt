package com.example.epeps_live.habits.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Seven round Monday-first weekday toggles. [index] is 0 for Monday ... 6 for Sunday. */
@Composable
fun DayCircles(isSelected: (index: Int) -> Boolean, onClick: (index: Int) -> Unit) {
    val letters = listOf("M", "T", "W", "T", "F", "S", "S")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        letters.forEachIndexed { index, letter ->
            val selected = isSelected(index)
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    )
                    .clickable { onClick(index) },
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

/** A slider that snaps to the given [options] and saves when the finger lifts. */
@Composable
fun StepSlider(
    title: String,
    options: List<Int>,
    value: Int,
    label: (Int) -> String,
    startLabel: String,
    endLabel: String,
    onChange: (Int) -> Unit,
) {
    val saved = options.indexOf(value).takeIf { it >= 0 }
        ?: options.indexOfFirst { it >= value }.takeIf { it >= 0 }
        ?: options.lastIndex
    var position by remember(saved) { mutableFloatStateOf(saved.toFloat()) }
    val shown = position.roundToInt().coerceIn(0, options.lastIndex)

    Column {
        Text("$title: ${label(options[shown])}")
        Slider(
            value = position,
            onValueChange = { position = it },
            onValueChangeFinished = { onChange(options[shown]) },
            valueRange = 0f..options.lastIndex.toFloat(),
            steps = options.size - 2,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(startLabel, style = MaterialTheme.typography.bodySmall)
            Text(endLabel, style = MaterialTheme.typography.bodySmall)
        }
    }
}
