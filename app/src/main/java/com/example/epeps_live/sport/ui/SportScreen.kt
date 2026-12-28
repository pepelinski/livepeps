package com.example.epeps_live.sport.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.epeps_live.R
import com.example.epeps_live.ui.MainBottomBar

/**
 * The Sport tab: a short menu of everything to do with training (the interval timer, routines, the gamblers, the
 * exercise library) and of what was done (the log).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SportScreen(onSelectTab: (String) -> Unit, onOpen: (String) -> Unit) {
    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text("Sport") }) },
        bottomBar = { MainBottomBar("sport", onSelectTab) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SportTile("Timer", "Interval timer with presets", R.drawable.ic_timer) { onOpen("timer") }
            SportTile("Routines", "Step through a list of exercises", R.drawable.ic_list) { onOpen("routines") }
            SportTile("Gambler", "Spin for a random exercise", R.drawable.ic_casino) { onOpen("gambler") }
            SportTile("Jump rope", "Spin for a random jump rope workout", R.drawable.ic_repeat) { onOpen("jumprope") }
            SportTile("Exercises", "Your exercise library", R.drawable.ic_fitness) { onOpen("exercises") }
            SportTile("Log", "What you did, with totals", R.drawable.ic_log) { onOpen("log") }
        }
    }
}

@Composable
private fun SportTile(title: String, subtitle: String, icon: Int, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}


