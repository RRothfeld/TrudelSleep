package de.trudelsleep.app.domain.prediction

import de.trudelsleep.app.data.db.SleepSessionEntity
import de.trudelsleep.app.domain.model.SleepKind
import de.trudelsleep.app.domain.model.SleepPrediction
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * Wake-window-based sleep prediction engine with automatic Day/Night separation
 * computed strictly from the last 7 days of recorded sleep data.
 */
object SleepPredictor {

    private const val SEVEN_DAYS_MS = 7L * 24L * 60L * 60L * 1000L
    private const val MIN_SESSIONS_FOR_PREDICTION = 3
    private const val MIN_DAYS_FOR_PREDICTION = 2

    private const val MIN_WAKE_WINDOW_MIN = 20L
    private const val MAX_WAKE_WINDOW_MIN = 12L * 60L

    private const val DEFAULT_NAP_DURATION_MIN = 55
    private const val DEFAULT_NIGHT_DURATION_MIN = 600
    private const val DEFAULT_DAY_WAKE_WINDOW_MIN = 150
    private const val DEFAULT_EVENING_WAKE_WINDOW_MIN = 180

    private enum class DayBucket { MORNING, AFTERNOON, EVENING }

    private data class WakeSample(
        val wakeMinutes: Long,
        val targetKind: SleepKind,
        val startBucket: DayBucket
    )

    fun classifySession(
        startEpochMs: Long,
        endEpochMs: Long?,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): SleepKind {
        val startZdt = Instant.ofEpochMilli(startEpochMs).atZone(zoneId)
        val startHour = startZdt.hour
        if (startHour >= 19 || startHour < 5) return SleepKind.NIGHT

        if (endEpochMs != null) {
            val durationMinutes = (endEpochMs - startEpochMs) / 60_000L
            if (durationMinutes >= 240L) return SleepKind.NIGHT
            val endZdt = Instant.ofEpochMilli(endEpochMs).atZone(zoneId)
            val crossesMidnight = endZdt.toLocalDate().isAfter(startZdt.toLocalDate())
            if (crossesMidnight && durationMinutes >= 180L) return SleepKind.NIGHT
        }
        return SleepKind.NAP
    }

