package com.example.epeps_live.timer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.epeps_live.timer.domain.PhaseKind
import com.example.epeps_live.timer.domain.formatTime
import com.example.epeps_live.timer.service.TimerSession

private val workColor = Color(0xFF2E7D32)
private val restColor = Color(0xFF1565C0)
private val readyColor = Color(0xFFEF6C00)

/** Full-screen countdown, tinted by phase so it reads at a glance. The screen stays on while it is open. */
@Composable
fun TimerRunScreen(viewModel: TimerViewModel, onBack: () -> Unit) {
    val state by TimerSession.state.collectAsStateWithLifecycle()
    var hadState by remember { mutableStateOf(false) }
    var confirmStop by remember { mutableStateOf(false) }

    // When the timer ends or is stopped from the notification, leave this screen.
    LaunchedEffect(state) {
        if (state != null) hadState = true else if (hadState) onBack()
    }
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    val s = state
    if (s == null) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("No timer is running.")
            TextButton(onClick = onBack) { Text("Back") }
        }
        return
    }

    val background = when {
        s.finished -> MaterialTheme.colorScheme.background
        s.phase.kind == PhaseKind.WORK -> workColor
        s.phase.kind == PhaseKind.REST -> restColor
        else -> readyColor
    }
    val foreground = if (s.finished) MaterialTheme.colorScheme.onBackground else Color.White

    Column(
        Modifier.fillMaxSize().background(background).systemBarsPadding().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(s.name, color = foreground, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(24.dp))

        if (s.finished) {
            Text("Done", color = foreground, fontSize = 64.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(32.dp))
            Button(onClick = { viewModel.closeFinished() }) { Text("Close") }
            return@Column
        }

        Text(s.phase.kind.label.uppercase(), color = foreground, fontSize = 36.sp, fontWeight = FontWeight.Bold)
        Text(formatTime(s.remainingSeconds), color = foreground, fontSize = 112.sp, fontWeight = FontWeight.Bold)
        if (s.phase.round > 0) {
            Text("Round ${s.phase.round} / ${s.phase.totalRounds}", color = foreground, style = MaterialTheme.typography.titleLarge)
        }
        if (s.paused) {
            Text("Paused", color = foreground, style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(24.dp))

        val progress = if (s.phase.seconds > 0) 1f - s.remainingSeconds / s.phase.seconds.toFloat() else 1f
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
            color = foreground,
            trackColor = foreground.copy(alpha = 0.3f),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            s.next?.let { "Next: ${it.kind.label} ${formatTime(it.seconds)}" } ?: "Last phase",
            color = foreground.copy(alpha = 0.85f),
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(40.dp))

        val buttonColors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.25f), contentColor = Color.White)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = { if (s.paused) viewModel.resume() else viewModel.pause() },
                modifier = Modifier.weight(1f),
                colors = buttonColors,
            ) { Text(if (s.paused) "Resume" else "Pause") }
            Button(onClick = viewModel::skip, modifier = Modifier.weight(1f), colors = buttonColors) { Text("Skip") }
            Button(onClick = { confirmStop = true }, modifier = Modifier.weight(1f), colors = buttonColors) { Text("Stop") }
        }
    }

    if (confirmStop) {
        AlertDialog(
            onDismissRequest = { confirmStop = false },
            title = { Text("Stop the workout?") },
            confirmButton = { TextButton(onClick = { confirmStop = false; viewModel.stop() }) { Text("Stop") } },
            dismissButton = { TextButton(onClick = { confirmStop = false }) { Text("Keep going") } },
        )
    }
}
