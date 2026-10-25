package com.example.epeps_live.feedback

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay

private const val VISIBLE_MILLIS = 3_500L

/**
 * The bar at the bottom that shows a message and fades away by itself. It keeps the last text while it fades out,
 * and a new message replaces the old one and restarts the timer.
 */
@Composable
fun MessageBar(modifier: Modifier = Modifier) {
    val message by MessageCenter.message.collectAsStateWithLifecycle()
    var lastShown by remember { mutableStateOf<Message?>(null) }

    LaunchedEffect(message?.id) {
        val shown = message ?: return@LaunchedEffect
        lastShown = shown
        delay(VISIBLE_MILLIS)
        MessageCenter.dismiss(shown.id)
    }

    AnimatedVisibility(
        visible = message != null,
        modifier = modifier,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut(),
    ) {
        lastShown?.let {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shadowElevation = 6.dp,
            ) {
                Text(it.text, Modifier.padding(horizontal = 18.dp, vertical = 12.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
