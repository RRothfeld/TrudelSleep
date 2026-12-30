package de.trudelsleep.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import de.trudelsleep.app.data.db.ChildEntity
import de.trudelsleep.app.data.db.SleepSessionEntity
import de.trudelsleep.app.data.prefs.AppSettings
import de.trudelsleep.app.domain.model.SleepKind
import de.trudelsleep.app.domain.model.SleepPrediction
import de.trudelsleep.app.domain.prediction.SleepPredictor

class ReminderScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun rescheduleForChild(
        child: ChildEntity,
        sessions: List<SleepSessionEntity>,
        settings: AppSettings,
        nowEpochMs: Long = System.currentTimeMillis()
    ) {
        cancelForChild(child.id)

        if (!settings.reminderEnabled) return
        val hasOngoing = sessions.any { it.endEpochMs == null }
        if (hasOngoing) return

        val prediction = SleepPredictor.predict(sessions, nowEpochMs) as? SleepPrediction.Ready ?: return

        if (prediction.kind == SleepKind.NIGHT && !settings.bedtimeReminderEnabled) {
            return
        }

        val triggerAtMs = prediction.nextSleepStartEpochMs - settings.reminderLeadMinutes * 60_000L
        if (triggerAtMs <= nowEpochMs + 15_000L) {
            return
        }

        val pendingIntent = buildPendingIntent(
            childId = child.id,
            childName = child.name,
            predictedStartMs = prediction.nextSleepStartEpochMs,
            estimatedDurationMin = prediction.estimatedDurationMinutes,
            kind = prediction.kind
        )

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        runCatching {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMs,
                    pendingIntent
                )
            }
        }
    }

    fun cancelForChild(childId: Long) {
        val intent = Intent(context, SleepReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCodeFor(childId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun buildPendingIntent(
        childId: Long,
        childName: String,
        predictedStartMs: Long,
        estimatedDurationMin: Int,
        kind: SleepKind
    ): PendingIntent {
        val intent = Intent(context, SleepReminderReceiver::class.java).apply {
            putExtra(SleepReminderReceiver.EXTRA_CHILD_ID, childId)
            putExtra(SleepReminderReceiver.EXTRA_CHILD_NAME, childName)
            putExtra(SleepReminderReceiver.EXTRA_PREDICTED_START_MS, predictedStartMs)
            putExtra(SleepReminderReceiver.EXTRA_ESTIMATED_DURATION_MIN, estimatedDurationMin)
            putExtra(SleepReminderReceiver.EXTRA_SLEEP_KIND, kind.name)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeFor(childId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun requestCodeFor(childId: Long): Int = 7000 + childId.toInt()
}
