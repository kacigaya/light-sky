package app.lightsky.data

import app.lightsky.data.net.httpClient
import app.lightsky.data.openmeteo.AirQualityUrl
import app.lightsky.data.openmeteo.ParseAirQuality
import app.lightsky.data.openmeteo.RoundedCoordinate
import app.lightsky.data.openmeteo.openMeteoJson
import app.lightsky.domain.airQuality
import app.lightsky.domain.cached
import app.lightsky.domain.geoPoint
import java.io.File
import java.time.Clock
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable
private data class airQualityCacheEntry(val fetchedAtMillis: Long, val body: String)

class airQualityRepository(
    private val http: httpClient,
    private val cacheDir: File,
    private val clock: Clock,
) {
    private val mutex = Mutex()
    private val memory = HashMap<String, cached<airQuality>>()
    private val freshFor = Duration.ofMinutes(60)

    suspend fun AirQuality(point: geoPoint, forceRefresh: Boolean = false): cached<airQuality>? =
        withContext(Dispatchers.IO) { mutex.withLock { Load(point, forceRefresh) } }

    private suspend fun Load(point: geoPoint, forceRefresh: Boolean): cached<airQuality>? {
        val key = "${RoundedCoordinate(point.latitude)}_${RoundedCoordinate(point.longitude)}"
        val known = memory[key] ?: ReadDisk(point, key)
        if (known != null && !forceRefresh && Duration.between(known.fetchedAt, clock.instant()) < freshFor) {
            return known
        }
        val body: String
        val value: airQuality
        val fetchedAt: Instant
        try {
            body = http.Get(AirQualityUrl(point))
            fetchedAt = clock.instant()
            value = ParseAirQuality(point, body)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            return known?.copy(isStale = true)
        }
        if (value.hourly.isEmpty()) return known?.copy(isStale = true)
        WriteDisk(key, body, fetchedAt)
        return cached(value, fetchedAt, isStale = false).also { memory[key] = it }
    }

    private fun CacheFile(key: String) = File(cacheDir, "air/$key.json")

    private fun ReadDisk(point: geoPoint, key: String): cached<airQuality>? = runCatching {
        val entry = openMeteoJson.decodeFromString<airQualityCacheEntry>(CacheFile(key).readText())
        val fetchedAt = Instant.ofEpochMilli(entry.fetchedAtMillis)
        cached(ParseAirQuality(point, entry.body), fetchedAt, isStale = false)
    }.getOrNull()?.takeIf { it.value.hourly.isNotEmpty() }

    private fun WriteDisk(key: String, body: String, fetchedAt: Instant) {
        runCatching {
            val file = CacheFile(key)
            file.parentFile?.mkdirs()
            file.writeText(openMeteoJson.encodeToString(airQualityCacheEntry(fetchedAt.toEpochMilli(), body)))
        }
    }
}
