package de.trudelsleep.app.domain.csv

import de.trudelsleep.app.data.db.ChildEntity
import de.trudelsleep.app.data.db.SleepSessionEntity
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

data class CsvSleepRow(
    val childName: String,
    val startEpochMs: Long,
    val endEpochMs: Long?
)

data class CsvParseResult(
    val rows: List<CsvSleepRow>,
    val invalidRowCount: Int
)

data class CsvImportSummary(
    val importedSessions: Int,
    val skippedDuplicates: Int,
    val createdChildren: Int,
    val invalidRows: Int
)

object SleepCsvCodec {

    private const val HEADER = "child_name,start_time,end_time,duration_minutes"
    private val ISO_FORMATTER: DateTimeFormatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME

    fun encode(
        children: List<ChildEntity>,
        sessions: List<SleepSessionEntity>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val childNamesById = children.associate { it.id to it.name }
        val sb = StringBuilder()
        sb.append(HEADER).append('\n')

        val sorted = sessions.sortedBy { it.startEpochMs }
        for (session in sorted) {
            val childName = childNamesById[session.childId] ?: continue
            val startStr = Instant.ofEpochMilli(session.startEpochMs).atZone(zoneId).format(ISO_FORMATTER)
            val endStr = session.endEpochMs?.let {
                Instant.ofEpochMilli(it).atZone(zoneId).format(ISO_FORMATTER)
            }.orEmpty()
            val durationStr = session.endEpochMs?.let {
                ((it - session.startEpochMs) / 60_000L).coerceAtLeast(0L).toString()
            }.orEmpty()

            sb.append(escapeCsv(childName)).append(',')
                .append(escapeCsv(startStr)).append(',')
                .append(escapeCsv(endStr)).append(',')
                .append(durationStr).append('\n')
        }
        return sb.toString()
    }

    fun decode(
        csvContent: String,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): CsvParseResult {
        val cleaned = csvContent.removePrefix("\uFEFF")
        val lines = cleaned.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()

        if (lines.isEmpty()) return CsvParseResult(emptyList(), 0)

        val startIndex = if (lines.first().lowercase().startsWith("child_name")) 1 else 0
        val parsed = mutableListOf<CsvSleepRow>()
        var invalidCount = 0

        for (i in startIndex until lines.size) {
            val fields = parseCsvLine(lines[i])
            if (fields.size < 2) {
                invalidCount++
                continue
            }
            val childName = fields[0].trim()
            val startRaw = fields[1].trim()
            val endRaw = fields.getOrNull(2)?.trim().orEmpty()

            if (childName.isEmpty() || startRaw.isEmpty()) {
                invalidCount++
                continue
            }

            val startMs = parseTimestamp(startRaw, zoneId)
            val endMs = if (endRaw.isEmpty()) null else parseTimestamp(endRaw, zoneId)

            if (startMs == null || (endRaw.isNotEmpty() && endMs == null)) {
                invalidCount++
                continue
            }
            if (endMs != null && endMs < startMs) {
                invalidCount++
                continue
            }

            parsed += CsvSleepRow(
                childName = childName,
                startEpochMs = startMs,
                endEpochMs = endMs
            )
        }

        return CsvParseResult(rows = parsed, invalidRowCount = invalidCount)
    }

    fun isDuplicate(
        existing: SleepSessionEntity,
        candidateStartMs: Long,
        candidateEndMs: Long?,
        toleranceMs: Long = 60_000L
    ): Boolean {
        val startMatch = kotlin.math.abs(existing.startEpochMs - candidateStartMs) <= toleranceMs
        if (!startMatch) return false
        return when {
            existing.endEpochMs == null && candidateEndMs == null -> true
            existing.endEpochMs != null && candidateEndMs != null ->
                kotlin.math.abs(existing.endEpochMs - candidateEndMs) <= toleranceMs
            else -> false
        }
    }

    private fun parseTimestamp(raw: String, zoneId: ZoneId): Long? {
        return runCatching { OffsetDateTime.parse(raw).toInstant().toEpochMilli() }.getOrNull()
            ?: runCatching { ZonedDateTime.parse(raw).toInstant().toEpochMilli() }.getOrNull()
            ?: runCatching { Instant.parse(raw).toEpochMilli() }.getOrNull()
            ?: runCatching { LocalDateTime.parse(raw).atZone(zoneId).toInstant().toEpochMilli() }.getOrNull()
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                inQuotes && ch == '"' -> {
                    if (i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                }
                !inQuotes && ch == '"' -> inQuotes = true
                !inQuotes && ch == ',' -> {
                    result += current.toString()
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result += current.toString()
        return result
    }
}
