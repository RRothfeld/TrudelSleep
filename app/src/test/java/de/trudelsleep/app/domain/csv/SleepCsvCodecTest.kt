package de.trudelsleep.app.domain.csv

import de.trudelsleep.app.data.db.ChildEntity
import de.trudelsleep.app.data.db.SleepSessionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class SleepCsvCodecTest {

    private val zone = ZoneId.of("Europe/Berlin")

    private fun ms(date: LocalDate, hour: Int, minute: Int): Long =
        date.atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun roundTripMultipleChildrenWithEscapingAndOngoingSession() {
        val day = LocalDate.of(2026, 12, 30)
        val children = listOf(
            ChildEntity(id = 1, name = "Trudel"),
            ChildEntity(id = 2, name = "Leo, \"Junior\"")
        )
        val sessions = listOf(
            SleepSessionEntity(id = 10, childId = 1, startEpochMs = ms(day, 9, 0), endEpochMs = ms(day, 10, 15)),
            SleepSessionEntity(id = 11, childId = 2, startEpochMs = ms(day, 13, 0), endEpochMs = null)
        )

        val csv = SleepCsvCodec.encode(children, sessions, zone)
        assertTrue(csv.startsWith("child_name,start_time,end_time,duration_minutes"))
        assertTrue(csv.contains("\"Leo, \"\"Junior\"\"\""))

        val decoded = SleepCsvCodec.decode("\uFEFF$csv", zone)
        assertEquals(0, decoded.invalidRowCount)
        assertEquals(2, decoded.rows.size)
        assertEquals("Trudel", decoded.rows[0].childName)
        assertEquals(ms(day, 9, 0), decoded.rows[0].startEpochMs)
        assertEquals(ms(day, 10, 15), decoded.rows[0].endEpochMs)

        assertEquals("Leo, \"Junior\"", decoded.rows[1].childName)
        assertEquals(ms(day, 13, 0), decoded.rows[1].startEpochMs)
        assertNull(decoded.rows[1].endEpochMs)
    }

    @Test
    fun duplicateDetectionRespectsTolerance() {
        val day = LocalDate.of(2026, 12, 30)
        val existing = SleepSessionEntity(1, 1, ms(day, 9, 0), ms(day, 10, 0))

        assertTrue(SleepCsvCodec.isDuplicate(existing, ms(day, 9, 0) + 30_000L, ms(day, 10, 0) - 20_000L))
        assertFalse(SleepCsvCodec.isDuplicate(existing, ms(day, 9, 5), ms(day, 10, 0)))
        assertFalse(SleepCsvCodec.isDuplicate(existing, ms(day, 9, 0), null))
    }

    @Test
    fun ignoresInvalidRowsAndReportsCount() {
        val badCsv = """
            child_name,start_time,end_time,duration_minutes
            Trudel,2026-12-30T10:00:00+01:00,2026-12-30T09:00:00+01:00,60
            ,2026-12-30T09:00:00+01:00,2026-12-30T10:00:00+01:00,60
            Trudel,not-a-timestamp,,
            Trudel,2026-12-30T13:00:00+01:00,2026-12-30T14:00:00+01:00,60
        """.trimIndent()

        val result = SleepCsvCodec.decode(badCsv, zone)
        assertEquals(1, result.rows.size)
        assertEquals(3, result.invalidRowCount)
    }
}
