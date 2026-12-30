package de.trudelsleep.app.domain.timeline

import de.trudelsleep.app.data.db.SleepSessionEntity
import de.trudelsleep.app.domain.model.SleepKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

class SevenDayTimelineBuilderTest {

    private val zone = ZoneId.of("Europe/Berlin")

    private fun ms(date: LocalDate, hour: Int, minute: Int): Long =
        date.atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun splitsOvernightSleepAcrossMidnightAndComputesSevenRows() {
        val today = LocalDate.of(2026, 12, 30)
        val yesterday = today.minusDays(1)

        val sessions = listOf(
            // 20:00 yesterday -> 06:00 today (4h yesterday + 6h today)
            SleepSessionEntity(1, 1, ms(yesterday, 20, 0), ms(today, 6, 0)),
            // 13:00 -> 14:00 today (1h nap)
            SleepSessionEntity(2, 1, ms(today, 13, 0), ms(today, 14, 0))
        )

        val summary = SevenDayTimelineBuilder.build(
            sessions = sessions,
            nowEpochMs = ms(today, 15, 0),
            zoneId = zone,
            locale = Locale.GERMAN
        )
        assertEquals(7, summary.rows.size)
        assertEquals("Heute", summary.rows[0].label)
        assertEquals(420, summary.rows[0].totalMinutes) // 6h + 1h
        assertEquals(2, summary.rows[0].segments.size)
        assertEquals(SleepKind.NIGHT, summary.rows[0].segments[0].kind)
        assertEquals(SleepKind.NAP, summary.rows[0].segments[1].kind)

        assertEquals(240, summary.rows[1].totalMinutes) // 4h yesterday evening
        assertTrue(summary.rows[1].segments.single().endFraction > 0.99f)
        assertEquals(60, summary.averageNapDurationMinutes)
    }

    @Test
    fun localizesTodayAndWeekdayLabelsForEnglishAndFrench() {
        val today = LocalDate.of(2026, 12, 30) // Wednesday
        val now = ms(today, 15, 0)

        val enSummary = SevenDayTimelineBuilder.build(emptyList(), now, zone, Locale.ENGLISH)
        assertEquals("Today", enSummary.rows[0].label)
        assertEquals("Tue", enSummary.rows[1].label)

        val frSummary = SevenDayTimelineBuilder.build(emptyList(), now, zone, Locale.FRENCH)
        assertEquals("Auj.", frSummary.rows[0].label)
        assertEquals("mar", frSummary.rows[1].label.lowercase(Locale.FRENCH))
    }
}
