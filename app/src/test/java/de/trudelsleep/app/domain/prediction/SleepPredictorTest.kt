package de.trudelsleep.app.domain.prediction

import de.trudelsleep.app.data.db.SleepSessionEntity
import de.trudelsleep.app.domain.model.SleepKind
import de.trudelsleep.app.domain.model.SleepPrediction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class SleepPredictorTest {

    private val zone = ZoneId.of("Europe/Berlin")

    private fun ms(date: LocalDate, hour: Int, minute: Int): Long =
        date.atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun returnsInsufficientDataWhenLessThanThreeSessionsOrTwoDays() {
        val today = LocalDate.of(2026, 12, 30)
        val now = ms(today, 14, 0)
        val sessions = listOf(
            SleepSessionEntity(1, 1, ms(today, 9, 0), ms(today, 10, 0)),
            SleepSessionEntity(2, 1, ms(today, 12, 30), ms(today, 13, 30))
        )

        val result = SleepPredictor.predict(sessions, now, zone)
        assertTrue(result is SleepPrediction.InsufficientData)
        val insufficient = result as SleepPrediction.InsufficientData
        assertEquals(2, insufficient.completedSessionsCount)
        assertEquals(1, insufficient.coveredDaysCount)
    }

    @Test
    fun predictsDaytimeNapSeparatingNightSleepDurations() {
        val today = LocalDate.of(2026, 12, 30)
        val yesterday = today.minusDays(1)
        val twoDaysAgo = today.minusDays(2)

        val sessions = listOf(
            // Night sleep 10h (should NOT skew daytime nap duration!)
            SleepSessionEntity(1, 1, ms(twoDaysAgo, 20, 0), ms(yesterday, 6, 0)),
            // Morning nap 60m after 3h wake window
            SleepSessionEntity(2, 1, ms(yesterday, 9, 0), ms(yesterday, 10, 0)),
            // Afternoon nap 60m after 3h wake window
            SleepSessionEntity(3, 1, ms(yesterday, 13, 0), ms(yesterday, 14, 0)),
            // Night sleep 10h
            SleepSessionEntity(4, 1, ms(yesterday, 20, 0), ms(today, 6, 0)),
            // Today's morning nap 60m
            SleepSessionEntity(5, 1, ms(today, 9, 0), ms(today, 10, 0))
        )

        val now = ms(today, 11, 0)
        val result = SleepPredictor.predict(sessions, now, zone)
        assertTrue(result is SleepPrediction.Ready)

        val ready = result as SleepPrediction.Ready
        assertEquals(SleepKind.NAP, ready.kind)
        // Expected duration should stay around 60m (not inflated by 600m night sleeps)
        assertEquals(60, ready.estimatedDurationMinutes)
        // Next nap ~3h after 10:00 wake-up => ~13:00
        val expectedStart = ms(today, 13, 0)
        val diffMinutes = kotlin.math.abs(ready.nextSleepStartEpochMs - expectedStart) / 60_000L
        assertTrue("Expected start near 13:00, diff was $diffMinutes min", diffMinutes <= 15)
    }

    @Test
    fun predictsEveningBedtimeAsNightKind() {
        val today = LocalDate.of(2026, 12, 30)
        val yesterday = today.minusDays(1)
        val twoDaysAgo = today.minusDays(2)

        val sessions = listOf(
            SleepSessionEntity(1, 1, ms(twoDaysAgo, 19, 30), ms(yesterday, 6, 30)),
            SleepSessionEntity(2, 1, ms(yesterday, 9, 30), ms(yesterday, 10, 30)),
            SleepSessionEntity(3, 1, ms(yesterday, 14, 0), ms(yesterday, 15, 30)),
            SleepSessionEntity(4, 1, ms(yesterday, 19, 30), ms(today, 6, 30)),
            SleepSessionEntity(5, 1, ms(today, 14, 0), ms(today, 15, 30))
        )

        val now = ms(today, 16, 30)
        val result = SleepPredictor.predict(sessions, now, zone)
        assertTrue(result is SleepPrediction.Ready)
        val ready = result as SleepPrediction.Ready
        assertEquals(SleepKind.NIGHT, ready.kind)
        assertTrue("Expected long night duration, got ${ready.estimatedDurationMinutes}", ready.estimatedDurationMinutes >= 500)
    }

    @Test
    fun estimatesExpectedWakeWhenCurrentlySleeping() {
        val today = LocalDate.of(2026, 12, 30)
        val yesterday = today.minusDays(1)

        val sessions = listOf(
            SleepSessionEntity(1, 1, ms(yesterday, 9, 0), ms(yesterday, 10, 0)),
            SleepSessionEntity(2, 1, ms(yesterday, 13, 0), ms(yesterday, 14, 0)),
            SleepSessionEntity(3, 1, ms(yesterday, 20, 0), ms(today, 6, 0)),
            SleepSessionEntity(4, 1, ms(today, 9, 0), null) // Ongoing nap started at 09:00
        )

        val now = ms(today, 9, 20)
        val result = SleepPredictor.predict(sessions, now, zone)
        assertTrue(result is SleepPrediction.Ready)
        val ready = result as SleepPrediction.Ready
        assertNotNull(ready.expectedWakeEpochMs)
        assertEquals(ms(today, 10, 0), ready.expectedWakeEpochMs)
    }
}
