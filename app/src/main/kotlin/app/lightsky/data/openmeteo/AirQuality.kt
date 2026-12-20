package app.lightsky.data.openmeteo

import app.lightsky.domain.airQuality
import app.lightsky.domain.airQualityHour
import app.lightsky.domain.geoPoint
import app.lightsky.domain.pollenKind
import java.time.Instant
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

fun AirQualityUrl(point: geoPoint): String = "https://air-quality-api.open-meteo.com/v1/air-quality?" + listOf(
    "latitude=${RoundedCoordinate(point.latitude)}",
    "longitude=${RoundedCoordinate(point.longitude)}",
    "timezone=auto",
    "timeformat=unixtime",
    "forecast_days=2",
    "hourly=european_aqi,pm2_5,pm10,ozone,nitrogen_dioxide,alder_pollen,birch_pollen,grass_pollen,mugwort_pollen,olive_pollen,ragweed_pollen",
).joinToString("&")

fun ParseAirQuality(point: geoPoint, body: String): airQuality {
    val hourly = openMeteoJson.decodeFromString<AirQualityDto>(body).hourly
    return airQuality(
        point = point,
        hourly = hourly.time.mapIndexedNotNull { index, time ->
            val aqi = hourly.europeanAqi.getOrNull(index)
            if (time == null || aqi == null) null
            else airQualityHour(
                time = Instant.ofEpochSecond(time),
                europeanAqi = aqi,
                pm25 = hourly.pm25.getOrNull(index) ?: 0.0,
                pm10 = hourly.pm10.getOrNull(index) ?: 0.0,
                ozone = hourly.ozone.getOrNull(index) ?: 0.0,
                nitrogenDioxide = hourly.nitrogenDioxide.getOrNull(index) ?: 0.0,
                pollen = listOf(
                    pollenKind.Alder to hourly.alder,
                    pollenKind.Birch to hourly.birch,
                    pollenKind.Grass to hourly.grass,
                    pollenKind.Mugwort to hourly.mugwort,
                    pollenKind.Olive to hourly.olive,
                    pollenKind.Ragweed to hourly.ragweed,
                ).mapNotNull { (kind, values) -> values.getOrNull(index)?.let { kind to it.coerceAtLeast(0.0) } }.toMap(),
            )
        },
    )
}

@Serializable
private data class AirQualityDto(val hourly: AirQualityHourlyDto = AirQualityHourlyDto())

@Serializable
private data class AirQualityHourlyDto(
    val time: List<Long?> = emptyList(),
    @SerialName("european_aqi") val europeanAqi: List<Int?> = emptyList(),
    @SerialName("pm2_5") val pm25: List<Double?> = emptyList(),
    val pm10: List<Double?> = emptyList(),
    val ozone: List<Double?> = emptyList(),
    @SerialName("nitrogen_dioxide") val nitrogenDioxide: List<Double?> = emptyList(),
    @SerialName("alder_pollen") val alder: List<Double?> = emptyList(),
    @SerialName("birch_pollen") val birch: List<Double?> = emptyList(),
    @SerialName("grass_pollen") val grass: List<Double?> = emptyList(),
    @SerialName("mugwort_pollen") val mugwort: List<Double?> = emptyList(),
    @SerialName("olive_pollen") val olive: List<Double?> = emptyList(),
    @SerialName("ragweed_pollen") val ragweed: List<Double?> = emptyList(),
)
