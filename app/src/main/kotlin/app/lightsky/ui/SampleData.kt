package app.lightsky.ui

import app.lightsky.domain.airQualityHour
import app.lightsky.domain.airQuality
import app.lightsky.domain.appSettings
import app.lightsky.domain.currentWeather
import app.lightsky.domain.dayForecast
import app.lightsky.domain.forecast
import app.lightsky.domain.geoPoint
import app.lightsky.domain.hourForecast
import app.lightsky.domain.nowcast
import app.lightsky.domain.nowcastSource
import app.lightsky.domain.place
import app.lightsky.domain.skyCondition
import app.lightsky.domain.weatherAlert
import app.lightsky.domain.alertSeverity
import app.lightsky.domain.alertKind
import app.lightsky.domain.sentAlert
import app.lightsky.domain.climateNormal
import app.lightsky.domain.dayUncertainty
import app.lightsky.domain.forecastUncertainty
import app.lightsky.domain.pastDay
import app.lightsky.domain.temperatureBand
import app.lightsky.domain.radarFrame
import app.lightsky.domain.radarMaps
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import app.lightsky.domain.DefaultConditions
import app.lightsky.domain.alertSettings
import app.lightsky.domain.conditionAlert
import app.lightsky.domain.conditionKind
import app.lightsky.domain.pollenKind
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private val SampleZone = ZoneId.of("Europe/Berlin")
val SampleNow: Instant = Instant.parse("2026-12-07T13:20:00Z")
private val SampleToday = LocalDate.of(2026, 12, 7)

val SamplePlace = place("Kreuzberg", "Berlin", geoPoint(52.499, 13.403), isDeviceLocation = true)

private fun Hour(hourOfDay: Int, temperature: Double, condition: skyCondition, chance: Int, isDay: Boolean = true, day: Long = 0) = hourForecast(
    SampleToday.plusDays(day).atTime(hourOfDay, 0).atZone(SampleZone).toInstant(), temperature, condition, isDay, chance, if (chance >= 50) 0.8 else 0.0,
    feelsLikeC = temperature - 2,
    humidityPercent = 82 + (14 - temperature.toInt()) * 2,
    dewPointC = temperature - 3,
    windSpeedKmh = 18.0 - (hourOfDay - 14),
    windGustKmh = 34.0 - 2 * (hourOfDay - 14),
    windDirectionDegrees = 225,
    uvIndex = if (isDay) 2.0 - (hourOfDay - 14) * 0.5 else 0.0,
    visibilityMeters = if (chance >= 50) 9_000.0 else 20_000.0,
)

private fun Day(offset: Long, condition: skyCondition, low: Double, high: Double, chance: Int) =
    dayForecast(
        SampleToday.plusDays(offset), condition, low, high, chance, if (chance >= 50) 4.0 else 0.0,
        SampleToday.plusDays(offset).atTime(8, 6).atZone(SampleZone).toInstant(),
        SampleToday.plusDays(offset).atTime(15, 54).atZone(SampleZone).toInstant(),
        2.0, 20.0,
    )

private val SampleDays = listOf(
    Day(0, skyCondition.Drizzle, 9.0, 16.0, 85),
    Day(1, skyCondition.PartlyCloudy, 8.0, 18.0, 10),
    Day(2, skyCondition.Clear, 10.0, 21.0, 0),
    Day(3, skyCondition.Clear, 12.0, 23.0, 0),
    Day(4, skyCondition.Storm, 13.0, 22.0, 60),
    Day(5, skyCondition.Rain, 9.0, 15.0, 80),
    Day(6, skyCondition.Cloudy, 7.0, 14.0, 20),
)

private val WetConditions = setOf(skyCondition.Drizzle, skyCondition.Rain, skyCondition.HeavyRain, skyCondition.Storm, skyCondition.Snow, skyCondition.Sleet)

private fun LaterHours() = SampleDays.indices.flatMap { k ->
    val d = SampleDays[k]
    (if (k == 0) 22..23 else 0..23).map { h ->
        val chance = (d.precipitationProbability * exp(-((h - 14) / 5.0).pow(2)) / 5).roundToInt() * 5
        val condition = when {
            chance >= 50 -> d.condition
            d.condition in WetConditions -> skyCondition.Cloudy
            else -> d.condition
        }
        val temperature = d.minC + (d.maxC - d.minC) * (1 - cos(2 * PI * (h - 3) / 24)) / 2
        Hour(h, (temperature * 10).roundToInt() / 10.0, condition, chance, isDay = h in 8..15, day = k.toLong())
    }
}

