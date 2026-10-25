package com.example.epeps_live.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import com.example.epeps_live.R

/** One tab per function. A new function adds an item here and a route in MainActivity. */
@Composable
fun MainBottomBar(selected: String, onSelect: (String) -> Unit) {
    NavigationBar {
        NavigationBarItem(
            selected = selected == "habits",
            onClick = { onSelect("habits") },
            icon = { Icon(painterResource(R.drawable.ic_stat_habit), contentDescription = null) },
            label = { Text("Habits") },
        )
        NavigationBarItem(
            selected = selected == "timer",
            onClick = { onSelect("timer") },
            icon = { Icon(painterResource(R.drawable.ic_timer), contentDescription = null) },
            label = { Text("Timer") },
        )
        NavigationBarItem(
            selected = selected == "routines",
            onClick = { onSelect("routines") },
            icon = { Icon(painterResource(R.drawable.ic_list), contentDescription = null) },
            label = { Text("Routines") },
        )
        NavigationBarItem(
            selected = selected == "gambler",
            onClick = { onSelect("gambler") },
            icon = { Icon(painterResource(R.drawable.ic_casino), contentDescription = null) },
            label = { Text("Gambler") },
        )
        NavigationBarItem(
            selected = selected == "exercises",
            onClick = { onSelect("exercises") },
            icon = { Icon(painterResource(R.drawable.ic_fitness), contentDescription = null) },
            label = { Text("Exercises") },
        )
    }
}
