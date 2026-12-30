package de.trudelsleep.app.domain.timeline

import de.trudelsleep.app.data.db.SleepSessionEntity
import de.trudelsleep.app.domain.model.DayTimelineRow
import de.trudelsleep.app.domain.model.SevenDaySummary
import de.trudelsleep.app.domain.model.SleepKind
import de.trudelsleep.app.domain.model.TimelineSegment
import de.trudelsleep.app.domain.prediction.SleepPredictor
import java.time.Instant
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Builds the 7-day 24-hour visual timeline and summary metrics, splitting overnight
 * sessions cleanly across midnight boundaries.
 */
object SevenDayTimelineBuilder {

    fun build(
        sessions: List<SleepSessionEntity>,
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault(),
        todayLabel: String = defaultTodayLabel(locale)
    ): SevenDaySummary {
        val today = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId).toLocalDate()
        val dates = (0L..6L).map { offset -> today.minusDays(offset) }

        val rows = dates.mapIndexed { idx, date ->
            val dayStartMs = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
            val dayEndMs = date.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
            val daySpanMs = (dayEndMs - dayStartMs).coerceAtLeast(1L).toFloat()

            val segments = mutableListOf<TimelineSegment>()
            var totalMs = 0L

            for (session in sessions) {
                val effectiveEnd = session.endEpochMs ?: nowEpochMs
                if (effectiveEnd <= dayStartMs || session.startEpochMs >= dayEndMs) continue

                val clippedStart = maxOf(session.startEpochMs, dayStartMs)
                val clippedEnd = minOf(effectiveEnd, dayEndMs)
                if (clippedEnd <= clippedStart) continue

                totalMs += (clippedEnd - clippedStart)
                val kind = SleepPredictor.classifySession(session.startEpochMs, session.endEpochMs, zoneId)
                segments += TimelineSegment(
                    startFraction = ((clippedStart - dayStartMs) / daySpanMs).coerceIn(0f, 1f),
                    endFraction = ((clippedEnd - dayStartMs) / daySpanMs).coerceIn(0f, 1f),
                    kind = kind
                )
            }

            val label = if (idx == 0) {
                todayLabel
            } else {
                date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale).replace(".", "")
            }

            DayTimelineRow(
                date = date,
                label = label,
                segments = segments.sortedBy { it.startFraction },
                totalMinutes = (totalMs / 60_000L).toInt()
            )
        }

        val windowStartMs = today.minusDays(6).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val completedNapsInWindow = sessions.filter { s ->
            val end = s.endEpochMs ?: return@filter false
            end > s.startEpochMs &&
                end >= windowStartMs &&
                s.startEpochMs <= nowEpochMs &&
                SleepPredictor.classifySession(s.startEpochMs, end, zoneId) == SleepKind.NAP
        }

        val daysWithData = rows.count { it.totalMinutes > 0 }.coerceAtLeast(1)
        val avgDailySleep = (rows.sumOf { it.totalMinutes }.toDouble() / daysWithData).roundToInt()
        val avgNapsPerDay = completedNapsInWindow.size.toDouble() / daysWithData
        val avgNapDuration = if (completedNapsInWindow.isEmpty()) {
            0
        } else {
            completedNapsInWindow
                .map { ((it.endEpochMs!! - it.startEpochMs) / 60_000L).coerceAtLeast(1L) }
                .average()
                .roundToInt()
        }

        return SevenDaySummary(
            rows = rows,
            averageDailySleepMinutes = avgDailySleep,
            averageNapsPerDay = avgNapsPerDay,
            averageNapDurationMinutes = avgNapDuration
        )
    }

    private fun defaultTodayLabel(locale: Locale): String = when (locale.language) {
        "de" -> "Heute"
        "fr" -> "Auj."
        else -> "Today"
    }
}
