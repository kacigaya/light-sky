package app.lightsky.data

import app.lightsky.data.net.httpClient
import app.lightsky.data.openmeteo.ArchiveUrl
import app.lightsky.data.openmeteo.Ensemble
import app.lightsky.data.openmeteo.NormalFor
import app.lightsky.data.openmeteo.ParsePastDays
import app.lightsky.data.openmeteo.PastDays
import app.lightsky.data.openmeteo.RoundedCoordinate
import app.lightsky.data.openmeteo.openMeteoJson
import app.lightsky.domain.cached
import app.lightsky.domain.climateNormal
import app.lightsky.domain.forecastUncertainty
import app.lightsky.domain.geoPoint
import app.lightsky.domain.pastDay
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.DateTimeException
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable

@Serializable
private data class archiveCacheEntry(val fetchedAtMillis: Long, val body: String)

class insightsRepository(
    private val http: httpClient,
    private val cacheDir: File,
    private val clock: Clock,
) {
    private val ensembleMutex = Mutex()
    private val archiveMutex = Mutex()
    private val uncertainty = HashMap<String, cached<forecastUncertainty>>()
    private val archive = HashMap<String, cached<List<pastDay>>>()
    private val uncertaintyFreshFor = Duration.ofHours(1)
    private val archiveFreshFor = Duration.ofDays(30)

    suspend fun Uncertainty(point: geoPoint): forecastUncertainty? = Guard {
        ensembleMutex.withLock {
            val key = KeyOf(point)
            val known = uncertainty[key]
            if (known != null && Duration.between(known.fetchedAt, clock.instant()) < uncertaintyFreshFor) {
                known.value
            } else {
                Ensemble(http, point).also { uncertainty[key] = cached(it, clock.instant(), isStale = false) }
            }
        }
    }

    suspend fun Normal(point: geoPoint, date: LocalDate): climateNormal? = Guard {
        archiveMutex.withLock { ThirtyYears(point)?.let { NormalFor(it, date) } }
    }

    suspend fun Past(point: geoPoint, date: LocalDate): pastDay? {
        if (!date.isBefore(LocalDate.now(clock).minusDays(5))) return null
        return Guard { PastDays(http, point, date, date).firstOrNull { it.date == date } }
    }

    private suspend fun ThirtyYears(point: geoPoint): List<pastDay>? {
        val key = KeyOf(point)
        val known = archive[key] ?: ReadDisk(key)?.also { archive[key] = it }
        val now = clock.instant()
        if (known != null && Duration.between(known.fetchedAt, now) < archiveFreshFor) return known.value
        val year = LocalDate.now(clock).year
        val body = try {
            http.Get(ArchiveUrl(point, LocalDate.of(year - 30, 1, 1), LocalDate.of(year - 1, 12, 31)))
        } catch (error: IOException) {
            return known?.value
        }
        val days = ParsePastDays(body)
        WriteDisk(key, body, now)
        archive[key] = cached(days, now, isStale = false)
        return days
    }

    private fun CacheFile(key: String) = File(cacheDir, "archive/$key.json")

    private fun ReadDisk(key: String): cached<List<pastDay>>? = runCatching {
        val entry = openMeteoJson.decodeFromString<archiveCacheEntry>(CacheFile(key).readText())
        cached(ParsePastDays(entry.body), Instant.ofEpochMilli(entry.fetchedAtMillis), isStale = false)
    }.getOrNull()

    private fun WriteDisk(key: String, body: String, fetchedAt: Instant) {
        runCatching {
            val file = CacheFile(key)
            file.parentFile?.mkdirs()
            file.writeText(openMeteoJson.encodeToString(archiveCacheEntry(fetchedAt.toEpochMilli(), body)))
        }
    }

    private fun KeyOf(point: geoPoint) = "${RoundedCoordinate(point.latitude)}_${RoundedCoordinate(point.longitude)}"

    private suspend fun <T> Guard(block: suspend () -> T?): T? = try {
        withContext(Dispatchers.IO) { block() }
    } catch (error: IOException) {
        null
    } catch (error: SerializationException) {
        null
    } catch (error: IllegalArgumentException) {
        null
    } catch (error: DateTimeException) {
        null
    }
}
