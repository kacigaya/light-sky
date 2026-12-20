package app.lightsky.data.openmeteo

import app.lightsky.domain.airQualityHour
import app.lightsky.domain.geoPoint
import app.lightsky.domain.pollenKind
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class airQualityParseTest {
    private val berlin = geoPoint(52.52, 13.405)

    @Test
    fun BuildsTheAirQualityUrl() = assertEquals(
        "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=52.52&longitude=13.405&timezone=auto" +
            "&timeformat=unixtime&forecast_days=2&hourly=european_aqi,pm2_5,pm10,ozone,nitrogen_dioxide,alder_pollen,birch_pollen,grass_pollen,mugwort_pollen,olive_pollen,ragweed_pollen",
        AirQualityUrl(geoPoint(52.520008, 13.405)),
    )

    @Test
    fun ParsesRecordedBerlinAirQuality() {
        val result = ParseAirQuality(berlin, javaClass.getResource("/openmeteo/air_quality_berlin.json")!!.readText())
        assertEquals(berlin, result.point)
        assertEquals(48, result.hourly.size)
        assertEquals(airQualityHour(Instant.ofEpochSecond(1796770800), 49, 15.8, 24.6, 1.0, 40.2), result.hourly.first())
    }

    @Test
    fun DropsHoursWithoutAqiAndZeroesMissingPollutants() {
        val body = """{"hourly":{"time":[0,3600],"european_aqi":[null,12],"pm2_5":[1.0,null],"pm10":[2.0,3.0]}}"""
        assertEquals(listOf(airQualityHour(Instant.ofEpochSecond(3600), 12, 0.0, 3.0, 0.0, 0.0)), ParseAirQuality(berlin, body).hourly)
    }

    @Test
    fun KeepsOnlyThePollenThatTheModelCovers() {
        val body = """{"hourly":{"time":[0],"european_aqi":[20],"alder_pollen":[12.5],"birch_pollen":[null],"grass_pollen":[-0.1]}}"""
        assertEquals(mapOf(pollenKind.Alder to 12.5, pollenKind.Grass to 0.0), ParseAirQuality(berlin, body).hourly.single().pollen)
    }
}
