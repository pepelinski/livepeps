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
import com.example.epeps_live.leaderboard.LeaderboardScreen
import com.example.epeps_live.leaderboard.LeaderboardViewModel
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
import com.example.epeps_live.ui.theme.Epeps_liveTheme

class MainActivity : ComponentActivity() {
    private val habitsViewModel: HabitsViewModel by viewModels()

    /** Set when the review notification was tapped; consumed once by the navigation host. */
    private var openReviewRequest by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // After a rotation the same intent is delivered again; only act on a fresh launch.
        if (savedInstanceState == null) openReviewRequest = intent.getBooleanExtra(EXTRA_OPEN_REVIEW, false)
        setContent {
            Epeps_liveTheme {
                // Single function for now. A bottom navigation bar is added when the second one arrives.
                val nav = rememberNavController()

                LaunchedEffect(openReviewRequest) {
                    if (openReviewRequest) {
                        nav.navigate("review") { launchSingleTop = true }
                        openReviewRequest = false
                    }
                }

                NavHost(nav, startDestination = "habits") {
                    composable("habits") {
                        HabitsScreen(
                            habitsViewModel,
                            onOpenHabit = { nav.navigate("habit/$it") },
                            onOpenReview = { nav.navigate("review") },
                            onOpenLeaderboard = { nav.navigate("leaderboard") },
                            onOpenSettings = { nav.navigate("settings") },
                        )
                    }
                    composable("leaderboard") {
                        val leaderboardViewModel: LeaderboardViewModel = viewModel()
                        val boards by leaderboardViewModel.boards.collectAsStateWithLifecycle()
                        LeaderboardScreen(boards, onBack = { nav.popBackStack() })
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
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_REVIEW, false)) openReviewRequest = true
    }

    override fun onResume() {
        super.onResume()
        habitsViewModel.refreshToday()
    }

    companion object {
        const val EXTRA_OPEN_REVIEW = "open_review"
    }
}