    fun predict(
        allSessions: List<SleepSessionEntity>,
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): SleepPrediction {
        val windowStartMs = nowEpochMs - SEVEN_DAYS_MS

        val completedRecent = allSessions
            .filter { s ->
                val end = s.endEpochMs
                end != null && end > s.startEpochMs && end >= windowStartMs && s.startEpochMs <= nowEpochMs
            }
            .sortedBy { it.startEpochMs }

        val coveredDays = completedRecent
            .flatMap { session ->
                listOfNotNull(
                    Instant.ofEpochMilli(session.startEpochMs).atZone(zoneId).toLocalDate(),
                    session.endEpochMs?.let { Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate() }
                )
            }
            .distinct()
            .size

        if (completedRecent.size < MIN_SESSIONS_FOR_PREDICTION || coveredDays < MIN_DAYS_FOR_PREDICTION) {
            return SleepPrediction.InsufficientData(
                completedSessionsCount = completedRecent.size,
                coveredDaysCount = coveredDays
            )
        }

        val classified = completedRecent.map { session ->
            val kind = classifySession(session.startEpochMs, session.endEpochMs, zoneId)
            val durationMin = ((session.endEpochMs!! - session.startEpochMs) / 60_000L).coerceAtLeast(1L)
            val bucket = bucketFor(session.startEpochMs, zoneId)
            Triple(session, kind, Pair(durationMin, bucket))
        }

        val napDurationsByBucket = mutableMapOf<DayBucket, MutableList<Long>>()
        val allNapDurations = mutableListOf<Long>()
        val allNightDurations = mutableListOf<Long>()
        val bedtimeMinutesOfDay = mutableListOf<Int>()

        for ((session, kind, meta) in classified) {
            val (durationMin, bucket) = meta
            if (kind == SleepKind.NAP) {
                allNapDurations += durationMin
                napDurationsByBucket.getOrPut(bucket) { mutableListOf() } += durationMin
            } else {
                allNightDurations += durationMin
                val startZdt = Instant.ofEpochMilli(session.startEpochMs).atZone(zoneId)
                if (startZdt.hour >= 17) {
                    bedtimeMinutesOfDay += startZdt.hour * 60 + startZdt.minute
                }
            }
        }

        val wakeSamples = mutableListOf<WakeSample>()
        for (i in 1 until classified.size) {
            val prev = classified[i - 1].first
            val curr = classified[i].first
            val currKind = classified[i].second
            val prevEnd = prev.endEpochMs ?: continue
            val wakeMinutes = (curr.startEpochMs - prevEnd) / 60_000L
            if (wakeMinutes in MIN_WAKE_WINDOW_MIN..MAX_WAKE_WINDOW_MIN) {
                wakeSamples += WakeSample(
                    wakeMinutes = wakeMinutes,
                    targetKind = currKind,
                    startBucket = bucketFor(prevEnd, zoneId)
                )
            }
        }

        val avgNapDuration = allNapDurations.averageOrDefault(DEFAULT_NAP_DURATION_MIN)
        val avgNightDuration = allNightDurations.averageOrDefault(DEFAULT_NIGHT_DURATION_MIN)
        val avgBedtimeMinOfDay = bedtimeMinutesOfDay.takeIf { it.isNotEmpty() }?.average()?.roundToInt()

        val ongoingSession = allSessions
            .filter { it.endEpochMs == null && it.startEpochMs <= nowEpochMs }
            .maxByOrNull { it.startEpochMs }

        val anchorWakeEpochMs: Long
        val expectedWakeEpochMs: Long?

        if (ongoingSession != null) {
            val ongoingKind = classifySession(ongoingSession.startEpochMs, null, zoneId)
            val ongoingBucket = bucketFor(ongoingSession.startEpochMs, zoneId)
            val estOngoingDuration = if (ongoingKind == SleepKind.NIGHT) {
                avgNightDuration
            } else {
                napDurationsByBucket[ongoingBucket].averageOrDefault(avgNapDuration)
            }
            val rawExpectedWake = ongoingSession.startEpochMs + estOngoingDuration * 60_000L
            expectedWakeEpochMs = maxOf(rawExpectedWake, nowEpochMs + 10L * 60_000L)
            anchorWakeEpochMs = expectedWakeEpochMs
        } else {
            expectedWakeEpochMs = null
            anchorWakeEpochMs = completedRecent.last().endEpochMs ?: nowEpochMs
        }

        val anchorBucket = bucketFor(anchorWakeEpochMs, zoneId)
        val anchorZdt = Instant.ofEpochMilli(anchorWakeEpochMs).atZone(zoneId)
        val anchorMinOfDay = anchorZdt.hour * 60 + anchorZdt.minute

        val napWakeAvgForBucket = wakeSamples
            .filter { it.targetKind == SleepKind.NAP && it.startBucket == anchorBucket }
            .map { it.wakeMinutes }
            .averageOrNull()
        val napWakeAvgAll = wakeSamples
            .filter { it.targetKind == SleepKind.NAP }
            .map { it.wakeMinutes }
            .averageOrNull()
        val nightWakeAvg = wakeSamples
            .filter { it.targetKind == SleepKind.NIGHT }
            .map { it.wakeMinutes }
            .averageOrNull()

        val tentativeNapWakeMin = napWakeAvgForBucket ?: napWakeAvgAll ?: DEFAULT_DAY_WAKE_WINDOW_MIN
        val tentativeNapStartMs = anchorWakeEpochMs + tentativeNapWakeMin * 60_000L
        val tentativeNapStartZdt = Instant.ofEpochMilli(tentativeNapStartMs).atZone(zoneId)
        val tentativeStartMinOfDay = tentativeNapStartZdt.hour * 60 + tentativeNapStartZdt.minute

        val bedtimeThresholdMin = (avgBedtimeMinOfDay ?: (19 * 60 + 30)) - 60
        val isNextNight = when {
            anchorZdt.hour >= 18 || anchorZdt.hour < 4 -> true
            tentativeNapStartZdt.toLocalDate().isAfter(anchorZdt.toLocalDate()) -> true
            tentativeStartMinOfDay >= bedtimeThresholdMin && anchorMinOfDay >= 15 * 60 -> true
            else -> false
        }

        val nextKind = if (isNextNight) SleepKind.NIGHT else SleepKind.NAP

        val nextStartMs = if (nextKind == SleepKind.NIGHT) {
            val wakeBasedMs = anchorWakeEpochMs + (nightWakeAvg ?: napWakeAvgAll ?: DEFAULT_EVENING_WAKE_WINDOW_MIN) * 60_000L
            if (avgBedtimeMinOfDay != null && anchorZdt.hour in 12..23) {
                val targetDate = anchorZdt.toLocalDate()
                val clockBasedMs = targetDate
                    .atTime(avgBedtimeMinOfDay / 60, avgBedtimeMinOfDay % 60)
                    .atZone(zoneId)
                    .toInstant()
                    .toEpochMilli()
                if (clockBasedMs > anchorWakeEpochMs + 30L * 60_000L) {
                    // Blend wake-window estimate (60%) and typical bedtime clock (40%)
                    ((wakeBasedMs * 0.6) + (clockBasedMs * 0.4)).toLong()
                } else {
                    wakeBasedMs
                }
            } else {
                wakeBasedMs
            }
        } else {
            tentativeNapStartMs
        }

        val nextBucket = bucketFor(nextStartMs, zoneId)
        val estimatedDurationMin = if (nextKind == SleepKind.NIGHT) {
            avgNightDuration
        } else {
            napDurationsByBucket[nextBucket].averageOrDefault(avgNapDuration)
        }

        return SleepPrediction.Ready(
            nextSleepStartEpochMs = nextStartMs,
            estimatedDurationMinutes = estimatedDurationMin.coerceAtLeast(15),
            kind = nextKind,
            expectedWakeEpochMs = expectedWakeEpochMs,
            basedOnDays = coveredDays,
            sampleCount = completedRecent.size
        )
    }

    private fun bucketFor(epochMs: Long, zoneId: ZoneId): DayBucket {
        val hour = Instant.ofEpochMilli(epochMs).atZone(zoneId).hour
        return when {
            hour in 5..11 -> DayBucket.MORNING
            hour in 12..16 -> DayBucket.AFTERNOON
            else -> DayBucket.EVENING
        }
    }

    private fun List<Long>?.averageOrDefault(defaultValue: Int): Int {
        if (this == null || isEmpty()) return defaultValue
        return average().roundToInt()
    }

    private fun List<Long>.averageOrNull(): Int? {
        if (isEmpty()) return null
        return average().roundToInt()
    }
}
