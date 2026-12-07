package app.lightsky.data.openmeteo

import app.lightsky.data.net.httpClient
import app.lightsky.domain.climateNormal
import app.lightsky.domain.geoPoint
import app.lightsky.domain.pastDay
import app.lightsky.domain.skyCondition
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.min
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

fun ArchiveUrl(point: geoPoint, from: LocalDate, to: LocalDate): String =
    "https://archive-api.open-meteo.com/v1/archive?" + listOf(
        "latitude=${RoundedCoordinate(point.latitude)}",
        "longitude=${RoundedCoordinate(point.longitude)}",
        "start_date=$from",
        "end_date=$to",
        "daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_sum",
        "timezone=auto",
    ).joinToString("&")

fun ParsePastDays(body: String): List<pastDay> {
    val daily = openMeteoJson.decodeFromString<ArchiveDto>(body).daily
    return daily.time.indices.mapNotNull { index ->
        val date = daily.time.getOrNull(index)?.let { LocalDate.parse(it) } ?: return@mapNotNull null
        val maxC = daily.maxTemperature.getOrNull(index) ?: return@mapNotNull null
        val minC = daily.minTemperature.getOrNull(index) ?: return@mapNotNull null
        pastDay(
            date = date,
            condition = ConditionFromWmo(daily.weatherCode.getOrNull(index) ?: 0),
            minC = minC,
            maxC = maxC,
            precipitationMm = daily.precipitationSum.getOrNull(index) ?: 0.0,
        )
    }
}

suspend fun PastDays(http: httpClient, point: geoPoint, from: LocalDate, to: LocalDate): List<pastDay> =
    ParsePastDays(http.Get(ArchiveUrl(point, from, to)))

fun NormalFor(days: List<pastDay>, date: LocalDate, window: Int = 3): climateNormal? {
    val target = date.withYear(LeapYear).dayOfYear
    val matches = days.filter { day ->
        val gap = abs(day.date.withYear(LeapYear).dayOfYear - target)
        min(gap, DaysInCycle - gap) <= window
    }
    if (matches.isEmpty()) return null
    return climateNormal(
        date = date,
        usualHighC = matches.map { it.maxC }.average(),
        usualLowC = matches.map { it.minC }.average(),
        recordHigh = matches.maxBy { it.maxC },
        recordLow = matches.minBy { it.minC },
        years = matches.map { it.date.year }.distinct().size,
    )
}

private const val LeapYear = 2000
private const val DaysInCycle = 366

@Serializable
private data class ArchiveDto(val daily: ArchiveDailyDto = ArchiveDailyDto())

@Serializable
private data class ArchiveDailyDto(
    val time: List<String?> = emptyList(),
    @SerialName("weather_code") val weatherCode: List<Int?> = emptyList(),
    @SerialName("temperature_2m_max") val maxTemperature: List<Double?> = emptyList(),
    @SerialName("temperature_2m_min") val minTemperature: List<Double?> = emptyList(),
    @SerialName("precipitation_sum") val precipitationSum: List<Double?> = emptyList(),
)
