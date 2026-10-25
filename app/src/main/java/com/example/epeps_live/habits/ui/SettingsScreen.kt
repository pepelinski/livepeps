package com.example.epeps_live.habits.ui

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.epeps_live.habits.data.ReviewSettings
import com.example.epeps_live.habits.reminders.ReviewTime
import com.example.epeps_live.ui.DayCircles
import com.example.epeps_live.ui.StepSlider
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** App-wide settings. For now only the review; more sections can be added below it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: ReviewSettings,
    onChange: (ReviewSettings) -> Unit,
    onTestReview: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var permissionDenied by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            permissionDenied = false
            onChange(settings.copy(enabled = true))
        } else {
            permissionDenied = true
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Settings") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Review", style = MaterialTheme.typography.titleMedium)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SwitchRow(
                        "Review reminder",
                        "A notification that opens the review, where you fill in unanswered days",
                        settings.enabled,
                    ) { on ->
                        val granted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.POST_NOTIFICATIONS,
                        ) == PackageManager.PERMISSION_GRANTED
                        when {
                            !on -> onChange(settings.copy(enabled = false))
                            granted -> onChange(settings.copy(enabled = true))
                            else -> permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }

                    if (permissionDenied) {
                        Text(
                            "Notifications are blocked for this app, so the review reminder cannot appear.",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        TextButton(onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                            )
                        }) { Text("Open notification settings") }
                    }

                    if (settings.enabled) {
                        val next = ReviewTime.next(
                            LocalDateTime.now(), settings.minutes, DayOfWeek.of(settings.dayOfWeek),
                            settings.intervalDays, settings.lastReviewDate,
                        )
                        Text(
                            "Next review: ${next.format(DateTimeFormatter.ofPattern("EEE d MMM, HH:mm"))}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Time: %02d:%02d".format(settings.minutes / 60, settings.minutes % 60))
                        TextButton(onClick = {
                            TimePickerDialog(
                                context,
                                { _, hour, minute -> onChange(settings.copy(minutes = hour * 60 + minute)) },
                                settings.minutes / 60,
                                settings.minutes % 60,
                                true,
                            ).show()
                        }) { Text("Change") }
                    }

                    Text("Day: ${DayOfWeek.of(settings.dayOfWeek).getDisplayName(TextStyle.FULL, Locale.getDefault())}")
                    DayCircles(
                        isSelected = { it + 1 == settings.dayOfWeek },
                        onClick = { onChange(settings.copy(dayOfWeek = it + 1)) },
                    )

                    StepSlider(
                        title = "Frequency",
                        options = ReviewTime.INTERVALS,
                        value = settings.intervalDays,
                        label = ReviewTime::intervalLabel,
                        startLabel = "Every week",
                        endLabel = "Every month",
                        onChange = { onChange(settings.copy(intervalDays = it)) },
                    )

                    TextButton(onClick = onTestReview) { Text("Send test notification") }
                }
            }

            com.example.epeps_live.backup.BackupCard()
        }
    }
}
