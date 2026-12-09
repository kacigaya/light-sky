package app.lightsky.domain

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class airQualityTest {
    private val start = Instant.parse("2026-12-07T10:00:00Z")

    private fun Hour(hours: Long, pm25: Double = 0.0, pm10: Double = 0.0, ozone: Double = 0.0, no2: Double = 0.0) =
        airQualityHour(start.plusSeconds(hours * 3600), 30, pm25, pm10, ozone, no2)

    @Test
    fun MapsAqiToBands() {
        assertEquals(airQualityBand.Good, AirQualityBand(0))
        assertEquals(airQualityBand.Good, AirQualityBand(19))
        assertEquals(airQualityBand.Fair, AirQualityBand(20))
        assertEquals(airQualityBand.Moderate, AirQualityBand(59))
        assertEquals(airQualityBand.Poor, AirQualityBand(60))
        assertEquals(airQualityBand.VeryPoor, AirQualityBand(99))
        assertEquals(airQualityBand.ExtremelyPoor, AirQualityBand(100))
    }

    @Test
    fun ReadsValuesAndLimits() {
        val hour = Hour(0, pm25 = 1.0, pm10 = 2.0, ozone = 3.0, no2 = 4.0)
        assertEquals(listOf(1.0, 2.0, 3.0, 4.0), airPollutant.entries.map { PollutantValue(hour, it) })
        assertEquals(listOf(25.0, 50.0, 130.0, 120.0), airPollutant.entries.map(::PoorLimit))
    }

    @Test
    fun ShareIsClampedToOne() {
        val hour = Hour(0, pm25 = 12.5, pm10 = 200.0)
        assertEquals(0.5f, PollutantShare(hour, airPollutant.Pm25), 0.001f)
        assertEquals(1f, PollutantShare(hour, airPollutant.Pm10), 0f)
        assertEquals(0f, PollutantShare(hour, airPollutant.Ozone), 0f)
    }

    @Test
    fun MainPollutantComparesAgainstPoorLimits() {
        assertEquals(airPollutant.Pm25, MainPollutant(Hour(0, pm25 = 20.0, ozone = 100.0)))
        assertEquals(airPollutant.Ozone, MainPollutant(Hour(0, pm25 = 10.0, ozone = 100.0)))
    }

    @Test
    fun FindsTheHourForATime() {
        val air = airQuality(geoPoint(0.0, 0.0), listOf(Hour(0), Hour(1), Hour(5)))
        assertEquals(Hour(1), AirQualityAt(air, start.plusSeconds(3600 + 3599)))
        assertEquals(Hour(5), AirQualityAt(air, start.plusSeconds(4 * 3600 + 1)))
        assertEquals(Hour(0), AirQualityAt(air, start.minusSeconds(3600)))
        assertNull(AirQualityAt(air, start.plusSeconds(3 * 3600)))
        assertNull(AirQualityAt(air, start.minusSeconds(3601)))
        assertNull(AirQualityAt(airQuality(geoPoint(0.0, 0.0), emptyList()), start))
    }
}
