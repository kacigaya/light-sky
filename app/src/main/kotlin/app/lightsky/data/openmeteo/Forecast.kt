package app.lightsky.data.openmeteo

import app.lightsky.domain.currentWeather
import app.lightsky.domain.dayForecast
import app.lightsky.domain.forecast
import app.lightsky.domain.geoPoint
import app.lightsky.domain.hourForecast
import app.lightsky.domain.precipitationStep
import app.lightsky.domain.skyCondition
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal val openMeteoJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
}

fun RoundedCoordinate(value: Double): String =
    BigDecimal.valueOf(value).setScale(3, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

fun ForecastUrl(point: geoPoint): String = "https://api.open-meteo.com/v1/forecast?" + listOf(
    "latitude=${RoundedCoordinate(point.latitude)}",
    "longitude=${RoundedCoordinate(point.longitude)}",
    "timezone=auto",
    "forecast_days=10",
    "timeformat=unixtime",
    "wind_speed_unit=kmh",
    "current=temperature_2m,apparent_temperature,weather_code,is_day,relative_humidity_2m,dew_point_2m,wind_speed_10m,wind_gusts_10m,wind_direction_10m,uv_index,visibility,pressure_msl",
    "minutely_15=precipitation",
    "forecast_minutely_15=8",
    "hourly=temperature_2m,weather_code,is_day,precipitation_probability,precipitation,apparent_temperature,relative_humidity_2m,dew_point_2m,wind_speed_10m,wind_gusts_10m,wind_direction_10m,uv_index,visibility",
    "past_hours=24",
    "forecast_hours=168",
    "daily=weather_code,temperature_2m_min,temperature_2m_max,precipitation_probability_max,precipitation_sum,sunrise,sunset,uv_index_max,wind_speed_10m_max",
).joinToString("&")

fun ConditionFromWmo(code: Int): skyCondition = when (code) {
    0, 1 -> skyCondition.Clear
    2 -> skyCondition.PartlyCloudy
    3 -> skyCondition.Cloudy
    45, 48 -> skyCondition.Fog
    in 51..57 -> skyCondition.Drizzle
    61, 63, 80, 81 -> skyCondition.Rain
    65, 82 -> skyCondition.HeavyRain
    66, 67 -> skyCondition.Sleet
    in 71..77, 85, 86 -> skyCondition.Snow
    95, 96, 99 -> skyCondition.Storm
    else -> skyCondition.Cloudy
}

fun ParseForecast(point: geoPoint, body: String, fetchedAt: Instant): forecast {
    val dto = openMeteoJson.decodeFromString<ForecastDto>(body)
    val zone = runCatching { ZoneId.of(dto.timezone) }
        .getOrElse { ZoneOffset.ofTotalSeconds(dto.utcOffsetSeconds) }
    val hourly = dto.hourly
    val daily = dto.daily
    val current = dto.current.toDomain()
    val hours = hourly.time.mapIndexedNotNull { index, time ->
        val temperature = hourly.temperature.getOrNull(index)
        if (time == null || temperature == null) null
        else hourForecast(
            time = Instant.ofEpochSecond(time),
            temperatureC = temperature,
            condition = ConditionFromWmo(hourly.weatherCode.getOrNull(index) ?: 0),
            isDay = hourly.isDay.getOrNull(index) == 1,
            precipitationProbability = hourly.precipitationProbability.getOrNull(index) ?: 0,
            precipitationMm = hourly.precipitation.getOrNull(index) ?: 0.0,
            feelsLikeC = hourly.apparentTemperature.getOrNull(index) ?: temperature,
            humidityPercent = hourly.humidity.getOrNull(index) ?: 0,
            dewPointC = hourly.dewPoint.getOrNull(index) ?: 0.0,
            windSpeedKmh = hourly.windSpeed.getOrNull(index) ?: 0.0,
            windGustKmh = hourly.windGusts.getOrNull(index) ?: 0.0,
            windDirectionDegrees = hourly.windDirection.getOrNull(index) ?: 0,
            uvIndex = hourly.uvIndex.getOrNull(index) ?: 0.0,
            visibilityMeters = hourly.visibility.getOrNull(index) ?: 0.0,
        )
    }
    val upcoming = hours.filter { it.time.plusSeconds(3600).isAfter(current.time) }
    val yesterday = upcoming.firstOrNull()?.let { first -> hours.firstOrNull { it.time == first.time.minusSeconds(86_400) } }
    return forecast(
        point = point,
        zone = zone,
        fetchedAt = fetchedAt,
        current = current,
        minutely15 = dto.minutely15.time.mapIndexedNotNull { index, time ->
            time?.let {
                precipitationStep(Instant.ofEpochSecond(it), dto.minutely15.precipitation.getOrNull(index) ?: 0.0)
            }
        },
        hourly = upcoming,
        daily = daily.time.mapIndexedNotNull { index, time ->
            time?.let {
                dayForecast(
                    date = Instant.ofEpochSecond(it).atZone(zone).toLocalDate(),
                    condition = ConditionFromWmo(daily.weatherCode.getOrNull(index) ?: 0),
                    minC = daily.minTemperature.getOrNull(index) ?: 0.0,
                    maxC = daily.maxTemperature.getOrNull(index) ?: 0.0,
                    precipitationProbability = daily.precipitationProbabilityMax.getOrNull(index) ?: 0,
                    precipitationSumMm = daily.precipitationSum.getOrNull(index) ?: 0.0,
                    sunrise = daily.sunrise.getOrNull(index)?.let { Instant.ofEpochSecond(it) },
                    sunset = daily.sunset.getOrNull(index)?.let { Instant.ofEpochSecond(it) },
                    uvIndexMax = daily.uvIndexMax.getOrNull(index) ?: 0.0,
                    windMaxKmh = daily.windSpeedMax.getOrNull(index) ?: 0.0,
                )
            }
        },
        yesterdayC = yesterday?.temperatureC,
    )
}

@Serializable
private data class ForecastDto(
    val timezone: String = "UTC",
    @SerialName("utc_offset_seconds") val utcOffsetSeconds: Int = 0,
    val current: CurrentDto = CurrentDto(),
    @SerialName("minutely_15") val minutely15: Minutely15Dto = Minutely15Dto(),
    val hourly: HourlyDto = HourlyDto(),
    val daily: DailyDto = DailyDto(),
)

@Serializable
private data class CurrentDto(
    val time: Long = 0,
    @SerialName("temperature_2m") val temperature: Double = 0.0,
    @SerialName("apparent_temperature") val apparentTemperature: Double = 0.0,
    @SerialName("weather_code") val weatherCode: Int = 0,
    @SerialName("is_day") val isDay: Int = 0,
    @SerialName("relative_humidity_2m") val humidity: Int = 0,
    @SerialName("dew_point_2m") val dewPoint: Double = 0.0,
    @SerialName("wind_speed_10m") val windSpeed: Double = 0.0,
    @SerialName("wind_gusts_10m") val windGusts: Double = 0.0,
    @SerialName("wind_direction_10m") val windDirection: Int = 0,
    @SerialName("uv_index") val uvIndex: Double = 0.0,
    val visibility: Double = 0.0,
    @SerialName("pressure_msl") val pressure: Double = 0.0,
) {
    fun toDomain() = currentWeather(
        time = Instant.ofEpochSecond(time),
        temperatureC = temperature,
        feelsLikeC = apparentTemperature,
        condition = ConditionFromWmo(weatherCode),
        isDay = isDay == 1,
        humidityPercent = humidity,
        dewPointC = dewPoint,
        windSpeedKmh = windSpeed,
        windGustKmh = windGusts,
        windDirectionDegrees = windDirection,
        uvIndex = uvIndex,
        visibilityMeters = visibility,
        pressureHpa = pressure,
    )
}

@Serializable
private data class Minutely15Dto(
    val time: List<Long?> = emptyList(),
    val precipitation: List<Double?> = emptyList(),
)

@Serializable
private data class HourlyDto(
    val time: List<Long?> = emptyList(),
    @SerialName("temperature_2m") val temperature: List<Double?> = emptyList(),
    @SerialName("weather_code") val weatherCode: List<Int?> = emptyList(),
    @SerialName("is_day") val isDay: List<Int?> = emptyList(),
    @SerialName("precipitation_probability") val precipitationProbability: List<Int?> = emptyList(),
    val precipitation: List<Double?> = emptyList(),
    @SerialName("apparent_temperature") val apparentTemperature: List<Double?> = emptyList(),
    @SerialName("relative_humidity_2m") val humidity: List<Int?> = emptyList(),
    @SerialName("dew_point_2m") val dewPoint: List<Double?> = emptyList(),
    @SerialName("wind_speed_10m") val windSpeed: List<Double?> = emptyList(),
    @SerialName("wind_gusts_10m") val windGusts: List<Double?> = emptyList(),
    @SerialName("wind_direction_10m") val windDirection: List<Int?> = emptyList(),
    @SerialName("uv_index") val uvIndex: List<Double?> = emptyList(),
    val visibility: List<Double?> = emptyList(),
)

@Serializable
private data class DailyDto(
    val time: List<Long?> = emptyList(),
    @SerialName("weather_code") val weatherCode: List<Int?> = emptyList(),
    @SerialName("temperature_2m_min") val minTemperature: List<Double?> = emptyList(),
    @SerialName("temperature_2m_max") val maxTemperature: List<Double?> = emptyList(),
    @SerialName("precipitation_probability_max") val precipitationProbabilityMax: List<Int?> = emptyList(),
    @SerialName("precipitation_sum") val precipitationSum: List<Double?> = emptyList(),
    val sunrise: List<Long?> = emptyList(),
    val sunset: List<Long?> = emptyList(),
    @SerialName("uv_index_max") val uvIndexMax: List<Double?> = emptyList(),
    @SerialName("wind_speed_10m_max") val windSpeedMax: List<Double?> = emptyList(),
)
