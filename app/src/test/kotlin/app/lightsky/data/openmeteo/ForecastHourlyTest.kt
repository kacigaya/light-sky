package app.lightsky.data.openmeteo

import app.lightsky.domain.geoPoint
import app.lightsky.domain.hourForecast
import app.lightsky.domain.skyCondition
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class forecastHourlyTest {
    private val berlin = geoPoint(52.52, 13.405)

    private fun Fixture(name: String) = javaClass.getResource("/openmeteo/$name")!!.readText()

    @Test
    fun ParsesRecordedHourlyDetails() {
        val hourly = ParseForecast(berlin, Fixture("forecast_berlin_hourly.json"), Instant.EPOCH).hourly
        assertEquals(48, hourly.size)
        assertEquals(
            hourForecast(
                time = Instant.ofEpochSecond(1796770800),
                temperatureC = 0.1,
                condition = skyCondition.Fog,
                isDay = false,
                precipitationProbability = 0,
                precipitationMm = 0.0,
                feelsLikeC = -2.9,
                humidityPercent = 100,
                dewPointC = 0.1,
                windSpeedKmh = 5.8,
                windGustKmh = 12.6,
                windDirectionDegrees = 248,
                uvIndex = 0.0,
                visibilityMeters = 280.0,
            ),
            hourly.first(),
        )
        assertEquals(0.4, hourly[36].uvIndex, 0.001)
    }

    @Test
    fun OldBodiesFallBackToDefaults() {
        val hour = ParseForecast(berlin, Fixture("forecast_berlin.json"), Instant.EPOCH).hourly.first()
        assertEquals(hour.temperatureC, hour.feelsLikeC, 0.0)
        assertEquals(0, hour.humidityPercent)
        assertEquals(0.0, hour.windSpeedKmh, 0.0)
        assertEquals(0.0, hour.visibilityMeters, 0.0)
    }

    @Test
    fun SplitsPastHoursIntoYesterday() {
        val now = 100 * 86_400L + 14 * 3600 + 1200
        val times = (-25..2).map { 100 * 86_400L + (14 + it) * 3600 }
        val temperatures = times.indices.map { it.toDouble() }
        val body = """{"current":{"time":$now,"temperature_2m":5.0},"hourly":{"time":$times,"temperature_2m":$temperatures}}"""
        val parsed = ParseForecast(berlin, body, Instant.EPOCH)
        assertEquals(listOf(100 * 86_400L + 14 * 3600, 100 * 86_400L + 15 * 3600, 100 * 86_400L + 16 * 3600), parsed.hourly.map { it.time.epochSecond })
        assertEquals(1.0, parsed.yesterdayC!!, 0.0)
    }

    @Test
    fun NoYesterdayWithoutPastHours() {
        val body = """{"current":{"time":3600},"hourly":{"time":[3600,7200],"temperature_2m":[1.0,2.0]}}"""
        assertEquals(null, ParseForecast(berlin, body, Instant.EPOCH).yesterdayC)
    }
}
