package com.example.epeps_live

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.epeps_live.habits.ui.HabitDetailScreen
import com.example.epeps_live.habits.ui.HabitsScreen
import com.example.epeps_live.habits.ui.HabitsViewModel
import com.example.epeps_live.habits.ui.ReviewScreen
import com.example.epeps_live.habits.ui.SettingsScreen
import com.example.epeps_live.score.ScoreScreen
import com.example.epeps_live.score.ScoreViewModel
import com.example.epeps_live.timer.ui.PresetEditorScreen
import com.example.epeps_live.timer.ui.TimerListScreen
import com.example.epeps_live.timer.ui.TimerRunScreen
import com.example.epeps_live.timer.ui.TimerViewModel
import com.example.epeps_live.ui.theme.Epeps_liveTheme

class MainActivity : ComponentActivity() {
    private val habitsViewModel: HabitsViewModel by viewModels()
    private val timerViewModel: TimerViewModel by viewModels()

    /** A route asked for by a notification; consumed once by the navigation host. */
    private var pendingDestination by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // After a rotation the same intent is delivered again; only act on a fresh launch.
        if (savedInstanceState == null) pendingDestination = intent.getStringExtra(EXTRA_DESTINATION)
        setContent {
            Epeps_liveTheme {
                val nav = rememberNavController()

                LaunchedEffect(pendingDestination) {
                    pendingDestination?.let {
                        nav.navigate(it) { launchSingleTop = true }
                        pendingDestination = null
                    }
                }

                // One tab per function; switching keeps each tab's own back stack.
                val goToTab: (String) -> Unit = { route ->
                    nav.navigate(route) {
                        popUpTo("habits") { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
                val openRun: () -> Unit = {
                    nav.navigate("timer/run") {
                        popUpTo("timer")
                        launchSingleTop = true
                    }
                }

                NavHost(nav, startDestination = "habits") {
                    composable("habits") {
                        HabitsScreen(
                            habitsViewModel,
                            onSelectTab = goToTab,
                            onOpenHabit = { nav.navigate("habit/$it") },
                            onOpenReview = { nav.navigate("review") },
                            onOpenScore = { nav.navigate("score") },
                            onOpenSettings = { nav.navigate("settings") },
                        )
                    }
                    composable("score") {
                        val scoreViewModel: ScoreViewModel = viewModel()
                        val tables by scoreViewModel.tables.collectAsStateWithLifecycle()
                        ScoreScreen(tables, onBack = { nav.popBackStack() })
                    }
                    composable("review") {
                        val habits by habitsViewModel.habits.collectAsStateWithLifecycle()
                        val settings by habitsViewModel.reviewSettings.collectAsStateWithLifecycle()
                        ReviewScreen(
                            habits = habits,
                            windowDays = settings?.intervalDays,
                            onSetOutcome = habitsViewModel::setOutcome,
                            onBack = { nav.popBackStack() },
                        )
                    }
                    composable("settings") {
                        val settings by habitsViewModel.reviewSettings.collectAsStateWithLifecycle()
                        settings?.let {
                            SettingsScreen(
                                settings = it,
                                onChange = habitsViewModel::setReviewSettings,
                                onTestReview = habitsViewModel::sendTestReview,
                                onBack = { nav.popBackStack() },
                            )
                        }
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

                    composable("timer") {
                        TimerListScreen(
                            timerViewModel,
                            onSelectTab = goToTab,
                            onOpenPreset = { nav.navigate("timer/preset/$it") },
                            onOpenRun = openRun,
                        )
                    }
                    composable(
                        "timer/preset/{id}",
                        arguments = listOf(navArgument("id") { type = NavType.LongType }),
                    ) { entry ->
                        PresetEditorScreen(
                            presetId = entry.arguments?.getLong("id") ?: -1L,
                            viewModel = timerViewModel,
                            onBack = { nav.popBackStack() },
                            onOpenRun = openRun,
                        )
                    }
                    composable("timer/run") {
                        TimerRunScreen(timerViewModel, onBack = { nav.popBackStack() })
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(EXTRA_DESTINATION)?.let { pendingDestination = it }
    }

    override fun onResume() {
        super.onResume()
        habitsViewModel.refreshToday()
    }

    companion object {
        /** A navigation route (e.g. "review", "timer/run") that a notification wants opened. */
        const val EXTRA_DESTINATION = "destination"
    }
}
