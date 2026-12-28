package com.example.epeps_live.tasks.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.ButtonDefaults
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.epeps_live.MainActivity
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.feedback.Feedback
import com.example.epeps_live.tasks.data.TaskRepository
import com.example.epeps_live.tasks.domain.TaskSchedule
import com.example.epeps_live.tasks.domain.Urgency
import com.example.epeps_live.tasks.reminders.TaskNotifications
import com.example.epeps_live.tasks.reminders.TaskReminderScheduler
import com.example.epeps_live.tasks.ui.UrgencyPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime

private val TaskIdKey = ActionParameters.Key<Long>("task_id")

/**
 * The tasks widget: the most urgent recurring tasks that are switched on for the widget, soonest due first, each
 * with how soon it is due (in hours under 72 hours) and a Done button that works without opening the app. Tapping
 * a row opens the Tasks tab. It reads the database itself, so it needs no running app, and is refreshed whenever a
 * task changes, at midnight, and every half hour. Colours come from the system's Material 3 theme, the same as the app.
 */
class TasksWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext
        val tasks = withContext(Dispatchers.IO) { TaskRepository(AppDatabase.get(app).taskDao()).getAll() }
        val content = WidgetRows.build(tasks, LocalDateTime.now())
        provideContent { GlanceTheme { WidgetBody(content) } }
    }
}

class TasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TasksWidget()
}

/** The Done button: marks the task done now, moves its reminders, and redraws the widget. */
class CompleteTaskAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val taskId = parameters[TaskIdKey] ?: return
        val app = context.applicationContext
        val repository = TaskRepository(AppDatabase.get(app).taskDao())
        val wasOverdue = repository.get(taskId)?.let { TaskSchedule.dueAt(it).isBefore(LocalDateTime.now()) } ?: false
        TaskNotifications.dismiss(app, taskId)
        Feedback.load(app)
        Feedback.taskDone(wasOverdue, Feedback.toastSink(app))
        repository.markDone(taskId, LocalDateTime.now())?.let { TaskReminderScheduler(app).schedule(it) }
        TasksWidget().updateAll(app)
    }
}

@Composable
private fun WidgetBody(content: WidgetContent) {
    val context = LocalContext.current
    val colors = GlanceTheme.colors
    val openTasks = actionStartActivity(
        Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_DESTINATION, "tasks")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
    )

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(colors.widgetBackground)
            .cornerRadius(android.R.dimen.system_app_widget_background_radius)
            .padding(12.dp),
    ) {
        if (content.rows.isEmpty()) {
            Text(
                "Nothing to show. Tap to open your tasks.",
                modifier = GlanceModifier.clickable(openTasks),
                style = TextStyle(color = colors.onSurfaceVariant, fontSize = 13.sp),
            )
            return@Column
        }

        content.rows.forEach { row ->
            val stateColor = when (row.urgency) {
                Urgency.OVERDUE -> colors.error
                Urgency.SOON -> ColorProvider(day = UrgencyPalette.amberLight, night = UrgencyPalette.amberDark)
                Urgency.LATER -> ColorProvider(day = UrgencyPalette.greenLight, night = UrgencyPalette.greenDark)
            }
            // A task with a personal colour gets a soft tint behind its row, like its card in the app.
            val tint = com.example.epeps_live.ui.ColorPalette.color(row.colorIndex)?.copy(alpha = 0.28f)
            Row(
                modifier = GlanceModifier.fillMaxWidth().padding(vertical = 3.dp)
                    .let { if (tint != null) it.background(tint).cornerRadius(10.dp) else it },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // The coloured bar: the state of the task at a glance.
                Box(modifier = GlanceModifier.width(5.dp).height(34.dp).background(stateColor).cornerRadius(3.dp)) {}
                Spacer(GlanceModifier.width(10.dp))
                Column(modifier = GlanceModifier.defaultWeight().clickable(openTasks)) {
                    Text(
                        row.name,
                        maxLines = 1,
                        style = TextStyle(color = colors.onSurface, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                    )
                    Text(
                        row.status,
                        maxLines = 1,
                        style = TextStyle(color = stateColor, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    )
                }
                Button(
                    text = "Done",
                    onClick = actionRunCallback<CompleteTaskAction>(actionParametersOf(TaskIdKey to row.taskId)),
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = colors.secondaryContainer,
                        contentColor = colors.onSecondaryContainer,
                    ),
                )
            }
        }
        if (content.more > 0) {
            Text(
                "+${content.more} more",
                modifier = GlanceModifier.clickable(openTasks),
                style = TextStyle(color = colors.onSurfaceVariant, fontSize = 12.sp),
            )
        }
    }
}

