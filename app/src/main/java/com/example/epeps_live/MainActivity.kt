package com.example.epeps_live

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.epeps_live.feedback.MessageBar
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.sport.data.StarterContentLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.epeps_live.exercises.ui.ExercisesScreen
import com.example.epeps_live.exercises.ui.ExercisesViewModel
import com.example.epeps_live.gambler.ui.GamblerScreen
import com.example.epeps_live.gambler.ui.GamblerViewModel
import com.example.epeps_live.habits.ui.HabitDetailScreen
import com.example.epeps_live.habits.ui.HabitsScreen
import com.example.epeps_live.habits.ui.HabitsViewModel
import com.example.epeps_live.habits.ui.ReviewScreen
import com.example.epeps_live.routines.ui.RoutineEditorScreen
import com.example.epeps_live.routines.ui.RoutineRunScreen
import com.example.epeps_live.routines.ui.RoutinesScreen
import com.example.epeps_live.routines.ui.RoutinesViewModel
import com.example.epeps_live.score.ScoreScreen
import com.example.epeps_live.sport.ui.SportScreen
import com.example.epeps_live.tasks.data.TaskRepository
import com.example.epeps_live.tasks.reminders.TaskReminderScheduler
import com.example.epeps_live.tasks.ui.TaskEditorScreen
import com.example.epeps_live.tasks.widget.TasksWidget
import androidx.glance.appwidget.updateAll
import com.example.epeps_live.tasks.ui.TasksScreen
import com.example.epeps_live.tasks.ui.TasksViewModel
import com.example.epeps_live.score.ScoreViewModel
import com.example.epeps_live.timer.ui.TimerRunScreen
import com.example.epeps_live.timer.ui.TimerScreen
import com.example.epeps_live.timer.ui.TimerViewModel
import com.example.epeps_live.ui.theme.Epeps_liveTheme

class MainActivity : ComponentActivity() {
    private val habitsViewModel: HabitsViewModel by viewModels()
    private val timerViewModel: TimerViewModel by viewModels()
    private val dayViewModel: com.example.epeps_live.day.ui.DayViewModel by viewModels()
    private val settingsViewModel: com.example.epeps_live.settings.ui.SettingsViewModel by viewModels()

