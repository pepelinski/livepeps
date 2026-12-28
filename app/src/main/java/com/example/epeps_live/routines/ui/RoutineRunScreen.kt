package com.example.epeps_live.routines.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.epeps_live.exercises.data.ExerciseKind
import com.example.epeps_live.exercises.domain.ExerciseFormat
import com.example.epeps_live.ui.ExerciseCountdown

/**
 * Steps through a routine one exercise at a time. Reps exercises show the amount and wait for Next; timed ones
 * show a countdown you start yourself. The screen stays on while it is open.
 */
@Composable
fun RoutineRunScreen(routineId: Long, viewModel: RoutinesViewModel, onBack: () -> Unit) {
    val routine by androidx.compose.runtime.remember(routineId) { viewModel.routine(routineId) }.collectAsStateWithLifecycle(initialValue = null)
    val steps by androidx.compose.runtime.remember(routineId) { viewModel.steps(routineId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val alerts by viewModel.alerts.collectAsStateWithLifecycle()
    var index by rememberSaveable { mutableIntStateOf(0) }
    // In a routine that runs by itself, a rest follows a step before the next one starts.
    var resting by rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    val auto = routine?.autoRun == true

    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (steps.isEmpty()) {
            Text("This routine has no exercises.")
            TextButton(onClick = onBack) { Text("Back") }
            return@Column
        }

        Text(routine?.name.orEmpty(), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))

        if (index >= steps.size) {
            Text("Routine complete", fontSize = 40.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(32.dp))
            Button(onClick = onBack) { Text("Close") }
            OutlinedButton(onClick = { index = 0; resting = false }) { Text("Again") }
            return@Column
        }

        val step = steps[index]

        /** Moves on to the next exercise (or finishes the routine and logs it). */
        fun goNext() {
            resting = false
            if (index == steps.lastIndex) viewModel.logFinished(routine?.name.orEmpty(), steps)
            index++
        }

        /** This exercise is over: a rest first when the routine runs by itself and this step has one. */
        fun stepOver() {
            if (auto && step.restAfter > 0 && index < steps.lastIndex) resting = true else goNext()
        }

        Text("Exercise ${index + 1} of ${steps.size}", style = MaterialTheme.typography.bodyLarge)
        LinearProgressIndicator(
            progress = { (index + 1) / steps.size.toFloat() },
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        )
        Spacer(Modifier.height(16.dp))

        if (resting) {
            Text("Rest", fontSize = 40.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            ExerciseCountdown(
                seconds = step.restAfter,
                resetKey = "rest-${step.position}",
                sound = alerts?.sound ?: false,
                vibration = alerts?.vibration ?: false,
                autoStart = true,
                onFinished = { goNext() },
            )
            Spacer(Modifier.height(24.dp))
            steps.getOrNull(index + 1)?.let {
                Text(
                    "Next: ${it.name}, ${ExerciseFormat.amount(it.kind, it.amount)}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(32.dp))
            Button(onClick = { goNext() }, modifier = Modifier.fillMaxWidth()) { Text("Skip rest") }
            TextButton(onClick = onBack) { Text("Leave routine") }
            return@Column
        }

        Text(step.name, fontSize = 40.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        if (step.description.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                step.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(24.dp))

        if (step.kind == ExerciseKind.TIMED) {
            ExerciseCountdown(
                seconds = step.amount,
                resetKey = step.position,
                sound = alerts?.sound ?: false,
                vibration = alerts?.vibration ?: false,
                autoStart = auto,
                onFinished = { if (auto) stepOver() },
            )
        } else {
            Text(ExerciseFormat.amount(step.kind, step.amount), fontSize = 64.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(24.dp))
        Text(
            steps.getOrNull(index + 1)?.let { "Next: ${it.name}, ${ExerciseFormat.amount(it.kind, it.amount)}" } ?: "Last exercise",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(32.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { resting = false; index-- }, enabled = index > 0, modifier = Modifier.weight(1f)) { Text("Back") }
            Button(
                // A reps step that is done gets its rest; skipping a timed step skips its rest too.
                onClick = { if (step.kind == ExerciseKind.REPS) stepOver() else goNext() },
                modifier = Modifier.weight(2f),
            ) {
                Text(if (index == steps.lastIndex) "Finish" else "Next")
            }
        }
        TextButton(onClick = onBack) { Text("Leave routine") }
    }
}


