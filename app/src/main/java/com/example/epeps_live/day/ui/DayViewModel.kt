package com.example.epeps_live.day.ui

import android.app.Application
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.data.Today
import com.example.epeps_live.day.data.DayBlock
import com.example.epeps_live.day.data.DayLinkType
import com.example.epeps_live.day.data.DayPreset
import com.example.epeps_live.day.data.DayRepository
import com.example.epeps_live.day.domain.BlockState
import com.example.epeps_live.day.domain.DayLogic
import com.example.epeps_live.feedback.Feedback
import com.example.epeps_live.feedback.MessageCenter
import com.example.epeps_live.goals.data.GoalRepository
import com.example.epeps_live.habits.data.HabitRepository
import com.example.epeps_live.habits.data.HabitWithStats
import com.example.epeps_live.habits.data.Outcome
import com.example.epeps_live.habits.reminders.NotificationHelper
import com.example.epeps_live.habits.reminders.ReminderScheduler
import com.example.epeps_live.tasks.data.Task
import com.example.epeps_live.tasks.data.TaskRepository
import com.example.epeps_live.tasks.reminders.TaskNotifications
import com.example.epeps_live.tasks.reminders.TaskReminderScheduler
import com.example.epeps_live.tasks.widget.TasksWidget
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

/** A habit, task or goal a block is connected to, with its name for display. */
data class LinkUi(val type: DayLinkType, val targetId: Long, val label: String)

/** One block of today with its answer. */
data class DayBlockUi(val block: DayBlock, val links: List<LinkUi>, val state: BlockState)

/** Today's layout: which one is used, and its blocks in time order. [presetId] is null when there is no plan today. */
data class DayUi(val date: LocalDate, val presetId: Long?, val presetName: String?, val blocks: List<DayBlockUi>)

@OptIn(ExperimentalCoroutinesApi::class)
class DayViewModel(app: Application) : AndroidViewModel(app) {
    private val database = AppDatabase.get(app)
    private val days = DayRepository(database.dayDao())
    private val habitRepository = HabitRepository(database.habitDao())
    private val taskRepository = TaskRepository(database.taskDao())
    private val goalRepository = GoalRepository(database.goalDao())
    private val reminderScheduler = ReminderScheduler(app)
    private val taskScheduler = TaskReminderScheduler(app)
    private val today = Today.flow

    val presets: StateFlow<List<DayPreset>> =
        days.observePresets().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Active and achieved habits, with today's answers; the Day view reads them through the habit repository. */
    val habits: StateFlow<List<HabitWithStats>> =
        habitRepository.observe(today).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val tasks: StateFlow<List<Task>> =
        taskRepository.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val goals = goalRepository.observeAll(today)

