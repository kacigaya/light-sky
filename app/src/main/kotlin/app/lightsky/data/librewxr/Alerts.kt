package app.lightsky.data.librewxr

import app.lightsky.data.net.httpClient
import app.lightsky.data.openmeteo.RoundedCoordinate
import app.lightsky.data.openmeteo.openMeteoJson
import app.lightsky.domain.alertSeverity
import app.lightsky.domain.geoPoint
import app.lightsky.domain.weatherAlert
import java.time.Instant
import java.time.OffsetDateTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

private const val MaxDescriptionLength = 500
private val Whitespace = Regex("\\s+")

suspend fun ActiveAlerts(http: httpClient, point: geoPoint): List<weatherAlert> =
    ParseAlerts(http.Get(AlertsUrl(point)))

fun ParseAlerts(body: String): List<weatherAlert> = openMeteoJson.decodeFromString<AlertCollectionDto>(body)
    .features
    .map { it.properties.ToDomain() }
    .distinctBy { it.uri }
    .sortedWith(compareBy<weatherAlert> { SeverityRank(it.severity) }.thenBy(nullsLast<Instant>()) { it.start })

private fun AlertsUrl(point: geoPoint) =
    "https://api.librewxr.net/v2/alerts?lat=${RoundedCoordinate(point.latitude)}" +
        "&lon=${RoundedCoordinate(point.longitude)}&simplify=1000"

private fun SeverityRank(severity: alertSeverity) = when (severity) {
    alertSeverity.Extreme -> 0
    alertSeverity.Severe -> 1
    alertSeverity.Moderate -> 2
    alertSeverity.Minor -> 3
    alertSeverity.Unknown -> 4
}

private fun JsonElement?.ToInstant(): Instant? {
    val text = (this as? JsonPrimitive)?.content ?: return null
    return text.toLongOrNull()?.let { Instant.ofEpochSecond(it) }
        ?: runCatching { OffsetDateTime.parse(text).toInstant() }.getOrNull()
}

@Serializable
private data class AlertCollectionDto(val features: List<AlertFeatureDto> = emptyList())

@Serializable
private data class AlertFeatureDto(val properties: AlertPropertiesDto = AlertPropertiesDto())

@Serializable
private data class AlertPropertiesDto(
    val title: String = "",
    val severity: String = "",
    val time: JsonElement? = null,
    val expires: JsonElement? = null,
    val description: String = "",
    val regions: List<String> = emptyList(),
    val uri: String = "",
) {
    fun ToDomain() = weatherAlert(
        title = title,
        severity = alertSeverity.entries.firstOrNull { it.name.equals(severity, ignoreCase = true) }
            ?: alertSeverity.Unknown,
        start = time.ToInstant(),
        end = expires.ToInstant(),
        description = description.replace(Whitespace, " ").trim().take(MaxDescriptionLength),
        regions = regions.joinToString(", "),
        uri = uri,
    )
}
