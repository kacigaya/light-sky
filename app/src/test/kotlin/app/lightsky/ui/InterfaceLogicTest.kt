package app.lightsky.ui

import app.lightsky.domain.hourForecast
import app.lightsky.domain.skyCondition
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class interfaceLogicTest {
    private val zone = ZoneId.of("Europe/Berlin")

    @Test
    fun StripPutsSunsetAfterItsHourAndSkipsPastSunrise() {
        val today = SampleForecast.hourly.take(8)
        val items = StripItems(today, SampleForecast.daily.take(1), SampleNow, SampleForecast.zone)
        val sunset = SampleForecast.daily.first().sunset!!
        assertEquals(listOf(stripItem.hour(0), stripItem.hour(1), stripItem.sun(sunset, rise = false), stripItem.hour(2)), items.take(4))
        assertEquals(today.size + 1, items.size)
    }

    @Test
    fun StripMarksTheNewDayBeforeMidnight() {
        val start = LocalDate.of(2026, 12, 7).atTime(22, 0).atZone(zone).toInstant()
        val hours = (0..3).map { hourForecast(start.plusSeconds(it * 3600L), 5.0, skyCondition.Clear, false, 0, 0.0) }
        val items = StripItems(hours, emptyList(), start, zone)
        assertEquals(listOf(stripItem.hour(0), stripItem.hour(1), stripItem.day(LocalDate.of(2026, 12, 8)), stripItem.hour(2), stripItem.hour(3)), items)
    }

    @Test
    fun ArrivalPointsToTheFirstWetForecastFrame() {
        val arrival = RainArrival(SampleNowcast, SampleNow, SampleMaps.radar)
        assertEquals(12, arrival?.minutes)
        assertEquals(Instant.parse("2026-12-07T13:40:00Z"), arrival?.let { SampleMaps.radar[it.frame].time })
    }

    @Test
    fun NoArrivalWhileItRainsOrStaysDry() {
        assertNull(RainArrival(SampleNowcast, SampleNow.plusSeconds(20 * 60), SampleMaps.radar))
        assertNull(RainArrival(SampleNowcast.copy(ratesMmPerHour = List(61) { 0f }), SampleNow, SampleMaps.radar))
    }

    @Test
    fun DialTurnsTheShortWay() {
        assertEquals(370f, TurnToward(350f, 10f), 0.001f)
        assertEquals(-10f, TurnToward(10f, 350f), 0.001f)
        assertEquals(90f, TurnToward(0f, 90f), 0.001f)
    }
}
