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
import de.trudelsleep.app.domain.model.SleepKind
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object SleepReminderNotification {

    const val CHANNEL_ID = "trudelsleep_reminders"
    private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Schlaf-Erinnerungen",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Erinnert vor dem voraussichtlichen nächsten Schläfchen."
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun show(
        context: Context,
        childId: Long,
        childName: String,
        predictedStartEpochMs: Long,
        estimatedDurationMinutes: Int,
        kind: SleepKind
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureChannel(context)

        val predictedTimeText = Instant.ofEpochMilli(predictedStartEpochMs)
            .atZone(ZoneId.systemDefault())
            .format(TIME_FORMATTER)
        val durationText = formatDurationGerman(estimatedDurationMinutes)

        val title = if (kind == SleepKind.NIGHT) {
            "Bettgehzeit für $childName"
        } else {
            "$childName wird bald müde"
        }

        val body = if (kind == SleepKind.NIGHT) {
            "Geschätzter Nachtschlaf gegen $predictedTimeText Uhr (ca. $durationText)."
        } else {
            "Geschätztes Schläfchen gegen $predictedTimeText Uhr (ca. $durationText)."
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

    private fun formatDurationGerman(totalMinutes: Int): String {
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        return when {
            hours > 0 && mins > 0 -> "${hours} Std. ${mins} Min."
            hours > 0 -> "${hours} Std."
            else -> "${mins} Min."
        }
    }
}
