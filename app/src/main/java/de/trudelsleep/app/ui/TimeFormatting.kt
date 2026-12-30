package de.trudelsleep.app.ui

import android.content.Context
import android.text.format.DateFormat
import de.trudelsleep.app.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

object TimeFormatting {

    fun formatClock(
        epochMs: Long,
        context: Context? = null,
        zoneId: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): String {
        val use24Hour = context?.let { DateFormat.is24HourFormat(it) } ?: true
        val pattern = if (use24Hour) "HH:mm" else "h:mm a"
        val formatter = DateTimeFormatter.ofPattern(pattern, locale)
        return Instant.ofEpochMilli(epochMs).atZone(zoneId).format(formatter)
    }

    fun formatDate(
        epochMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): String {
        val formatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        return Instant.ofEpochMilli(epochMs).atZone(zoneId).format(formatter)
    }

    fun formatRelativeDay(
        epochMs: Long,
        context: Context,
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): String {
        val date = Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate()
        val today = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId).toLocalDate()
        return when (date) {
            today -> context.getString(R.string.day_today)
            today.minusDays(1) -> context.getString(R.string.day_yesterday)
            else -> date.format(DateTimeFormatter.ofPattern("EEE, dd.MM.", locale))
        }
    }

    fun formatTimerHHMM(elapsedMs: Long, locale: Locale = Locale.getDefault()): String {
        val totalMinutes = (elapsedMs / 60_000L).coerceAtLeast(0L)
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return String.format(locale, "%02d:%02d", hours, minutes)
    }

    fun formatDurationCompact(totalMinutes: Int): String {
        val safe = totalMinutes.coerceAtLeast(0)
        val hours = safe / 60
        val minutes = safe % 60
        return when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            else -> "${minutes}m"
        }
    }

    fun formatDurationLong(totalMinutes: Int, context: Context): String {
        val safe = totalMinutes.coerceAtLeast(0)
        val hours = safe / 60
        val minutes = safe % 60
        return when {
            hours > 0 && minutes > 0 -> context.getString(R.string.duration_hours_minutes_long, hours, minutes)
            hours > 0 -> context.getString(R.string.duration_hours_long, hours)
            else -> context.getString(R.string.duration_minutes_long, minutes)
        }
    }

    fun formatDecimalHours(totalMinutes: Int, locale: Locale = Locale.getDefault()): String {
        val hours = totalMinutes / 60.0
        return String.format(locale, "%.1fh", hours)
    }

    fun isSameDate(epochMsA: Long, epochMsB: Long, zoneId: ZoneId = ZoneId.systemDefault()): Boolean {
        val a: LocalDate = Instant.ofEpochMilli(epochMsA).atZone(zoneId).toLocalDate()
        val b: LocalDate = Instant.ofEpochMilli(epochMsB).atZone(zoneId).toLocalDate()
        return a == b
    }
}
