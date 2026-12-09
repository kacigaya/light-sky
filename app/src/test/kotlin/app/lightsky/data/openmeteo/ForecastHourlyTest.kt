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
}
