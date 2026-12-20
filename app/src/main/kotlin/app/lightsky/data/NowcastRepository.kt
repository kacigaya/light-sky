package app.lightsky.data

import app.lightsky.data.librewxr.RadarMaps
import app.lightsky.data.librewxr.SampleFrame
import app.lightsky.data.librewxr.pngSampler
import app.lightsky.data.metno.MetNowcast
import app.lightsky.data.net.binaryClient
import app.lightsky.data.net.httpClient
import app.lightsky.data.openmeteo.RoundedCoordinate
import app.lightsky.domain.cached
import app.lightsky.domain.geoPoint
import app.lightsky.domain.nowcast
import app.lightsky.domain.nowcastSource
import app.lightsky.domain.precipitationStep
import app.lightsky.domain.radarMaps
import java.io.IOException
import java.time.Clock
import java.time.DateTimeException
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.SerializationException

fun MinuteSeries(points: List<Pair<Instant, Double>>, start: Instant): List<Float> {
    val base = start.truncatedTo(ChronoUnit.MINUTES)
    val sorted = points.sortedBy { it.first }
    return (0..60).map { minute -> RateAt(sorted, base.plusSeconds(minute * 60L)).toFloat() }
}

fun MinutelyFallback(steps: List<precipitationStep>, start: Instant): List<Float>? {
    if (steps.isEmpty()) return null
    val points = steps.map { it.start.plus(Duration.ofMinutes(15).dividedBy(2)) to it.precipitationMm * 4 }
    return MinuteSeries(points, start)
}

private fun RateAt(points: List<Pair<Instant, Double>>, time: Instant): Double {
    val index = points.indexOfLast { it.first <= time }
    return when {
        points.isEmpty() -> 0.0
        index < 0 -> points.first().second
        index == points.lastIndex -> points[index].second
        else -> {
            val (from, fromRate) = points[index]
            val (to, toRate) = points[index + 1]
            val fraction = Duration.between(from, time).toMillis().toDouble() / Duration.between(from, to).toMillis()
            fromRate + (toRate - fromRate) * fraction
        }
    }
}

private data class pointSample(val source: nowcastSource?, val points: List<Pair<Instant, Double>>)

class nowcastRepository(
    private val http: httpClient,
    private val binary: binaryClient,
    private val sampler: pngSampler,
    private val clock: Clock,
) {
    private val samples = ConcurrentHashMap<String, cached<pointSample>>()
    private val sampleMutex = Mutex()
    @Volatile private var mapsCache: cached<radarMaps>? = null
    private val freshFor = Duration.ofMinutes(5)

    suspend fun Maps(): radarMaps? {
        mapsCache?.takeIf { Fresh(it.fetchedAt) }?.let { return it.value }
        val maps = Guarded { RadarMaps(http) } ?: return null
        mapsCache = cached(maps, clock.instant(), isStale = false)
        return maps
    }

    suspend fun Nowcast(point: geoPoint, minutely15: List<precipitationStep>): nowcast? {
        val now = clock.instant().truncatedTo(ChronoUnit.MINUTES)
        val key = "${RoundedCoordinate(point.latitude)}_${RoundedCoordinate(point.longitude)}"
        val sample = sampleMutex.withLock {
            samples[key]?.takeIf { Fresh(it.fetchedAt) } ?: Sample(point).also { samples[key] = it }
        }
        sample.value.source?.let { return nowcast(now, MinuteSeries(sample.value.points, now), it) }
        val fallback = MinutelyFallback(minutely15, now) ?: return null
        return nowcast(now, fallback, nowcastSource.OpenMeteo)
    }

    private suspend fun Sample(point: geoPoint): cached<pointSample> {
        val met = Guarded { MetNowcast(http, point) }?.takeIf { it.isNotEmpty() }
        val value = met?.let { pointSample(nowcastSource.MetNorway, it) }
            ?: Guarded { RadarPoints(point) }?.let { pointSample(nowcastSource.LibreWxr, it) }
            ?: pointSample(null, emptyList())
        return cached(value, clock.instant(), isStale = false)
    }

    private suspend fun RadarPoints(point: geoPoint): List<Pair<Instant, Double>>? {
        val maps = Maps() ?: return null
        val frames = listOfNotNull(maps.radar.lastOrNull { !it.isForecast }) + maps.radar.filter { it.isForecast }
        val results = coroutineScope {
            frames.map { frame -> async { frame to SampleFrame(binary, sampler, maps, frame, point) } }.awaitAll()
        }
        val points = results.mapNotNull { (frame, rate) -> rate?.let { frame.time to it } }
        val hasForecast = results.any { (frame, rate) -> frame.isForecast && rate != null }
        return points.takeIf { points.size >= 2 && hasForecast }
    }

    private fun Fresh(fetchedAt: Instant) = Duration.between(fetchedAt, clock.instant()) < freshFor

    private suspend fun <T> Guarded(block: suspend () -> T): T? = try {
        block()
    } catch (error: IOException) {
        null
    } catch (error: SerializationException) {
        null
    } catch (error: DateTimeException) {
        null
    }
}
