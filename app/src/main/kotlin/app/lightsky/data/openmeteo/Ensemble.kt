package app.lightsky.data.openmeteo

import app.lightsky.data.net.httpClient
import app.lightsky.domain.dayUncertainty
import app.lightsky.domain.forecastUncertainty
import app.lightsky.domain.geoPoint
import app.lightsky.domain.temperatureBand
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

fun EnsembleUrl(point: geoPoint): String = "https://ensemble-api.open-meteo.com/v1/ensemble?" + listOf(
    "latitude=${RoundedCoordinate(point.latitude)}",
    "longitude=${RoundedCoordinate(point.longitude)}",
    "models=icon_seamless",
    "hourly=temperature_2m,precipitation",
    "forecast_days=7",
    "timezone=auto",
    "timeformat=unixtime",
).joinToString("&")

fun Percentile(values: List<Double>, p: Double): Double {
    require(values.isNotEmpty() && p in 0.0..1.0)
    val sorted = values.sorted()
    val rank = p * (sorted.size - 1)
    val lower = floor(rank).toInt()
    val upper = ceil(rank).toInt()
    return sorted[lower] + (sorted[upper] - sorted[lower]) * (rank - lower)
}

fun ParseEnsemble(body: String): forecastUncertainty {
    val root = openMeteoJson.parseToJsonElement(body).jsonObject
    val offset = ZoneOffset.ofTotalSeconds(root["utc_offset_seconds"]?.jsonPrimitive?.int ?: 0)
    val hourly = root["hourly"]?.jsonObject ?: JsonObject(emptyMap())
    val hours = hourly.timeSeries("time").mapIndexedNotNull { index, time ->
        time?.let { index to Instant.ofEpochSecond(it) }
    }
    val members = hourly.keys
        .filter { it == "temperature_2m" || it.startsWith("temperature_2m_member") }
        .map { key ->
            ensembleMember(
                temperatures = hourly.series(key),
                precipitation = hourly.series("precipitation" + key.removePrefix("temperature_2m")),
            )
        }
    val bands = hours.mapNotNull { (index, time) ->
        val values = members.mapNotNull { it.temperatures.getOrNull(index) }
        if (values.isEmpty()) null
        else temperatureBand(
            time = time,
            lowC = Percentile(values, 0.1),
            medianC = Percentile(values, 0.5),
            highC = Percentile(values, 0.9),
        )
    }
    val days = hours
        .filter { (index, _) -> members.any { it.temperatures.getOrNull(index) != null } }
        .groupBy({ (_, time) -> time.atOffset(offset).toLocalDate() }, { (index, _) -> index })
        .filterValues { it.size >= 20 }
        .map { (date, indices) -> UncertainDay(date, indices, members) }
    return forecastUncertainty(hourly = bands, daily = days)
}

suspend fun Ensemble(http: httpClient, point: geoPoint): forecastUncertainty =
    ParseEnsemble(http.Get(EnsembleUrl(point)))

private class ensembleMember(val temperatures: List<Double?>, val precipitation: List<Double?>)

private class dailyMemberStats(val maxC: Double, val minC: Double, val precipitationMm: Double)

private fun JsonObject.series(key: String): List<Double?> =
    this[key]?.jsonArray?.map { it.jsonPrimitive.doubleOrNull } ?: emptyList()

private fun JsonObject.timeSeries(key: String): List<Long?> =
    this[key]?.jsonArray?.map { it.jsonPrimitive.longOrNull } ?: emptyList()

private fun UncertainDay(date: LocalDate, indices: List<Int>, members: List<ensembleMember>): dayUncertainty {
    val stats = members.mapNotNull { member ->
        val temperatures = indices.mapNotNull { member.temperatures.getOrNull(it) }
        if (temperatures.isEmpty()) null
        else dailyMemberStats(
            maxC = temperatures.max(),
            minC = temperatures.min(),
            precipitationMm = indices.sumOf { member.precipitation.getOrNull(it) ?: 0.0 },
        )
    }
    val highs = stats.map { it.maxC }
    val lows = stats.map { it.minC }
    return dayUncertainty(
        date = date,
        highLowC = Percentile(highs, 0.1),
        highHighC = Percentile(highs, 0.9),
        lowLowC = Percentile(lows, 0.1),
        lowHighC = Percentile(lows, 0.9),
        wetChance = (stats.count { it.precipitationMm >= 1.0 } * 100.0 / stats.size).roundToInt(),
        members = stats.size,
    )
}
