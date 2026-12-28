package com.example.epeps_live.ui

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.epeps_live.timer.domain.Phase
import com.example.epeps_live.timer.domain.PhaseKind
import com.example.epeps_live.timer.domain.TimerEngine
import com.example.epeps_live.timer.domain.TimerEvent
import com.example.epeps_live.timer.service.AlertPlayer
import com.example.epeps_live.util.formatTime
import kotlinx.coroutines.delay

/**
 * A countdown for one timed exercise, shared by the routine run screen and the gambler. It reuses the interval
 * timer's engine and the timer's global sound and vibration choice, so the last three seconds beep and the end
 * is signalled the same way. [resetKey] restarts it, e.g. when the next exercise comes up. It needs the screen to
 * stay on, which both users of it already do.
 */
@Composable
fun ExerciseCountdown(
    seconds: Int,
    resetKey: Any,
    sound: Boolean,
    vibration: Boolean,
    onFinished: () -> Unit = {},
    /** Starts counting at once instead of waiting for the Start button (routines that run by themselves). */
    autoStart: Boolean = false,
) {
    val context = LocalContext.current
    var running by remember(resetKey) { mutableStateOf(autoStart) }
    var remaining by remember(resetKey) { mutableIntStateOf(seconds) }

    LaunchedEffect(running, resetKey) {
        if (!running) return@LaunchedEffect
        val engine = TimerEngine(listOf(Phase(PhaseKind.WORK, seconds, 1, 1)))
        val alerts = AlertPlayer(context, sound, vibration)
        try {
            var last = SystemClock.elapsedRealtime()
            while (!engine.finished) {
                delay(100)
                val now = SystemClock.elapsedRealtime()
                val events = engine.tick(now - last)
                last = now
                remaining = engine.remainingSeconds
                events.forEach {
                    when (it) {
                        is TimerEvent.Countdown -> alerts.countdown()
                        TimerEvent.Finished -> alerts.finished()
                        is TimerEvent.PhaseStarted -> Unit
                    }
                }
            }
            running = false
            onFinished()
        } finally {
            alerts.release()
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(formatTime(remaining), fontSize = 88.sp, fontWeight = FontWeight.Bold)
        if (running) {
            OutlinedButton(onClick = { running = false; remaining = seconds }, modifier = Modifier) { Text("Reset") }
        } else {
            Button(onClick = { if (remaining <= 0) remaining = seconds; running = true }) {
                Text(if (remaining <= 0) "Again" else "Start")
            }
        }
    }
}
