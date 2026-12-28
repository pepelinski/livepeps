package com.example.epeps_live.day.ui

import android.app.Application
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.data.Today
import com.example.epeps_live.day.data.DayBlock
import com.example.epeps_live.day.data.DayBlockLink
import com.example.epeps_live.day.data.DayBlockStateRow
import com.example.epeps_live.day.data.DayLinkType
import com.example.epeps_live.day.data.DayPhase
import com.example.epeps_live.day.data.DayPhaseAddon
import com.example.epeps_live.day.data.DayPhasePlan
import com.example.epeps_live.day.data.DayPreset
import com.example.epeps_live.day.data.DayRepository
import com.example.epeps_live.day.domain.BlockState
import com.example.epeps_live.day.domain.DayLogic
import com.example.epeps_live.feedback.Feedback
import com.example.epeps_live.feedback.MessageCenter
import com.example.epeps_live.goals.data.GoalRepository
import com.example.epeps_live.goals.data.GoalWithProgress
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** A habit, task or goal a block is connected to, with its name for display. */
data class LinkUi(val type: DayLinkType, val targetId: Long, val label: String)

/** One block of the day with its answer. */
data class DayBlockUi(val block: DayBlock, val links: List<LinkUi>, val state: BlockState)

/**
 * The chosen day as planned: [title] names the layouts it is made of ("Weekday + Sport"; null when nothing is planned),
 * [phaseName] the phase in force, and [blocks] are the blocks of all those layouts in time order. [baseId] is the base layout.
 */