val SampleForecast = forecast(
    point = SamplePlace.point,
    zone = SampleZone,
    fetchedAt = SampleNow,
    current = currentWeather(
        time = SampleNow,
        temperatureC = 14.0,
        feelsLikeC = 12.0,
        condition = skyCondition.Cloudy,
        isDay = true,
        humidityPercent = 82,
        dewPointC = 11.0,
        windSpeedKmh = 18.0,
        windGustKmh = 34.0,
        windDirectionDegrees = 225,
        uvIndex = 2.0,
        visibilityMeters = 9_000.0,
        pressureHpa = 1012.0,
    ),
    minutely15 = emptyList(),
    hourly = listOf(
        Hour(14, 14.0, skyCondition.Cloudy, 60),
        Hour(15, 13.0, skyCondition.Drizzle, 85),
        Hour(16, 13.0, skyCondition.Rain, 70),
        Hour(17, 14.0, skyCondition.Cloudy, 30),
        Hour(18, 15.0, skyCondition.PartlyCloudy, 10, isDay = false),
        Hour(19, 14.0, skyCondition.PartlyCloudy, 5, isDay = false),
        Hour(20, 12.0, skyCondition.Clear, 0, isDay = false),
        Hour(21, 11.0, skyCondition.Clear, 0, isDay = false),
    ) + LaterHours(),
    daily = SampleDays,
    yesterdayC = 11.0,
)

val SampleNowcast = nowcast(
    start = SampleNow,
    ratesMmPerHour = List(61) { minute ->
        if (minute in 12..46) 4.4f * sin(PI * (minute - 11) / 36).toFloat() * (1f + 0.2f * sin(minute * 0.9f)) else 0f
    },
    source = nowcastSource.LibreWxr,
)

val SampleAlerts = listOf(
    weatherAlert(
        title = "Thunderstorm warning",
        severity = alertSeverity.Moderate,
        start = Instant.parse("2026-12-11T17:00:00Z"),
        end = Instant.parse("2026-12-11T22:00:00Z"),
        description = "Gusts up to 75 km/h",
        regions = "Berlin",
        uri = "sample",
    ),
)

val SampleAir = airQuality(
    SamplePlace.point,
    (14..21).map { airQualityHour(SampleToday.atTime(it, 0).atZone(SampleZone).toInstant(), 32 + (it - 14), 9.0, 16.0, 48.0, 22.0, mapOf(pollenKind.Alder to 14.0, pollenKind.Birch to 2.0)) },
)

val SampleSettings = appSettings(alerts = alertSettings(conditions = DefaultConditions + (conditionKind.StrongWind to conditionAlert(true, 60))))

val SampleUncertainty = forecastUncertainty(
    hourly = (0..23).map { hour ->
        val t = 9.0 + 6.5 * sin(PI * (hour - 8) / 14).coerceAtLeast(-0.3)
        val spread = 0.8 + hour * 0.06
        temperatureBand(SampleToday.atTime(hour, 0).atZone(SampleZone).toInstant(), t - spread, t, t + spread)
    },
    daily = listOf(dayUncertainty(SampleToday, 14.6, 16.8, 8.1, 9.7, wetChance = 85, members = 40)),
)

val SampleNormal = climateNormal(
    date = SampleToday,
    usualHighC = 4.2,
    usualLowC = -0.8,
    recordHigh = pastDay(LocalDate.of(2015, 12, 6), skyCondition.PartlyCloudy, 6.0, 14.3, 0.0),
    recordLow = pastDay(LocalDate.of(2002, 12, 8), skyCondition.Clear, -16.9, -8.2, 0.0),
    years = 30,
)

val SamplePastDay = pastDay(LocalDate.of(2016, 7, 14), skyCondition.Storm, 17.2, 29.4, 21.6)

val SampleMaps = radarMaps(
    host = "sample",
    radar = (-11..6).map { step -> radarFrame(SampleNow.plusSeconds(step * 600L), "/sample/$step", isForecast = step > 0) },
    satellite = (-11..0).map { step -> radarFrame(SampleNow.plusSeconds(step * 3600L), "/satellite/$step", isForecast = false) },
)

val SampleRecent = listOf(
    sentAlert(alertKind.RainStopping, "Rain stopped", "lasted 20 min", Instant.parse("2026-12-07T08:32:00Z")),
    sentAlert(alertKind.RainStarting, "Rain started", "light", Instant.parse("2026-12-07T08:12:00Z")),
    sentAlert(alertKind.Severe, "Thunderstorm warning ended", "Berlin", Instant.parse("2026-12-06T22:40:00Z")),
)
