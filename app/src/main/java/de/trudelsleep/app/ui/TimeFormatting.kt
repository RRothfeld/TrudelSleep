package de.trudelsleep.app.ui

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimeFormatting {
    private val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.GERMAN)
    private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.GERMAN)
    private val SHORT_DAY_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, dd.MM.", Locale.GERMAN)

    fun formatClock(epochMs: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(epochMs).atZone(zoneId).format(TIME_FMT)

    fun formatDate(epochMs: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(epochMs).atZone(zoneId).format(DATE_FMT)

    fun formatRelativeDay(epochMs: Long, nowEpochMs: Long = System.currentTimeMillis(), zoneId: ZoneId = ZoneId.systemDefault()): String {
        val date = Instant.ofEpochMilli(epochMs).atZone(zoneId).toLocalDate()
        val today = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId).toLocalDate()
        return when (date) {
            today -> "Heute"
            today.minusDays(1) -> "Gestern"
            else -> date.format(SHORT_DAY_FMT)
        }
    }

    fun formatTimerHHMM(elapsedMs: Long): String {
        val totalMinutes = (elapsedMs / 60_000L).coerceAtLeast(0L)
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return String.format(Locale.GERMAN, "%02d:%02d", hours, minutes)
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

    fun formatDurationLong(totalMinutes: Int): String {
        val safe = totalMinutes.coerceAtLeast(0)
        val hours = safe / 60
        val minutes = safe % 60
        return when {
            hours > 0 && minutes > 0 -> "$hours Std. $minutes Min."
            hours > 0 -> "$hours Std."
            else -> "$minutes Min."
        }
    }

    fun formatDecimalHours(totalMinutes: Int): String {
        val hours = totalMinutes / 60.0
        return String.format(Locale.GERMAN, "%.1fh", hours)
    }

    fun isSameDate(epochMsA: Long, epochMsB: Long, zoneId: ZoneId = ZoneId.systemDefault()): Boolean {
        val a: LocalDate = Instant.ofEpochMilli(epochMsA).atZone(zoneId).toLocalDate()
        val b: LocalDate = Instant.ofEpochMilli(epochMsB).atZone(zoneId).toLocalDate()
        return a == b
    }
}