    /** Null until the database has answered. */
    val day: StateFlow<DayUi?> = combine(today, days.observePlan(), days.observeOverrides()) { date, plan, overrides ->
        date to DayLogic.presetFor(date, plan, overrides)
    }.flatMapLatest { (date, presetId) ->
        if (presetId == null) {
            flowOf(DayUi(date, null, null, emptyList()))
        } else {
            combine(
                days.observePreset(presetId), days.observeBlocks(presetId), days.observeLinks(presetId), days.observeStates(date),
                habits, tasks, goals,
            ) { values ->
                @Suppress("UNCHECKED_CAST")
                buildDay(
                    date, presetId,
                    preset = values[0] as DayPreset?,
                    blocks = values[1] as List<DayBlock>,
                    links = values[2] as List<com.example.epeps_live.day.data.DayBlockLink>,
                    states = values[3] as List<com.example.epeps_live.day.data.DayBlockStateRow>,
                    habits = values[4] as List<HabitWithStats>,
                    tasks = values[5] as List<Task>,
                    goals = values[6] as List<com.example.epeps_live.goals.data.GoalWithProgress>,
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun buildDay(
        date: LocalDate,
        presetId: Long,
        preset: DayPreset?,
        blocks: List<DayBlock>,
        links: List<com.example.epeps_live.day.data.DayBlockLink>,
        states: List<com.example.epeps_live.day.data.DayBlockStateRow>,
        habits: List<HabitWithStats>,
        tasks: List<Task>,
        goals: List<com.example.epeps_live.goals.data.GoalWithProgress>,
    ): DayUi {
        val habitById = habits.associateBy { it.habit.id }
        val taskById = tasks.associateBy { it.id }
        val goalById = goals.associateBy { it.goal.id }
        val linksOf = links.groupBy { it.blockId }
        val stateOf = states.associate { it.blockId to BlockState.fromStored(it.state) }
        val blockUis = blocks.map { block ->
            val linkUis = linksOf[block.id].orEmpty().mapNotNull { link ->
                val label = when (link.type) {
                    DayLinkType.HABIT -> habitById[link.targetId]?.habit?.name
                    DayLinkType.TASK -> taskById[link.targetId]?.name?.ifBlank { "Task" }
                    DayLinkType.GOAL -> goalById[link.targetId]?.goal?.name?.ifBlank { "Weekly goal" }
                }
                label?.let { LinkUi(link.type, link.targetId, it) }
            }
            val habitOutcomes = linkUis.filter { it.type == DayLinkType.HABIT }.map { habitById[it.targetId]?.todayOutcome }
            // A connected goal counts as done today when it was ticked today, so a goal-only block also follows the goal.
            val goalDone = linkUis.filter { it.type == DayLinkType.GOAL }.map { goalById[it.targetId]?.progress?.doneToday == true }
            val stored = when {
                habitOutcomes.isEmpty() && goalDone.isNotEmpty() && goalDone.all { it } -> BlockState.DONE
                else -> stateOf[block.id] ?: BlockState.PENDING
            }
            DayBlockUi(block, linkUis, DayLogic.stateOf(habitOutcomes, stored))
        }
        return DayUi(date, presetId, preset?.name, blockUis)
    }

    /**
     * One tap on a block moves it forward: done, no, open. Connected habits get the same answer, a connected goal is
     * ticked for today (or un-ticked), a connected task is marked done when the block turns done (that cannot be taken back here).
     */
    fun tap(item: DayBlockUi) {
        val date = today.value
        val next = item.state.next()
        viewModelScope.launch {
            for (link in item.links) {
                when (link.type) {
                    DayLinkType.HABIT -> answerHabit(link.targetId, date, when (next) {
                        BlockState.DONE -> Outcome.SUCCESS
                        BlockState.NO -> Outcome.FAILURE
                        BlockState.PENDING -> null
                    })
                    DayLinkType.GOAL -> goalRepository.setDone(link.targetId, date, next == BlockState.DONE)
                    DayLinkType.TASK -> if (next == BlockState.DONE && item.state != BlockState.DONE) markTaskDone(link.targetId)
                }
            }
            days.setState(date, item.block.id, next.stored())
            if (next == BlockState.DONE) Feedback.taskDone(false, MessageCenter::show)
        }
    }

    /** Same side effects as answering a habit on the Habits tab: the pending notification goes and fading is brought up to date. */
    private suspend fun answerHabit(habitId: Long, date: LocalDate, outcome: Outcome?) {
        habitRepository.setOutcome(habitId, date, outcome)
        if (outcome != null && date == today.value) NotificationHelper.dismiss(getApplication(), habitId)
        habitRepository.refreshFade(habitId, today.value)?.let(reminderScheduler::schedule)
    }

    private suspend fun markTaskDone(taskId: Long) {
        TaskNotifications.dismiss(getApplication(), taskId)
        taskRepository.markDone(taskId, LocalDateTime.now())?.let(taskScheduler::schedule)
        TasksWidget().updateAll(getApplication<Application>())
    }

    // Editing layouts

    /** Weekday (1 = Monday) to the id of its layout. */
    val plan: StateFlow<Map<Int, Long>> =
        days.observePlan().map { list -> list.associate { it.weekday to it.presetId } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** Weekly goals by id and name, for the link picker. */
    val goalNames: StateFlow<List<Pair<Long, String>>> =
        goals.map { list -> list.map { it.goal.id to it.goal.name.ifBlank { "Weekly goal" } } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun preset(id: Long) = days.observePreset(id)
    fun blocksOf(presetId: Long) = days.observeBlocks(presetId)
    fun linksOf(presetId: Long) = days.observeLinks(presetId)

    fun createPreset(name: String, onCreated: (Long) -> Unit) {
        viewModelScope.launch { onCreated(days.createPreset(name)) }
    }

    fun renamePreset(id: Long, name: String) {
        viewModelScope.launch { days.renamePreset(id, name) }
    }

    fun duplicatePreset(id: Long, name: String, onCreated: (Long) -> Unit) {
        viewModelScope.launch { onCreated(days.duplicatePreset(id, name.trim().ifBlank { "Copy" })) }
    }

    fun deletePreset(id: Long) {
        viewModelScope.launch { days.deletePreset(id) }
    }

    /** [presetId] null clears the weekday. */
    fun setPlan(weekday: Int, presetId: Long?) {
        viewModelScope.launch { days.setPlan(weekday, presetId) }
    }

    fun saveBlock(block: DayBlock, links: List<Pair<DayLinkType, Long>>) {
        viewModelScope.launch { days.saveBlock(block, links) }
    }

    fun deleteBlock(id: Long) {
        viewModelScope.launch { days.deleteBlock(id) }
    }

    /** Uses another layout for today only; null goes back to the weekday's layout, 0 means no plan today. */
    fun useForToday(presetId: Long?) {
        viewModelScope.launch { days.setOverride(today.value, presetId) }
    }
}
