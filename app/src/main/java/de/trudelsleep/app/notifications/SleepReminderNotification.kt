package de.trudelsleep.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import de.trudelsleep.app.MainActivity
import de.trudelsleep.app.R
import de.trudelsleep.app.data.prefs.AppLanguage
import de.trudelsleep.app.data.prefs.LocaleHelper
import de.trudelsleep.app.domain.model.SleepKind
import de.trudelsleep.app.ui.TimeFormatting

object SleepReminderNotification {

    const val CHANNEL_ID = "trudelsleep_reminders"

    fun ensureChannel(context: Context, language: AppLanguage = AppLanguage.SYSTEM) {
        val localized = LocaleHelper.localizedContext(context, language)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            localized.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = localized.getString(R.string.notification_channel_desc)
        }
        manager.createNotificationChannel(channel)
    }

    fun show(
        context: Context,
        childId: Long,
        childName: String,
        predictedStartEpochMs: Long,
        estimatedDurationMinutes: Int,
        kind: SleepKind,
        language: AppLanguage = AppLanguage.SYSTEM
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val localized = LocaleHelper.localizedContext(context, language)
        val locale = LocaleHelper.resolveLocale(language)
        ensureChannel(context, language)

        val predictedTimeText = TimeFormatting.formatClock(
            epochMs = predictedStartEpochMs,
            context = localized,
            locale = locale
        )
        val durationText = TimeFormatting.formatDurationLong(estimatedDurationMinutes, localized)

        val title = if (kind == SleepKind.NIGHT) {
            localized.getString(R.string.notification_title_night, childName)
        } else {
            localized.getString(R.string.notification_title_nap, childName)
        }

        val body = if (kind == SleepKind.NIGHT) {
            localized.getString(R.string.notification_body_night, predictedTimeText, durationText)
        } else {
            localized.getString(R.string.notification_body_nap, predictedTimeText, durationText)
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_CHILD_ID, childId)
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            childId.toInt(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_sleep_moon)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        NotificationManagerCompat.from(context).notify(notificationIdFor(childId), notification)
    }

    fun notificationIdFor(childId: Long): Int = 4100 + childId.toInt()
}
