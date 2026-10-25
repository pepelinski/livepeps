package com.example.epeps_live.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The 20 colours habits and categories can have, in a grid of 5 columns and 4 rows. Colours are stored as their
 * index in this list (not as a raw colour), so a shade can be tuned later without touching saved data.
 * [NONE] (-1) means "no colour chosen".
 */
object ColorPalette {
    const val NONE = -1
    const val COLUMNS = 5

    val colors: List<Color> = listOf(
        Color(0xFFE53935), Color(0xFFD81B60), Color(0xFF8E24AA), Color(0xFF5E35B1), Color(0xFF3949AB),
        Color(0xFF1E88E5), Color(0xFF039BE5), Color(0xFF00ACC1), Color(0xFF00897B), Color(0xFF43A047),
        Color(0xFF7CB342), Color(0xFFC0CA33), Color(0xFFFDD835), Color(0xFFFFB300), Color(0xFFFB8C00),
        Color(0xFFF4511E), Color(0xFF6D4C41), Color(0xFF757575), Color(0xFF546E7A), Color(0xFF37474F),
    )

    /** The colour for [index], or null for [NONE] or anything out of range. */
    fun color(index: Int): Color? = colors.getOrNull(index)

    /** The colour as an Android ARGB int (for notifications), or null. */
    fun argb(index: Int): Int? = color(index)?.let { android.graphics.Color.argb(255, (it.red * 255).toInt(), (it.green * 255).toInt(), (it.blue * 255).toInt()) }
}

/** A round colour swatch. An empty outlined circle means "no colour"; tapping can open the picker. */
@Composable
fun ColorDot(colorIndex: Int, modifier: Modifier = Modifier, size: Dp = 22.dp, onClick: (() -> Unit)? = null) {
    val color = ColorPalette.color(colorIndex)
    val base = modifier.size(size).clip(CircleShape)
    val shaped = if (color != null) base.background(color) else base.border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
    Box(if (onClick != null) shaped.clickable(onClick = onClick) else shaped)
}

/** Pick one of the 20 colours from a grid, or clear it. [onPick] gets the palette index or [ColorPalette.NONE]. */
@Composable
fun ColorPickerDialog(title: String, selected: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ColorPalette.colors.chunked(ColorPalette.COLUMNS).forEachIndexed { row, rowColors ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowColors.forEachIndexed { column, color ->
                            val index = row * ColorPalette.COLUMNS + column
                            Box(
                                Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .then(
                                        if (index == selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier,
                                    )
                                    .clickable { onPick(index) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (index == selected) Text("âœ“", color = Color.White, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onPick(ColorPalette.NONE) }) { Text("No colour") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Card colours for a picked palette colour: the colour softly blended into the normal card, text unchanged. */
@Composable
fun tintedCardColors(colorIndex: Int): androidx.compose.material3.CardColors {
    val base = androidx.compose.material3.CardDefaults.cardColors()
    val tint = ColorPalette.color(colorIndex) ?: return base
    return androidx.compose.material3.CardDefaults.cardColors(containerColor = tint.copy(alpha = 0.28f).compositeOver(base.containerColor))
}