    /** A route asked for by a notification; consumed once by the navigation host. */
    private var pendingDestination by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Built-in exercises and routines: receives any content pack this phone does not have yet (a no-op otherwise).
        lifecycleScope.launch(Dispatchers.IO) {
            val database = AppDatabase.get(applicationContext)
            com.example.epeps_live.feedback.Feedback.load(applicationContext)
            StarterContentLoader(database).applyPending()
            com.example.epeps_live.workouts.data.WorkoutRepository(database.workoutDao()).expandLegacyRoutineLines(database.routineDao())
            // Safety net: every task with reminders on has its next alarm, whatever happened since the last start.
            TaskReminderScheduler(applicationContext).rescheduleAll(TaskRepository(database.taskDao()).getAll())
            com.example.epeps_live.goals.reminders.GoalScheduler(applicationContext)
                .rescheduleAll(com.example.epeps_live.goals.data.GoalRepository(database.goalDao()).getAll())
            TasksWidget().updateAll(applicationContext)
        }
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
                val sportScreens = setOf("timer", "routines", "gambler", "jumprope", "exercises", "log")
                val goToTab: (String) -> Unit = { route ->
                    val here = nav.currentDestination?.route
                    if (route == "sport" && here != null && here in sportScreens) {
                        // Tapping Sport while inside one of its screens returns to the Sport menu.
                        nav.popBackStack("sport", inclusive = false)
                    } else if (route == "more" && here != null && (here == "score" || here.startsWith("settings"))) {
                        // The score and settings screens belong to the More tab.
                        nav.popBackStack("more", inclusive = false)
                    } else if (route == "day" && here != null && here.startsWith("day/")) {
                        // The same for the layout screens of the Day tab.
                        nav.popBackStack("day", inclusive = false)
                    } else {
                        nav.navigate(route) {
                            popUpTo("day") { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
                val openRun: () -> Unit = {
                    nav.navigate("timer/run") {
                        popUpTo("timer")
                        launchSingleTop = true
                    }
                }

                Box(Modifier.fillMaxSize()) {
                NavHost(nav, startDestination = "day") {
                    composable("day") {
                        com.example.epeps_live.day.ui.DayScreen(
                            dayViewModel,
                            onSelectTab = goToTab,
                            onOpenLayouts = { nav.navigate("day/layouts") },
                        )
                    }
                    composable("day/layouts") {
                        com.example.epeps_live.day.ui.DayLayoutsScreen(
                            dayViewModel,
                            onBack = { nav.popBackStack() },
                            onOpenPreset = { nav.navigate("day/layout/$it") },
                            onOpenPhase = { nav.navigate("day/phase/$it") },
                        )
                    }
                    composable(
                        "day/layout/{id}",
                        arguments = listOf(navArgument("id") { type = NavType.LongType }),
                    ) { entry ->
                        com.example.epeps_live.day.ui.DayPresetEditorScreen(
                            presetId = entry.arguments?.getLong("id") ?: -1L,
                            viewModel = dayViewModel,
                            onBack = { nav.popBackStack() },
                            onOpenPreset = { nav.navigate("day/layout/$it") { popUpTo("day/layouts") } },
                        )
                    }
                    composable(
                        "day/phase/{id}",
                        arguments = listOf(navArgument("id") { type = NavType.LongType }),
                    ) { entry ->
                        com.example.epeps_live.day.ui.DayPhaseEditorScreen(
                            phaseId = entry.arguments?.getLong("id") ?: -1L,
                            viewModel = dayViewModel,
                            onBack = { nav.popBackStack() },
                            onOpenPhase = { nav.navigate("day/phase/$it") { popUpTo("day/layouts") } },
                        )
                    }
                    composable("habits") {
                        HabitsScreen(
                            habitsViewModel,
                            onSelectTab = goToTab,
                            onOpenHabit = { nav.navigate("habit/$it") },
                            onOpenReview = { nav.navigate("review") },
                        )
                    }
                    composable("more") {
                        com.example.epeps_live.settings.ui.MoreScreen(onSelectTab = goToTab, onOpen = { nav.navigate(it) })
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
                            val pools by settingsViewModel.pools.collectAsStateWithLifecycle()
                            val limits by settingsViewModel.dayPartLimits.collectAsStateWithLifecycle()
                            com.example.epeps_live.settings.ui.GlobalSettingsScreen(
                                pools = pools,
                                onFrequency = settingsViewModel::setFrequency,
                                onOpenMessages = { nav.navigate("settings/messages") },
                                dayPartLimits = limits,
                                onMorningEnd = settingsViewModel::setMorningEnd,
                                onMiddayEnd = settingsViewModel::setMiddayEnd,
                                reviewSettings = it,
                                onChangeReview = habitsViewModel::setReviewSettings,
                                onTestReview = habitsViewModel::sendTestReview,
                                onBack = { nav.popBackStack() },
                            )
                        }
                    }
                    composable("settings/messages") {
                        val pools by settingsViewModel.pools.collectAsStateWithLifecycle()
                        com.example.epeps_live.settings.ui.MessageKindsScreen(
                            pools = pools,
                            onBack = { nav.popBackStack() },
                            onOpenKind = { nav.navigate("settings/messages/${it.name}") },
                        )
                    }
                    composable("settings/messages/{kind}") { entry ->
                        val pools by settingsViewModel.pools.collectAsStateWithLifecycle()
                        val kind = com.example.epeps_live.feedback.MessageKind.entries.firstOrNull { it.name == entry.arguments?.getString("kind") }
                        if (kind != null) {
                            com.example.epeps_live.settings.ui.MessageEditorScreen(
                                kind = kind,
                                pools = pools,
                                onSave = { settingsViewModel.saveLines(kind, it) },
                                onReset = { settingsViewModel.resetLines(kind) },
                                onTryOne = { settingsViewModel.tryOne(kind) },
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
                            onEdit = { name, question, mode, color, spec -> habitsViewModel.editHabit(id, name, question, mode, color, spec) },
                            onSetAmount = { date, amount -> habitsViewModel.setAmount(id, date, amount) },
                            onTestNotification = { item?.let { habitsViewModel.sendTestNotification(it.habit) } },
                            onSetArchived = { habitsViewModel.setArchived(id, it) },
                            onDelete = { habitsViewModel.delete(id) },
                        )
                    }

                    composable("timer") {
                        TimerScreen(timerViewModel, onSelectTab = goToTab, onBack = { nav.popBackStack() }, onOpenRun = openRun)
                    }
                    composable("tasks") {
                        val tasksViewModel: TasksViewModel = viewModel()
                        val goalsViewModel: com.example.epeps_live.goals.ui.GoalsViewModel = viewModel()
                        TasksScreen(
                            tasksViewModel, goalsViewModel,
                            onSelectTab = goToTab,
                            onOpenTask = { nav.navigate("tasks/edit/$it") },
                            onOpenGoal = { nav.navigate("goals/edit/$it") },
                        )
                    }
                    composable(
                        "goals/edit/{id}",
                        arguments = listOf(navArgument("id") { type = NavType.LongType }),
                    ) { entry ->
                        val goalsViewModel: com.example.epeps_live.goals.ui.GoalsViewModel = viewModel()
                        com.example.epeps_live.goals.ui.GoalEditorScreen(
                            goalId = entry.arguments?.getLong("id") ?: -1L,
                            viewModel = goalsViewModel,
                            onBack = { nav.popBackStack() },
                        )
                    }
                    composable(
                        "tasks/edit/{id}",
                        arguments = listOf(navArgument("id") { type = NavType.LongType }),
                    ) { entry ->
                        val tasksViewModel: TasksViewModel = viewModel()
                        TaskEditorScreen(
                            taskId = entry.arguments?.getLong("id") ?: -1L,
                            viewModel = tasksViewModel,
                            onBack = { nav.popBackStack() },
                        )
                    }
                    composable("sport") {
                        SportScreen(onSelectTab = goToTab, onOpen = { nav.navigate(it) })
                    }
                    composable("routines") {
                        val routinesViewModel: RoutinesViewModel = viewModel()
                        RoutinesScreen(
                            routinesViewModel,
                            onSelectTab = goToTab,
                            onBack = { nav.popBackStack() },
                            onOpenRoutine = { nav.navigate("routines/edit/$it") },
                            onStartRoutine = { nav.navigate("routines/run/$it") },
                        )
                    }
                    composable(
                        "routines/edit/{id}",
                        arguments = listOf(navArgument("id") { type = NavType.LongType }),
                    ) { entry ->
                        val routinesViewModel: RoutinesViewModel = viewModel()
                        val id = entry.arguments?.getLong("id") ?: -1L
                        RoutineEditorScreen(
                            routineId = id,
                            viewModel = routinesViewModel,
                            onBack = { nav.popBackStack() },
                            onStart = { nav.navigate("routines/run/$id") },
                        )
                    }
                    composable(
                        "routines/run/{id}",
                        arguments = listOf(navArgument("id") { type = NavType.LongType }),
                    ) { entry ->
                        val routinesViewModel: RoutinesViewModel = viewModel()
                        RoutineRunScreen(
                            routineId = entry.arguments?.getLong("id") ?: -1L,
                            viewModel = routinesViewModel,
                            onBack = { nav.popBackStack() },
                        )
                    }
                    composable("gambler") {
                        val gamblerViewModel: GamblerViewModel = viewModel()
                        GamblerScreen(gamblerViewModel, onSelectTab = goToTab, onBack = { nav.popBackStack() })
                    }
                    composable("jumprope") {
                        val jumpRopeViewModel: com.example.epeps_live.jumprope.ui.JumpRopeViewModel = viewModel()
                        com.example.epeps_live.jumprope.ui.JumpRopeScreen(
                            jumpRopeViewModel,
                            onSelectTab = goToTab,
                            onBack = { nav.popBackStack() },
                            onStarted = { nav.navigate("timer/run") { launchSingleTop = true } },
                        )
                    }
                    composable("log") {
                        com.example.epeps_live.sport.ui.SportLogScreen(viewModel(), onSelectTab = goToTab, onBack = { nav.popBackStack() })
                    }
                    composable("exercises") {
                        val exercisesViewModel: ExercisesViewModel = viewModel()
                        ExercisesScreen(exercisesViewModel, onSelectTab = goToTab, onBack = { nav.popBackStack() })
                    }
                    composable("timer/run") {
                        TimerRunScreen(timerViewModel, onBack = { nav.popBackStack() })
                    }
                }
                    MessageBar(
                        Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    )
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







