package com.example.epeps_live.feedback

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.random.Random

/** One message in the bar. [id] changes with every message so the bar can restart its timer. */
data class Message(val id: Long, val text: String)

/**
 * Where messages go. Inside the app they appear in the message bar at the bottom of the screen ([show]); when the app
 * is not open (an answer from a notification button, the Done button on the widget) the system shows them as a short
 * pop-up instead ([toast]).
 */
object MessageCenter {
    private val current = MutableStateFlow<Message?>(null)
    val message: StateFlow<Message?> = current
    private var counter = 0L

    fun show(text: String) {
        current.value = Message(++counter, text)
    }

    /** Called by the bar when the message has been visible long enough. Ignored if a newer message replaced it. */
    fun dismiss(id: Long) {
        if (current.value?.id == id) current.value = null
    }

    fun toast(context: Context, text: String) {
        val app = context.applicationContext
        Handler(Looper.getMainLooper()).post { Toast.makeText(app, text, Toast.LENGTH_LONG).show() }
    }
}

/**
 * Connects the answers and completions in the app to the messages. Each call decides, with the rules in
 * [Encouragement], whether to say something, and hands the text to [sink] ([MessageCenter.show] in the app, a toast
 * elsewhere). It remembers the last line so the same one does not come twice in a row.
 */
object Feedback {
    private var last: String? = null

    /** How often and what to say: the settings, as last loaded or changed. Built-in defaults until then. */
    @Volatile
    var pools: MessagePools = MessagePools()
        private set

    @Volatile
    private var loaded = false

    /** Called by the settings screens whenever the owner changes the messages. */
    fun use(newPools: MessagePools) {
        pools = newPools
        loaded = true
    }

    /**
     * Makes sure the settings are loaded; cheap after the first time. The app calls it at start and every place that can
     * speak without the app on screen (notification buttons, the widget) calls it first.
     */
    suspend fun load(context: Context) {
        if (loaded) return
        val repository = com.example.epeps_live.settings.data.SettingsRepository(com.example.epeps_live.data.AppDatabase.get(context).settingsDao())
        use(repository.loadPools())
    }

    private fun emit(text: String?, sink: (String) -> Unit) {
        if (text == null) return
        last = text
        sink(text)
    }

    /** [streak]: for yes the streak including this answer, for no the streak it just ended; null when unknown. */
    fun habitAnswered(yes: Boolean, streak: Int?, sink: (String) -> Unit, random: Random = Random.Default) {
        emit(if (yes) Encouragement.habitYes(streak, random, last, pools) else Encouragement.habitNo(streak, random, last, pools), sink)
    }

    fun taskDone(wasOverdue: Boolean, sink: (String) -> Unit, random: Random = Random.Default) {
        emit(Encouragement.taskDone(wasOverdue, random, last, pools), sink)
    }

    fun overdueNudge(name: String, status: String, sink: (String) -> Unit, random: Random = Random.Default) {
        emit(Encouragement.overdueNudge(name, status, random, last, pools), sink)
    }

    /** Messages from places where the app is not on screen. */
    fun toastSink(context: Context): (String) -> Unit = { MessageCenter.toast(context, it) }
}
