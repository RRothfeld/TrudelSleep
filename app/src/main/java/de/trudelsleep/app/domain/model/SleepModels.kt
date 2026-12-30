package de.trudelsleep.app.domain.model

import java.time.LocalDate

enum class SleepKind {
    NAP,
    NIGHT
}

sealed interface SleepPrediction {
    data class InsufficientData(
        val completedSessionsCount: Int,
        val coveredDaysCount: Int
    ) : SleepPrediction

    data class Ready(
        val nextSleepStartEpochMs: Long,
        val estimatedDurationMinutes: Int,
        val kind: SleepKind,
        val expectedWakeEpochMs: Long? = null,
        val basedOnDays: Int,
        val sampleCount: Int
    ) : SleepPrediction
}

data class TimelineSegment(
    val startFraction: Float,
    val endFraction: Float,
    val kind: SleepKind
)

data class DayTimelineRow(
    val date: LocalDate,
    val label: String,
    val segments: List<TimelineSegment>,
    val totalMinutes: Int
)

data class SevenDaySummary(
    val rows: List<DayTimelineRow>,
    val averageDailySleepMinutes: Int,
    val averageNapsPerDay: Double,
    val averageNapDurationMinutes: Int
)