data class DayUi(
    val date: LocalDate,
    val title: String?,
    val phaseName: String?,
    val baseId: Long?,
    val blocks: List<DayBlockUi>,
)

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

    /** Habits with their answers by date; the Day view reads them through the habit repository. */
    val habits: StateFlow<List<HabitWithStats>> =
        habitRepository.observe(today).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val tasks: StateFlow<List<Task>> =
        taskRepository.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val goals = goalRepository.observeAll(today)

    // The chosen day: today plus an offset that swiping changes. A new midnight keeps the offset, so "today" stays today.

    private val offset = MutableStateFlow(0)
    val dayOffset: StateFlow<Int> = offset

    val viewDate: StateFlow<LocalDate> =
        combine(today, offset) { t, o -> t.plusDays(o.toLong()) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, today.value)

    fun shiftDay(delta: Int) {
        offset.value = (offset.value + delta).coerceIn(-MAX_DAYS_AWAY, MAX_DAYS_AWAY)
    }

    fun goToToday() {
        offset.value = 0
    }

    val phases: StateFlow<List<DayPhase>> =
        days.observePhases().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val phasePlan: StateFlow<List<DayPhasePlan>> =
        days.observePhasePlan().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val phaseAddons: StateFlow<List<DayPhaseAddon>> =
        days.observePhaseAddons().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Null until the database has answered. */
    val day: StateFlow<DayUi?> = combine(viewDate, phases, phasePlan, phaseAddons, days.observeOverrides()) { date, ph, plan, addons, overrides ->
        date to DayLogic.plannedFor(date, ph, plan, addons, overrides)
    }.distinctUntilChanged().flatMapLatest { (date, planned) ->
        val ids = planned.presetIds
        if (ids.isEmpty()) {
            flowOf(DayUi(date, null, planned.phase?.name, null, emptyList()))
        } else {
            combine(
                days.observeBlocksOf(ids), days.observeLinksOf(ids), days.observeStates(date),
                habits, tasks, goals, presets,
            ) { values ->
                @Suppress("UNCHECKED_CAST")
                buildDay(
                    date, planned.phase?.name, planned.baseId, ids,
                    blocks = values[0] as List<DayBlock>,
                    links = values[1] as List<DayBlockLink>,
                    states = values[2] as List<DayBlockStateRow>,
                    habits = values[3] as List<HabitWithStats>,
                    tasks = values[4] as List<Task>,
                    goals = values[5] as List<GoalWithProgress>,
                    presets = values[6] as List<DayPreset>,
                )
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun buildDay(
        date: LocalDate,
        phaseName: String?,
        baseId: Long?,
        presetIds: List<Long>,
        blocks: List<DayBlock>,
        links: List<DayBlockLink>,
        states: List<DayBlockStateRow>,
        habits: List<HabitWithStats>,
        tasks: List<Task>,
        goals: List<GoalWithProgress>,
        presets: List<DayPreset>,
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
            val habitOutcomes = linkUis.filter { it.type == DayLinkType.HABIT }.map { habitById[it.targetId]?.outcomes?.get(date) }
            // A connected goal counts as done on the day it was ticked, so a goal-only block also follows the goal.
            val goalDone = linkUis.filter { it.type == DayLinkType.GOAL }.map { date in (goalById[it.targetId]?.dates.orEmpty()) }
            val stored = when {
                habitOutcomes.isEmpty() && goalDone.isNotEmpty() && goalDone.all { it } -> BlockState.DONE
                else -> stateOf[block.id] ?: BlockState.PENDING
            }
            DayBlockUi(block, linkUis, DayLogic.stateOf(habitOutcomes, stored))
        }
        val names = presetIds.mapNotNull { id -> presets.firstOrNull { it.id == id }?.name }
        return DayUi(date, names.joinToString(" + ").ifBlank { null }, phaseName, baseId, blockUis)
    }

    /**
     * One tap on a block moves it forward: done, no, open. Connected habits get the same answer, a connected goal is
     * ticked for that day (or un-ticked), a connected task is marked done when the block turns done (that cannot be taken
     * back here). Days ahead cannot be answered yet.
     */
    fun tap(item: DayBlockUi) {
        val date = viewDate.value
        if (date.isAfter(today.value)) return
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
                    DayLinkType.TASK -> if (next == BlockState.DONE && item.state != BlockState.DONE) markTaskDone(link.targetId, date)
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

    private suspend fun markTaskDone(taskId: Long, date: LocalDate) {
        val now = LocalDateTime.now()
        TaskNotifications.dismiss(getApplication(), taskId)
        val doneAt = if (date == now.toLocalDate()) now else LocalDateTime.of(date, LocalTime.now())
        taskRepository.markDone(taskId, doneAt)?.let(taskScheduler::schedule)
        TasksWidget().updateAll(getApplication<Application>())
    }

    /** Uses another base layout for the chosen day only; null goes back to the plan, 0 means no plan that day. */
    fun useForChosenDay(presetId: Long?) {
        val date = viewDate.value
        viewModelScope.launch { days.setOverride(date, presetId) }
    }

    // Editing layouts and phases

    /** Weekly goals by id and name, for the link picker. */
    val goalNames: StateFlow<List<Pair<Long, String>>> =
        goals.map { list -> list.map { it.goal.id to it.goal.name.ifBlank { "Weekly goal" } } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun preset(id: Long) = days.observePreset(id)
    fun blocksOf(presetId: Long) = days.observeBlocks(presetId)
    fun linksOf(presetId: Long) = days.observeLinks(presetId)
    fun phase(id: Long) = days.observePhase(id)

    fun createPreset(name: String, isAddon: Boolean, onCreated: (Long) -> Unit) {
        viewModelScope.launch { onCreated(days.createPreset(name, isAddon)) }
    }

    fun renamePreset(id: Long, name: String) {
        viewModelScope.launch { days.renamePreset(id, name) }
    }

    fun setPresetAddon(id: Long, isAddon: Boolean) {
        viewModelScope.launch { days.setAddon(id, isAddon) }
    }

    fun duplicatePreset(id: Long, name: String, onCreated: (Long) -> Unit) {
        viewModelScope.launch { onCreated(days.duplicatePreset(id, name.trim().ifBlank { "Copy" })) }
    }

    fun deletePreset(id: Long) {
        viewModelScope.launch { days.deletePreset(id) }
    }

    fun saveBlock(block: DayBlock, links: List<Pair<DayLinkType, Long>>) {
        viewModelScope.launch { days.saveBlock(block, links) }
    }

    fun deleteBlock(id: Long) {
        viewModelScope.launch { days.deleteBlock(id) }
    }

    fun createPhase(name: String, onCreated: (Long) -> Unit) {
        viewModelScope.launch { onCreated(days.createPhase(name)) }
    }

    fun updatePhase(phase: DayPhase) {
        viewModelScope.launch { days.updatePhase(phase) }
    }

    fun deletePhase(id: Long) {
        viewModelScope.launch { days.deletePhase(id) }
    }

    fun duplicatePhase(id: Long, name: String, onCreated: (Long) -> Unit) {
        viewModelScope.launch { onCreated(days.duplicatePhase(id, name.trim().ifBlank { "Copy" })) }
    }

    /** The base layout of a phase's weekday; null clears it. */
    fun setPlan(phaseId: Long, weekday: Int, presetId: Long?) {
        viewModelScope.launch { days.setPlan(phaseId, weekday, presetId) }
    }

    fun setPhaseAddon(phaseId: Long, weekday: Int, presetId: Long, on: Boolean) {
        viewModelScope.launch { days.setAddon(phaseId, weekday, presetId, on) }
    }

    private companion object {
        /** How far swiping goes in either direction. */
        const val MAX_DAYS_AWAY = 365
    }
}
