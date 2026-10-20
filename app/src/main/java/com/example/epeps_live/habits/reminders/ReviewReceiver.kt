package com.example.epeps_live.habits.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.epeps_live.data.AppDatabase
import com.example.epeps_live.habits.data.HabitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

/** The review alarm fired: prompt the user if anything is open, then schedule the next review. */
class ReviewReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REVIEW) return
        val app = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = HabitRepository(AppDatabase.get(app).habitDao())
                val settings = repository.getReviewSettings()
                if (!settings.enabled) return@launch
                val today = LocalDate.now()
                val open = repository.countOpenDays(today, settings.intervalDays)
                if (open > 0) NotificationHelper.showReview(app, open)
                // Count the next review from today whether or not there was anything to show.
                val updated = settings.copy(lastReviewDate = today)
                repository.saveReviewSettings(updated)
                ReviewScheduler(app).schedule(updated)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REVIEW = "com.example.epeps_live.REVIEW"
    }
}
