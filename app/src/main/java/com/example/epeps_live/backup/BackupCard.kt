package com.example.epeps_live.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

/**
 * The Backup section of the Settings screen: save a copy of everything to a file you choose (cloud drive, computer,
 * anywhere the file picker reaches), or restore from such a file after asking.
 */
@Composable
fun BackupCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<File?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) scope.launch {
            message = try {
                BackupManager.export(context, uri)
                "Backup saved."
            } catch (e: Exception) {
                "The backup could not be saved."
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val (check, file) = BackupManager.check(context, uri)
            when (check) {
                RestoreCheck.Ok -> pending = file
                is RestoreCheck.Rejected -> message = check.reason
            }
        }
    }

    Text("Backup", style = MaterialTheme.typography.titleMedium)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Everything (habits, tasks, goals, timers, routines, settings) is saved as one file. Keep it somewhere outside the phone.",
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(
                onClick = { exportLauncher.launch(BackupManager.suggestedName(LocalDate.now())) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save a backup") }
            OutlinedButton(
                onClick = { importLauncher.launch(arrayOf("*/*")) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Restore from a backup") }
            message?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary) }
        }
    }

    pending?.let { file ->
        AlertDialog(
            onDismissRequest = { file.delete(); pending = null },
            title = { Text("Replace everything?") },
            text = { Text("All current data on this phone is replaced by the backup, and the app restarts. The current data is kept once in the app's private folder as before-restore.db.") },
            confirmButton = {
                TextButton(onClick = { pending = null; scope.launch { BackupManager.restore(context, file) } }) { Text("Restore") }
            },
            dismissButton = { TextButton(onClick = { file.delete(); pending = null }) { Text("Cancel") } },
        )
    }
}
