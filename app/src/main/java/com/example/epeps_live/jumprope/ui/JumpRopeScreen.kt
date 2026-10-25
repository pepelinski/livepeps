package com.example.epeps_live.jumprope.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.epeps_live.jumprope.domain.JumpRopeGambler
import com.example.epeps_live.jumprope.domain.JumpRopeSettings
import com.example.epeps_live.ui.MainBottomBar
import com.example.epeps_live.ui.NumberDialog
import com.example.epeps_live.ui.StepperRow
import com.example.epeps_live.util.formatTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class Field { ROUNDS, WORK_MIN, WORK_MAX, REST_MIN, REST_MAX, GET_READY }

/**
 * Set the number of rounds and the range of work and rest time, then spin: every round gets its own random work and
 * rest time from those ranges. Start runs the drawn workout in the interval timer (get ready, work, rest, beeps).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JumpRopeScreen(viewModel: JumpRopeViewModel, onSelectTab: (String) -> Unit, onBack: () -> Unit, onStarted: () -> Unit) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val rounds by viewModel.rounds.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Field?>(null) }
    var rolling by remember { mutableStateOf(false) }
    var rollText by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val step = JumpRopeSettings.STEP

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Jump rope") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
        bottomBar = { MainBottomBar("sport", onSelectTab) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StepperRow("Rounds", settings.rounds.toString(),
                        onMinus = { viewModel.update(settings.copy(rounds = settings.rounds - 1)) },
                        onPlus = { viewModel.update(settings.copy(rounds = settings.rounds + 1)) },
                        onEdit = { editing = Field.ROUNDS })
                    Text("Work time", style = MaterialTheme.typography.titleSmall)
                    StepperRow("Shortest", formatTime(settings.workMin),
                        onMinus = { viewModel.update(settings.copy(workMin = settings.workMin - step)) },
                        onPlus = { viewModel.update(settings.copy(workMin = settings.workMin + step)) },
                        onEdit = { editing = Field.WORK_MIN })
                    StepperRow("Longest", formatTime(settings.workMax),
                        onMinus = { viewModel.update(settings.copy(workMax = settings.workMax - step)) },
                        onPlus = { viewModel.update(settings.copy(workMax = settings.workMax + step)) },
                        onEdit = { editing = Field.WORK_MAX })
                    Text("Rest time", style = MaterialTheme.typography.titleSmall)
                    StepperRow("Shortest", formatTime(settings.restMin),
                        onMinus = { viewModel.update(settings.copy(restMin = settings.restMin - step)) },
                        onPlus = { viewModel.update(settings.copy(restMin = settings.restMin + step)) },
                        onEdit = { editing = Field.REST_MIN })
                    StepperRow("Longest", formatTime(settings.restMax),
                        onMinus = { viewModel.update(settings.copy(restMax = settings.restMax - step)) },
                        onPlus = { viewModel.update(settings.copy(restMax = settings.restMax + step)) },
                        onEdit = { editing = Field.REST_MAX })
                    StepperRow("Get ready", formatTime(settings.getReady),
                        onMinus = { viewModel.update(settings.copy(getReady = settings.getReady - step)) },
                        onPlus = { viewModel.update(settings.copy(getReady = settings.getReady + step)) },
                        onEdit = { editing = Field.GET_READY })
                }
            }

            Button(
                onClick = {
                    scope.launch {
                        rolling = true
                        // A short roll of random times before the real draw lands, just for the feel of it.
                        repeat(8) {
                            rollText = JumpRopeGambler.spin(settings.copy(rounds = 1)).first().let { "${it.work} s / ${it.rest} s" }
                            delay(70)
                        }
                        viewModel.spin()
                        rolling = false
                    }
                },
                enabled = !rolling,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) { Text(if (rounds == null) "Spin" else "Spin again", fontSize = 20.sp) }
            OutlinedButton(
                onClick = { viewModel.spinAndStart(onStarted) },
                enabled = !rolling,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) { Text("Spin and start now (a surprise)", fontSize = 18.sp) }

            val drawn = rounds
            if (rolling) {
                Text(rollText, fontSize = 36.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally))
            } else if (drawn != null) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "${drawn.size} rounds, ${formatTime(JumpRopeGambler.totalSeconds(settings, drawn))} in total",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        drawn.forEachIndexed { index, round ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Round ${index + 1}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "Jump ${formatTime(round.work)}" + if (index < drawn.lastIndex && round.rest > 0) ",  rest ${formatTime(round.rest)}" else "",
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
                Button(
                    onClick = { viewModel.start(onStarted) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) { Text("Start", fontSize = 20.sp) }
                Text(
                    "Beeps and vibration follow the switches on the Timer tab.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        editing?.let { field ->
            val (title, initial, range) = when (field) {
                Field.ROUNDS -> Triple("Rounds", settings.rounds, 1..JumpRopeSettings.MAX_ROUNDS)
                Field.WORK_MIN -> Triple("Shortest work (seconds)", settings.workMin, step..JumpRopeSettings.MAX_SECONDS)
                Field.WORK_MAX -> Triple("Longest work (seconds)", settings.workMax, step..JumpRopeSettings.MAX_SECONDS)
                Field.REST_MIN -> Triple("Shortest rest (seconds)", settings.restMin, 0..JumpRopeSettings.MAX_SECONDS)
                Field.REST_MAX -> Triple("Longest rest (seconds)", settings.restMax, 0..JumpRopeSettings.MAX_SECONDS)
                Field.GET_READY -> Triple("Get ready (seconds)", settings.getReady, 0..60)
            }
            NumberDialog(
                title = title,
                initial = initial,
                range = range,
                suffix = if (field == Field.ROUNDS) "rounds" else "s",
                onDismiss = { editing = null },
                onConfirm = { value ->
                    viewModel.update(
                        when (field) {
                            Field.ROUNDS -> settings.copy(rounds = value)
                            Field.WORK_MIN -> settings.copy(workMin = value)
                            Field.WORK_MAX -> settings.copy(workMax = value)
                            Field.REST_MIN -> settings.copy(restMin = value)
                            Field.REST_MAX -> settings.copy(restMax = value)
                            Field.GET_READY -> settings.copy(getReady = value)
                        },
                    )
                    editing = null
                },
            )
        }
    }
}

