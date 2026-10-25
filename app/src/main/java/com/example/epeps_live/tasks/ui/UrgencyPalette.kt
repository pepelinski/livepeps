package com.example.epeps_live.tasks.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.epeps_live.tasks.domain.Urgency

/**
 * The colour of a task's state, shared by the Tasks screen and the widget so they always agree: green while there is
 * time, amber in the last day, red once overdue. Red comes from the theme's error colour; green and amber have a
 * light-mode and a dark-mode shade so they stay readable on either.
 */
object UrgencyPalette {
    val greenLight = Color(0xFF2E7D32)
    val greenDark = Color(0xFF81C784)
    val amberLight = Color(0xFFB26A00)
    val amberDark = Color(0xFFFFB74D)
}

@Composable
fun urgencyColor(urgency: Urgency): Color {
    val dark = isSystemInDarkTheme()
    return when (urgency) {
        Urgency.OVERDUE -> MaterialTheme.colorScheme.error
        Urgency.SOON -> if (dark) UrgencyPalette.amberDark else UrgencyPalette.amberLight
        Urgency.LATER -> if (dark) UrgencyPalette.greenDark else UrgencyPalette.greenLight
    }
}
