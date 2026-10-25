package com.example.epeps_live.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Existing values as tappable chips under a text field, so a category or equipment can be picked or typed. */
@Composable
fun SuggestionRow(values: List<String>, selected: String, onPick: (String) -> Unit) {
    if (values.isEmpty()) return
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        values.forEach { value ->
            FilterChip(
                selected = value.equals(selected.trim(), ignoreCase = true),
                onClick = { onPick(value) },
                label = { Text(value) },
            )
        }
    }
}
