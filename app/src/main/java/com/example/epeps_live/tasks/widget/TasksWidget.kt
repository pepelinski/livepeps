package com.example.epeps_live.tasks.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.epeps_live.MainActivity
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.tasks.data.TaskRepository
import com.example.epeps_live.tasks.domain.Urgency
import com.example.epeps_live.tasks.reminders.TaskNotifications
import com.example.epeps_live.tasks.reminders.TaskReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime

private val TaskIdKey = ActionParameters.Key<Long>("task_id")

private val background = ColorProvider(day = Color(0xFFFFFBFE), night = Color(0xFF1C1B1F))
private val textColor = ColorProvider(day = Color(0xFF1C1B1F), night = Color(0xFFE6E1E5))
private val subtleColor = ColorProvider(day = Color(0xFF49454F), night = Color(0xFFCAC4D0))
private val overdueColor = ColorProvider(day = Color(0xFFB3261E), night = Color(0xFFF2B8B5))
private val todayColor = ColorProvider(day = Color(0xFF6750A4), night = Color(0xFFD0BCFF))

/**
 * The tasks widget: the most urgent recurring tasks, soonest due first, each with its due text and a Done button
 * that works without opening the app. Tapping a row opens the Tasks tab. It reads the database itself, so it
 * needs no running app, and is refreshed whenever a task changes, at midnight, and every half hour.
 */
class TasksWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext
        val tasks = withContext(Dispatchers.IO) { TaskRepository(AppDatabase.get(app).taskDao()).getAll() }
        val content = WidgetRows.build(tasks, LocalDateTime.now())
        provideContent { WidgetBody(content) }
    }
}

class TasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TasksWidget()
}

/** The Done button: marks the task done today, moves its reminders, and redraws the widget. */
class CompleteTaskAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val taskId = parameters[TaskIdKey] ?: return
        val app = context.applicationContext
        TaskNotifications.dismiss(app, taskId)
        TaskRepository(AppDatabase.get(app).taskDao()).markDone(taskId, LocalDateTime.now())
            ?.let { TaskReminderScheduler(app).schedule(it) }
        TasksWidget().updateAll(app)
    }
}

@Composable
private fun WidgetBody(content: WidgetContent) {
    val context = LocalContext.current
    val openTasks = actionStartActivity(
        Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_DESTINATION, "tasks")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
    )

    Column(
        modifier = GlanceModifier.fillMaxSize().background(background).cornerRadius(20.dp).padding(12.dp),
    ) {
        Text(
            "Tasks",
            modifier = GlanceModifier.clickable(openTasks),
            style = TextStyle(color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold),
        )
        Spacer(GlanceModifier.height(6.dp))

        if (content.rows.isEmpty()) {
            Text(
                "No recurring tasks yet. Tap to add one.",
                modifier = GlanceModifier.clickable(openTasks),
                style = TextStyle(color = subtleColor, fontSize = 13.sp),
            )
            return@Column
        }

        content.rows.forEach { row ->
            Row(modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = GlanceModifier.defaultWeight().clickable(openTasks)) {
                    Text(row.name, maxLines = 1, style = TextStyle(color = textColor, fontSize = 14.sp, fontWeight = FontWeight.Medium))
                    Text(
                        row.status,
                        maxLines = 1,
                        style = TextStyle(
                            color = when (row.urgency) {
                                Urgency.OVERDUE -> overdueColor
                                Urgency.TODAY -> todayColor
                                else -> subtleColor
                            },
                            fontSize = 12.sp,
                        ),
                    )
                }
                Button(
                    text = "Done",
                    onClick = actionRunCallback<CompleteTaskAction>(actionParametersOf(TaskIdKey to row.taskId)),
                )
            }
        }
        if (content.more > 0) {
            Text("+${content.more} more", modifier = GlanceModifier.clickable(openTasks), style = TextStyle(color = subtleColor, fontSize = 12.sp))
        }
    }
}
