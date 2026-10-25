package com.example.epeps_live.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * A collapsible section for a category: a coloured bar down its left edge, a colour dot you can tap to change the
 * colour, the name with its count, and Show / Hide. Used by the exercise library and the routines, so both look and
 * work the same. The rows go in [content] and are shown when [open].
 */
@Composable
fun CategoryCard(
    title: String,
    colorIndex: Int,
    open: Boolean,
    onToggle: () -> Unit,
    onPickColor: () -> Unit,
    content: @Composable () -> Unit,
) {
    val color = ColorPalette.color(colorIndex)
    Card(Modifier.fillMaxWidth(), colors = tintedCardColors(colorIndex)) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            if (color != null) {
                Box(Modifier.fillMaxHeight().width(6.dp).background(color, RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp)))
            }
            Column(Modifier.weight(1f)) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ColorDot(colorIndex, onClick = onPickColor)
                    Row(
                        Modifier.weight(1f).clickable(onClick = onToggle).padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        Text(if (open) "Hide" else "Show", color = MaterialTheme.colorScheme.primary)
                    }
                }
                if (open) {
                    HorizontalDivider()
                    content()
                }
            }
        }
    }
}

