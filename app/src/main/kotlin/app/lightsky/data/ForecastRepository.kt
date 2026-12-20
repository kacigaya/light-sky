package app.lightsky.data

import app.lightsky.data.net.httpClient
import app.lightsky.data.openmeteo.ForecastUrl
import app.lightsky.data.openmeteo.ParseForecast
import app.lightsky.data.openmeteo.RoundedCoordinate
import app.lightsky.data.openmeteo.openMeteoJson
import app.lightsky.domain.cached
import app.lightsky.domain.forecast
import app.lightsky.domain.geoPoint
import java.io.File
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable
private data class forecastCacheEntry(val fetchedAtMillis: Long, val body: String)

class forecastRepository(
    private val http: httpClient,
    private val cacheDir: File,
    private val clock: Clock,
) {
    private val mutex = Mutex()
    private val memory = ConcurrentHashMap<String, cached<forecast>>()
    private val freshFor = Duration.ofMinutes(15)

    suspend fun Forecast(point: geoPoint, forceRefresh: Boolean = false): cached<forecast> =
        withContext(Dispatchers.IO) { mutex.withLock { Load(point, forceRefresh) } }

    suspend fun Cached(point: geoPoint): cached<forecast>? = withContext(Dispatchers.IO) {
        val key = KeyOf(point)
        memory[key] ?: ReadDisk(point, key)
    }

    private fun KeyOf(point: geoPoint) = "${RoundedCoordinate(point.latitude)}_${RoundedCoordinate(point.longitude)}"

    private suspend fun Load(point: geoPoint, forceRefresh: Boolean): cached<forecast> {
        val key = KeyOf(point)
        val known = memory[key] ?: ReadDisk(point, key)
        if (known != null && !forceRefresh && Duration.between(known.fetchedAt, clock.instant()) < freshFor) {
            return known
        }
        val body: String
        val value: forecast
        val fetchedAt: Instant
        try {
            body = http.Get(ForecastUrl(point))
            fetchedAt = clock.instant()
            value = ParseForecast(point, body, fetchedAt)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            return known?.copy(isStale = true) ?: throw error
        }
        WriteDisk(key, body, fetchedAt)
        return cached(value, fetchedAt, isStale = false).also { memory[key] = it }
    }

    private fun CacheFile(key: String) = File(cacheDir, "forecast/$key.json")

    private fun ReadDisk(point: geoPoint, key: String): cached<forecast>? = runCatching {
        val entry = openMeteoJson.decodeFromString<forecastCacheEntry>(CacheFile(key).readText())
        val fetchedAt = Instant.ofEpochMilli(entry.fetchedAtMillis)
        cached(ParseForecast(point, entry.body, fetchedAt), fetchedAt, isStale = false)
    }.getOrNull()

    private fun WriteDisk(key: String, body: String, fetchedAt: Instant) {
        runCatching {
            val file = CacheFile(key)
            file.parentFile?.mkdirs()
            file.writeText(openMeteoJson.encodeToString(forecastCacheEntry(fetchedAt.toEpochMilli(), body)))
        }
    }
}
