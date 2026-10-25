package com.example.epeps_live.timer.service

import android.app.Notification
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import com.example.epeps_live.timer.domain.Phase
import com.example.epeps_live.timer.domain.PhaseKind
import com.example.epeps_live.timer.domain.TimerEngine
import com.example.epeps_live.timer.domain.TimerEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Runs the timer as a foreground service so it keeps counting, beeping and vibrating while the screen
 * is locked or another app is in front. It holds the CPU awake only while the timer is actually running.
 * All work happens on the main thread, so the engine needs no locking.
 */
class TimerService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var engine: TimerEngine? = null
    private var alerts: AlertPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var name = ""
    private var loop: Job? = null
    private var lastNotified: TimerUiState? = null
    private var kind = com.example.epeps_live.workouts.data.WorkoutKind.TIMER
    private var logged = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> start()
            ACTION_PAUSE -> {
                engine?.paused = true
                setAwake(false)
                publish()
            }
            ACTION_RESUME -> {
                engine?.paused = false
                setAwake(true)
                publish()
            }
            ACTION_SKIP -> engine?.let {
                handle(it.skip())
                publish()
                if (it.finished) finish()
            }
            ACTION_STOP -> stop()
            else -> if (engine == null) stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun start() {
        val prepared = TimerSession.prepared
        TimerSession.prepared = null
        if (prepared == null) {
            // startForegroundService() promises a foreground notification; keep that promise, then leave.
            val placeholder = TimerNotifications.build(this, idleState())
            startForegroundCompat(placeholder)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }

        loop?.cancel()
        alerts?.release()
        name = prepared.name
        kind = prepared.kind
        logged = false
        val newEngine = TimerEngine(prepared.plan)
        engine = newEngine
        alerts = AlertPlayer(this, prepared.sound, prepared.vibration)
        lastNotified = null

        startForegroundCompat(TimerNotifications.build(this, stateOf(newEngine)))
        setAwake(true)
        handle(newEngine.begin())
        publish()

        loop = scope.launch {
            var last = SystemClock.elapsedRealtime()
            while (isActive) {
                delay(TICK_MS)
                val now = SystemClock.elapsedRealtime()
                val running = engine ?: break
                handle(running.tick(now - last))
                last = now
                publish()
                if (running.finished) {
                    finish()
                    break
                }
            }
        }
    }

    private fun finish() {
        loop?.cancel()
        logFinished()
        setAwake(false)
        // Leave a dismissible "complete" notification behind; the run screen shows the result too.
        stopForeground(STOP_FOREGROUND_DETACH)
        stopSelf()
    }

    /** Records a workout that ran to its end (not one that was stopped), once. */
    private fun logFinished() {
        val finished = engine ?: return
        if (logged) return
        logged = true
        val workoutName = name
        val workoutKind = kind
        val seconds = finished.plan.sumOf { it.seconds }
        val app = applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            com.example.epeps_live.workouts.data.WorkoutRepository(com.example.epeps_live.data.AppDatabase.get(app).workoutDao())
                .log(workoutKind, workoutName, seconds)
        }
    }

    private fun stop() {
        loop?.cancel()
        engine = null
        setAwake(false)
        TimerSession.publish(null)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun handle(events: List<TimerEvent>) {
        for (event in events) {
            when (event) {
                is TimerEvent.PhaseStarted -> alerts?.phaseStart(event.phase.kind)
                is TimerEvent.Countdown -> alerts?.countdown()
                TimerEvent.Finished -> alerts?.finished()
            }
        }
    }

    private fun publish() {
        val current = engine ?: return
        val state = stateOf(current)
        TimerSession.publish(state)
        if (state != lastNotified) {
            lastNotified = state
            getSystemService(NotificationManager::class.java)
                .notify(TimerNotifications.NOTIFICATION_ID, TimerNotifications.build(this, state))
        }
    }

    private fun stateOf(engine: TimerEngine) = TimerUiState(
        name = name,
        phase = engine.phase,
        phaseIndex = engine.phaseIndex,
        phaseCount = engine.plan.size,
        remainingSeconds = engine.remainingSeconds,
        paused = engine.paused,
        finished = engine.finished,
        next = engine.plan.getOrNull(engine.phaseIndex + 1),
    )

    private fun idleState() = TimerUiState(
        name = "Timer",
        phase = Phase(PhaseKind.WORK, 0, 0, 0),
        phaseIndex = 0, phaseCount = 0, remainingSeconds = 0, paused = false, finished = true, next = null,
    )

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(
                TimerNotifications.NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(TimerNotifications.NOTIFICATION_ID, notification)
        }
    }

    /** Holds the CPU awake while counting so beeps are not late with the screen off; never longer than 3 hours. */
    private fun setAwake(awake: Boolean) {
        val lock = wakeLock ?: getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "epeps_live:timer")
            .also { it.setReferenceCounted(false); wakeLock = it }
        if (awake && !lock.isHeld) lock.acquire(MAX_AWAKE_MS)
        if (!awake && lock.isHeld) lock.release()
    }

    override fun onDestroy() {
        scope.cancel()
        setAwake(false)
        alerts?.release()
        alerts = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.epeps_live.timer.START"
        const val ACTION_PAUSE = "com.example.epeps_live.timer.PAUSE"
        const val ACTION_RESUME = "com.example.epeps_live.timer.RESUME"
        const val ACTION_SKIP = "com.example.epeps_live.timer.SKIP"
        const val ACTION_STOP = "com.example.epeps_live.timer.STOP"
        private const val TICK_MS = 100L
        private const val MAX_AWAKE_MS = 3L * 60 * 60 * 1000

        fun intent(context: Context, action: String): Intent =
            Intent(context, TimerService::class.java).setAction(action)
    }
}

