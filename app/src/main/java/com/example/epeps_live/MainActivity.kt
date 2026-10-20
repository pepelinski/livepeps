package com.example.epeps_live

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.epeps_live.habits.ui.HabitDetailScreen
import com.example.epeps_live.habits.ui.HabitsScreen
import com.example.epeps_live.habits.ui.HabitsViewModel
import com.example.epeps_live.ui.theme.Epeps_liveTheme

class MainActivity : ComponentActivity() {
    private val habitsViewModel: HabitsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Epeps_liveTheme {
                // Single function for now. A bottom navigation bar is added when the second one arrives.
                val nav = rememberNavController()
                NavHost(nav, startDestination = "habits") {
                    composable("habits") {
                        HabitsScreen(habitsViewModel, onOpenHabit = { nav.navigate("habit/$it") })
                    }
                    composable(
                        "habit/{id}",
                        arguments = listOf(navArgument("id") { type = NavType.LongType }),
                    ) { entry ->
                        val id = entry.arguments?.getLong("id") ?: -1L
                        val habits by habitsViewModel.habits.collectAsStateWithLifecycle()
                        val item = habits?.firstOrNull { it.habit.id == id }
                        HabitDetailScreen(
                            item = item,
                            onBack = { nav.popBackStack() },
                            onSetReminder = { habitsViewModel.setReminder(id, it) },
                            onSetOutcome = { date, outcome -> habitsViewModel.setOutcome(id, date, outcome) },
                            onEdit = { name, question, mode -> habitsViewModel.editHabit(id, name, question, mode) },
                            onTestNotification = { item?.let { habitsViewModel.sendTestNotification(it.habit) } },
                            onSetArchived = { habitsViewModel.setArchived(id, it) },
                            onDelete = { habitsViewModel.delete(id) },
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        habitsViewModel.refreshToday()
    }
}
