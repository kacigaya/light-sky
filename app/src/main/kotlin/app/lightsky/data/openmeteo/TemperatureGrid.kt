package app.lightsky.data.openmeteo

import app.lightsky.data.net.httpClient
import app.lightsky.domain.geoPoint
import java.util.Locale
import kotlin.math.round
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.decodeFromJsonElement

data class gridTemperature(val point: geoPoint, val temperatureC: Double)

@Serializable
private class gridEntryDto(val current: gridCurrentDto? = null)

@Serializable
private class gridCurrentDto(@SerialName("temperature_2m") val temperature: Double? = null)

fun GridPoints(center: geoPoint, step: Double = 0.25, radius: Int = 3): List<geoPoint> {
    val lat0 = round(center.latitude / step) * step
    val lon0 = round(center.longitude / step) * step
    return (-radius..radius).flatMap { dy ->
        (-radius..radius).map { dx ->
            geoPoint(
                latitude = (lat0 + dy * step).coerceIn(-85.0, 85.0),
                longitude = (lon0 + dx * step + 540.0) % 360.0 - 180.0,
            )
        }
    }.distinct()
}

fun GridUrl(points: List<geoPoint>): String = "https://api.open-meteo.com/v1/forecast?" + listOf(
    "latitude=" + points.joinToString(",") { String.format(Locale.ROOT, "%.2f", it.latitude) },
    "longitude=" + points.joinToString(",") { String.format(Locale.ROOT, "%.2f", it.longitude) },
    "current=temperature_2m",
    "timezone=GMT",
).joinToString("&")

fun ParseTemperatureGrid(points: List<geoPoint>, body: String): List<gridTemperature> {
    val root = openMeteoJson.parseToJsonElement(body)
    val entries = if (root is JsonArray) root else JsonArray(listOf(root))
    return entries.withIndex().mapNotNull { (index, entry) ->
        val temperature = openMeteoJson.decodeFromJsonElement<gridEntryDto>(entry).current?.temperature
            ?: return@mapNotNull null
        points.getOrNull(index)?.let { gridTemperature(it, temperature) }
    }
}

suspend fun TemperatureGrid(http: httpClient, center: geoPoint): List<gridTemperature> {
    val points = GridPoints(center)
    return ParseTemperatureGrid(points, http.Get(GridUrl(points)))
}
