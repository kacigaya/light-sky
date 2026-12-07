package app.lightsky.data.metno

import app.lightsky.data.net.httpClient
import app.lightsky.data.openmeteo.RoundedCoordinate
import app.lightsky.data.openmeteo.openMeteoJson
import app.lightsky.domain.geoPoint
import java.io.IOException
import java.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

suspend fun MetNowcast(http: httpClient, point: geoPoint): List<Pair<Instant, Double>>? {
    if (point.latitude !in 54.0..72.0 || point.longitude !in 3.0..32.0) return null
    val url = "https://api.met.no/weatherapi/nowcast/2.0/complete?" +
        "lat=${RoundedCoordinate(point.latitude)}&lon=${RoundedCoordinate(point.longitude)}"
    val body = try {
        http.Get(url)
    } catch (error: IOException) {
        return null
    }
    return ParseMetNowcast(body)
}

fun ParseMetNowcast(body: String): List<Pair<Instant, Double>>? {
    val dto = openMeteoJson.decodeFromString<MetNowcastDto>(body)
    if (dto.properties.meta.radarCoverage != "ok") return null
    return dto.properties.timeseries.mapNotNull { entry ->
        entry.data.instant.details.precipitationRate?.let { Instant.parse(entry.time) to it }
    }
}

@Serializable
private data class MetNowcastDto(val properties: MetPropertiesDto = MetPropertiesDto())

@Serializable
private data class MetPropertiesDto(
    val meta: MetMetaDto = MetMetaDto(),
    val timeseries: List<MetEntryDto> = emptyList(),
)

@Serializable
private data class MetMetaDto(@SerialName("radar_coverage") val radarCoverage: String = "")

@Serializable
private data class MetEntryDto(val time: String, val data: MetDataDto = MetDataDto())

@Serializable
private data class MetDataDto(val instant: MetInstantDto = MetInstantDto())

@Serializable
private data class MetInstantDto(val details: MetDetailsDto = MetDetailsDto())

@Serializable
private data class MetDetailsDto(@SerialName("precipitation_rate") val precipitationRate: Double? = null)
