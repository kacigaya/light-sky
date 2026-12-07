package app.lightsky.data.openmeteo

import app.lightsky.data.net.httpClient
import app.lightsky.domain.geoPoint
import app.lightsky.domain.place
import java.net.URLEncoder
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

suspend fun SearchPlaces(http: httpClient, query: String, language: String): List<place> {
    val encodedQuery = URLEncoder.encode(query, "UTF-8")
    val encodedLanguage = URLEncoder.encode(language, "UTF-8")
    val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encodedQuery&count=10&language=$encodedLanguage&format=json"
    return ParsePlaces(http.Get(url))
}

fun ParsePlaces(body: String): List<place> =
    openMeteoJson.decodeFromString<GeocodingDto>(body).results.orEmpty().map { it.toDomain() }

@Serializable
private data class GeocodingDto(val results: List<GeocodingPlaceDto>? = null)

@Serializable
private data class GeocodingPlaceDto(
    val name: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val admin1: String? = null,
    val country: String? = null,
) {
    fun toDomain() = place(
        name = name,
        region = listOfNotNull(admin1, country).filter { it.isNotBlank() }.distinct().joinToString(", ").ifEmpty { null },
        point = geoPoint(latitude, longitude),
    )
}
