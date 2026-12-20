package app.lightsky.data.openmeteo

import app.lightsky.domain.geoPoint
import app.lightsky.domain.place
import app.lightsky.domain.skyCondition
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class openMeteoTest {
    private fun Fixture(name: String) = javaClass.getResource("/openmeteo/$name")!!.readText()

    @Test
    fun RoundsCoordinatesToThreeDecimals() {
        assertEquals("52.52", RoundedCoordinate(52.520008))
        assertEquals("-0.123", RoundedCoordinate(-0.12345))
    }

    @Test
    fun BuildsTheForecastUrl() = assertEquals(
        "https://api.open-meteo.com/v1/forecast?latitude=52.52&longitude=13.405&timezone=auto&forecast_days=10" +
            "&timeformat=unixtime&wind_speed_unit=kmh" +
            "&current=temperature_2m,apparent_temperature,weather_code,is_day,relative_humidity_2m,dew_point_2m,wind_speed_10m,wind_gusts_10m,wind_direction_10m,uv_index,visibility,pressure_msl" +
            "&minutely_15=precipitation&forecast_minutely_15=8" +
            "&hourly=temperature_2m,weather_code,is_day,precipitation_probability,precipitation,apparent_temperature,relative_humidity_2m,dew_point_2m,wind_speed_10m,wind_gusts_10m,wind_direction_10m,uv_index,visibility&past_hours=24&forecast_hours=168" +
            "&daily=weather_code,temperature_2m_min,temperature_2m_max,precipitation_probability_max,precipitation_sum,sunrise,sunset,uv_index_max,wind_speed_10m_max",
        ForecastUrl(geoPoint(52.520008, 13.405)),
    )

    @Test
    fun MapsWmoCodesToConditions() {
        assertEquals(skyCondition.Clear, ConditionFromWmo(1))
        assertEquals(skyCondition.Fog, ConditionFromWmo(48))
        assertEquals(skyCondition.Drizzle, ConditionFromWmo(55))
        assertEquals(skyCondition.Rain, ConditionFromWmo(63))
        assertEquals(skyCondition.HeavyRain, ConditionFromWmo(82))
        assertEquals(skyCondition.Sleet, ConditionFromWmo(66))
        assertEquals(skyCondition.Snow, ConditionFromWmo(86))
        assertEquals(skyCondition.Storm, ConditionFromWmo(99))
        assertEquals(skyCondition.Cloudy, ConditionFromWmo(1234))
    }

    @Test
    fun ParsesRecordedBerlinForecast() {
        val result = ParseForecast(geoPoint(52.52, 13.405), Fixture("forecast_berlin.json"), Instant.EPOCH)
        assertEquals(ZoneId.of("Europe/Berlin"), result.zone)
        assertEquals(1.2, result.current.temperatureC, 0.001)
        assertEquals(skyCondition.Cloudy, result.current.condition)
        assertEquals(false, result.current.isDay)
        assertEquals(96, result.current.humidityPercent)
        assertEquals(8, result.minutely15.size)
        assertEquals(48, result.hourly.size)
        assertEquals(2, result.daily.size)
        assertEquals(LocalDate.of(2026, 12, 7), result.daily.first().date)
        assertEquals(Instant.ofEpochSecond(1796626937), result.daily.first().sunrise)
    }

    @Test
    fun SkipsNullHoursAndFallsBackToOffsetZone() {
        val body = """{"timezone":"Not/AZone","utc_offset_seconds":3600,"hourly":{"time":[0,3600],""" +
            """"temperature_2m":[null,4.5],"weather_code":[null,95],"is_day":[1,null]}}"""
        val result = ParseForecast(geoPoint(0.0, 0.0), body, Instant.EPOCH)
        assertEquals(ZoneOffset.ofHours(1), result.zone)
        assertEquals(1, result.hourly.size)
        assertEquals(4.5, result.hourly.single().temperatureC, 0.001)
        assertEquals(skyCondition.Storm, result.hourly.single().condition)
    }

    @Test
    fun ParsesRecordedPlaceSearch() {
        val places = ParsePlaces(Fixture("geocoding_berlin.json"))
        assertEquals(10, places.size)
        assertEquals(
            place("Berlin", "State of Berlin, Germany", geoPoint(52.52437, 13.41053)),
            places.first(),
        )
    }

    @Test
    fun EmptyPlaceSearchGivesEmptyList() = assertEquals(emptyList<place>(), ParsePlaces(Fixture("geocoding_none.json")))

    @Test
    fun RegionSkipsDuplicateAndMissingParts() {
        val body = """{"results":[{"name":"Monaco","latitude":43.7,"longitude":7.4,"admin1":"Monaco","country":"Monaco"},""" +
            """{"name":"Berlin","latitude":52.5,"longitude":13.4,"admin1":null,"country":"Germany"}]}"""
        assertEquals(listOf("Monaco", "Germany"), ParsePlaces(body).map { it.region })
    }
}
