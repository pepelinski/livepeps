package com.example.epeps_live.score

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private val valueWidth = 64.dp

/** Shows every table the registered sources provide, grouped under a heading per function. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoreScreen(tables: List<ScoreTable>?, onBack: () -> Unit) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Score") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Back") } },
            )
        },
    ) { padding ->
        if (tables == null) {
            Box(Modifier.fillMaxSize().padding(padding))
            return@Scaffold
        }
        if (tables.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Nothing to show yet.")
            }
            return@Scaffold
        }

        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            tables.groupBy { it.category }.forEach { (category, group) ->
                Text(category, style = MaterialTheme.typography.titleLarge)
                group.forEach { table -> TableCard(table) }
            }
        }
    }
}

@Composable
private fun TableCard(table: ScoreTable) {
    Text(table.title, style = MaterialTheme.typography.titleMedium)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth()) {
                Box(Modifier.weight(1f))
                table.columns.forEach {
                    Text(
                        it,
                        Modifier.width(valueWidth),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                    )
                }
            }
            HorizontalDivider()
            table.rows.forEach { row ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(row.title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    row.values.forEach {
                        Text(it, Modifier.width(valueWidth), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.End)
                    }
                }
            }
        }
    }
}
