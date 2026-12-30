package de.trudelsleep.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import de.trudelsleep.app.TrudelSleepApp
import de.trudelsleep.app.domain.model.SleepKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SleepReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val childId = intent.getLongExtra(EXTRA_CHILD_ID, -1L)
        val childName = intent.getStringExtra(EXTRA_CHILD_NAME) ?: return
        val predictedStartMs = intent.getLongExtra(EXTRA_PREDICTED_START_MS, -1L)
        val estimatedDurationMin = intent.getIntExtra(EXTRA_ESTIMATED_DURATION_MIN, 45)
        val kind = intent.getStringExtra(EXTRA_SLEEP_KIND)?.let {
            runCatching { SleepKind.valueOf(it) }.getOrDefault(SleepKind.NAP)
        } ?: SleepKind.NAP

        if (childId <= 0L || predictedStartMs <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as TrudelSleepApp
                val settings = app.settingsRepository.getSettings()
                if (!settings.reminderEnabled) return@launch
                if (kind == SleepKind.NIGHT && !settings.bedtimeReminderEnabled) return@launch

                val ongoing = app.database.dao().getOngoingSession(childId)
                if (ongoing != null) return@launch

                SleepReminderNotification.show(
                    context = context,
                    childId = childId,
                    childName = childName,
                    predictedStartEpochMs = predictedStartMs,
                    estimatedDurationMinutes = estimatedDurationMin,
                    kind = kind,
                    language = settings.appLanguage
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_CHILD_ID = "extra_child_id"
        const val EXTRA_CHILD_NAME = "extra_child_name"
        const val EXTRA_PREDICTED_START_MS = "extra_predicted_start_ms"
        const val EXTRA_ESTIMATED_DURATION_MIN = "extra_estimated_duration_min"
        const val EXTRA_SLEEP_KIND = "extra_sleep_kind"
    }
}
