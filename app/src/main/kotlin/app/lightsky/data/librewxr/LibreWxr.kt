package app.lightsky.data.librewxr

import app.lightsky.data.net.binaryClient
import app.lightsky.data.net.httpClient
import app.lightsky.data.openmeteo.RoundedCoordinate
import app.lightsky.data.openmeteo.openMeteoJson
import app.lightsky.domain.geoPoint
import app.lightsky.domain.radarFrame
import app.lightsky.domain.radarMaps
import java.io.IOException
import java.time.Instant
import kotlinx.serialization.Serializable

private const val LibreWxrMapsUrl = "https://api.librewxr.net/public/weather-maps.json"

suspend fun RadarMaps(http: httpClient): radarMaps {
    val dto = openMeteoJson.decodeFromString<MapsDto>(http.Get(LibreWxrMapsUrl))
    if (!dto.host.startsWith("https://")) throw IOException("Untrusted radar host")
    return radarMaps(
        host = dto.host,
        radar = (dto.radar.past.Frames(false) + dto.radar.nowcast.Frames(true)).sortedBy { it.time },
        satellite = dto.satellite.infrared.Frames(false),
    )
}

fun TileUrl(host: String, path: String, point: geoPoint): String =
    "$host$path/256/8/${TileCoordinate(point.latitude)}/${TileCoordinate(point.longitude)}/255/0_0.png"

suspend fun SampleFrame(
    binary: binaryClient,
    sampler: pngSampler,
    maps: radarMaps,
    frame: radarFrame,
    point: geoPoint,
): Double? = try {
    sampler.CenterRates(binary.GetBytes(TileUrl(maps.host, frame.path, point)))
} catch (error: IOException) {
    null
}

private fun TileCoordinate(value: Double): String =
    RoundedCoordinate(value).let { if ('.' in it) it else "$it.0" }

private fun List<FrameDto>.Frames(isForecast: Boolean): List<radarFrame> =
    filter { it.path.startsWith("/") }.map { radarFrame(Instant.ofEpochSecond(it.time), it.path, isForecast) }

@Serializable
private data class MapsDto(
    val host: String = "",
    val radar: RadarDto = RadarDto(),
    val satellite: SatelliteDto = SatelliteDto(),
)

@Serializable
private data class RadarDto(
    val past: List<FrameDto> = emptyList(),
    val nowcast: List<FrameDto> = emptyList(),
)

@Serializable
private data class SatelliteDto(val infrared: List<FrameDto> = emptyList())

@Serializable
private data class FrameDto(val time: Long, val path: String)
