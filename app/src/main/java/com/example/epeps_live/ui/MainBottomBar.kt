package com.example.epeps_live.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.painterResource
import com.example.epeps_live.R

/**
 * One tab per function. The sport screens (timer, routines, gamblers, exercises, log) share the Sport tab and are
 * reached from its menu. A new function adds an item here and a route in MainActivity.
 */
@Composable
fun MainBottomBar(selected: String, onSelect: (String) -> Unit) {
    NavigationBar {
        NavigationBarItem(
            selected = selected == "day",
            onClick = { onSelect("day") },
            icon = { Icon(painterResource(R.drawable.ic_day), contentDescription = null) },
            label = { Text("Day") },
        )
        NavigationBarItem(
            selected = selected == "habits",
            onClick = { onSelect("habits") },
            icon = { Icon(painterResource(R.drawable.ic_stat_habit), contentDescription = null) },
            label = { Text("Habits") },
        )
        NavigationBarItem(
            selected = selected == "sport",
            onClick = { onSelect("sport") },
            icon = { Icon(painterResource(R.drawable.ic_fitness), contentDescription = null) },
            label = { Text("Sport") },
        )
        NavigationBarItem(
            selected = selected == "tasks",
            onClick = { onSelect("tasks") },
            icon = { Icon(painterResource(R.drawable.ic_repeat), contentDescription = null) },
            label = { Text("Tasks") },
        )
        NavigationBarItem(
            selected = selected == "more",
            onClick = { onSelect("more") },
            icon = { Icon(painterResource(R.drawable.ic_more), contentDescription = null) },
            label = { Text("More") },
        )
    }
}

