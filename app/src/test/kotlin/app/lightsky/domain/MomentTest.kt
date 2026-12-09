package app.lightsky.domain

import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class momentTest {
    private val start = Instant.parse("2026-12-07T20:00:00Z")

    private fun At(hours: Long): Instant = start.plusSeconds(hours * 3600)

    private fun Hour(hours: Long, rain: Int = 0, uv: Double = 0.0, feels: Double = 10.0) =
        hourForecast(At(hours), 10.0, skyCondition.Clear, true, rain, 0.0, feelsLikeC = feels, uvIndex = uv)

    @Test
    fun CurrentHoursKeepTheRunningHour() {
        val hours = (0L..3).map { Hour(it) }
        assertEquals(hours.drop(1), CurrentHours(hours, At(1).plusSeconds(1800)))
        assertEquals(hours.drop(2), CurrentHours(hours, At(2)))
    }

    @Test
    fun SameDayStopsAtLocalMidnight() {
        val hours = (0L..5).map { Hour(it) }
        assertEquals(hours.take(3), SameDay(hours, ZoneId.of("Europe/Berlin")))
        assertEquals(hours.take(4), SameDay(hours, ZoneId.of("UTC")))
        assertEquals(emptyList<hourForecast>(), SameDay(emptyList(), ZoneId.of("UTC")))
    }

    @Test
    fun NextRainCoversEveryCase() {
        assertEquals(nextRain.dry, NextRain(emptyList()))
        assertEquals(nextRain.dry, NextRain(listOf(Hour(0, 49), Hour(1, 10))))
        assertEquals(nextRain.from(At(1)), NextRain(listOf(Hour(0, 10), Hour(1, 50), Hour(2, 90))))
        assertEquals(nextRain.until(At(2)), NextRain(listOf(Hour(0, 80), Hour(1, 50), Hour(2, 20))))
        assertEquals(nextRain.allPeriod, NextRain(listOf(Hour(0, 80), Hour(1, 50))))
    }

    @Test
    fun UvLevelUsesTheRoundedIndex() {
        assertEquals(uvLevel.Low, UvLevel(2.49))
        assertEquals(uvLevel.Moderate, UvLevel(2.5))
        assertEquals(uvLevel.High, UvLevel(6.0))
        assertEquals(uvLevel.VeryHigh, UvLevel(10.4))
        assertEquals(uvLevel.Extreme, UvLevel(10.5))
    }

    @Test
    fun UvOutlookCoversEveryCase() {
        assertEquals(uvOutlook.low, UvOutlook(emptyList()))
        assertEquals(uvOutlook.low, UvOutlook(listOf(Hour(0, uv = 2.9), Hour(1, uv = 1.0))))
        assertEquals(
            uvOutlook.highNow(uvLevel.High, At(2)),
            UvOutlook(listOf(Hour(0, uv = 6.2), Hour(1, uv = 4.0), Hour(2, uv = 2.0), Hour(3, uv = 5.0))),
        )
        assertEquals(uvOutlook.highNow(uvLevel.Moderate, At(2)), UvOutlook(listOf(Hour(0, uv = 3.0), Hour(1, uv = 3.5))))
        assertEquals(
            uvOutlook.reaches(5.5, At(2)),
            UvOutlook(listOf(Hour(0, uv = 1.0), Hour(1, uv = 3.0), Hour(2, uv = 5.5), Hour(3, uv = 5.5))),
        )
    }

    @Test
    fun FeelsOutlookTakesFirstPeakAndLow() {
        assertNull(FeelsOutlook(emptyList()))
        val hours = listOf(Hour(0, feels = 5.0), Hour(1, feels = 9.0), Hour(2, feels = 9.0), Hour(3, feels = 2.0), Hour(4, feels = 2.0))
        assertEquals(feelsOutlook(5.0, 9.0, At(1), 2.0, At(3)), FeelsOutlook(hours))
    }

    @Test
    fun MomentCardFollowsPriority() {
        val calm = listOf(Hour(0))
        assertEquals(momentCard.Rain, MomentCard(listOf(0f, 0.1f), calm, calm))
        assertEquals(momentCard.Rain, MomentCard(emptyList(), (0L..11).map { Hour(it, if (it == 11L) 50 else 0) }, calm))
        val lateRain = (0L..12).map { Hour(it, if (it == 12L) 90 else 0) }
        assertEquals(momentCard.Daylight, MomentCard(listOf(0.05f), lateRain, calm))
        assertEquals(momentCard.Uv, MomentCard(emptyList(), calm, listOf(Hour(0), Hour(1, uv = 3.0, feels = 35.0))))
        assertEquals(momentCard.Heat, MomentCard(emptyList(), calm, listOf(Hour(0), Hour(1, feels = 30.0))))
    }
}
