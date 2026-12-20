package app.lightsky.data

import app.lightsky.data.net.httpClient
import app.lightsky.domain.geoPoint
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class forecastRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val berlin = geoPoint(52.52, 13.405)
    private val start = Instant.parse("2026-12-07T10:00:00Z")

    private class fakeHttpClient : httpClient {
        var requests = 0
        var failure: IOException? = null

        override suspend fun Get(url: String): String {
            requests++
            failure?.let { throw it }
            return javaClass.getResource("/openmeteo/forecast_berlin.json")!!.readText()
        }
    }

    private class mutableClock(var now: Instant) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
        override fun instant(): Instant = now
    }

    @Test
    fun FreshCopyIsServedWithoutRequest() = runBlocking {
        val http = fakeHttpClient()
        val repository = forecastRepository(http, folder.root, mutableClock(start))
        repository.Forecast(berlin)
        val second = repository.Forecast(berlin)
        assertEquals(1, http.requests)
        assertFalse(second.isStale)
    }

    @Test
    fun ExpiredCopyIsRefreshed() = runBlocking {
        val http = fakeHttpClient()
        val clock = mutableClock(start)
        val repository = forecastRepository(http, folder.root, clock)
        repository.Forecast(berlin)
        clock.now = start.plus(Duration.ofMinutes(16))
        val refreshed = repository.Forecast(berlin)
        assertEquals(2, http.requests)
        assertEquals(clock.now, refreshed.fetchedAt)
    }

    @Test
    fun ForceRefreshBypassesFreshness() = runBlocking {
        val http = fakeHttpClient()
        val repository = forecastRepository(http, folder.root, mutableClock(start))
        repository.Forecast(berlin)
        repository.Forecast(berlin, forceRefresh = true)
        assertEquals(2, http.requests)
    }

    @Test
    fun FailureReturnsStaleCopy() = runBlocking {
        val http = fakeHttpClient()
        val clock = mutableClock(start)
        val repository = forecastRepository(http, folder.root, clock)
        val first = repository.Forecast(berlin)
        clock.now = start.plus(Duration.ofHours(2))
        http.failure = IOException("offline")
        val stale = repository.Forecast(berlin)
        assertTrue(stale.isStale)
        assertEquals(first.value, stale.value)
        assertEquals(first.fetchedAt, stale.fetchedAt)
    }

    @Test
    fun FailureWithoutCacheThrows() {
        val http = fakeHttpClient().apply { failure = IOException("offline") }
        val repository = forecastRepository(http, folder.root, mutableClock(start))
        assertThrows(IOException::class.java) { runBlocking { repository.Forecast(berlin) } }
    }

    @Test
    fun DiskCopySurvivesARestart() = runBlocking {
        val clock = mutableClock(start)
        forecastRepository(fakeHttpClient(), folder.root, clock).Forecast(berlin)
        val http = fakeHttpClient()
        val restarted = forecastRepository(http, folder.root, clock).Forecast(berlin)
        assertEquals(0, http.requests)
        assertEquals(start, restarted.fetchedAt)
        assertEquals(File(folder.root, "forecast").listFiles()!!.size, 1)
    }

    @Test
    fun CachedReadsExpiredDiskCopyWithoutRequest() = runBlocking {
        forecastRepository(fakeHttpClient(), folder.root, mutableClock(start)).Forecast(berlin)
        val http = fakeHttpClient()
        val restarted = forecastRepository(http, folder.root, mutableClock(start.plus(Duration.ofHours(2))))
        assertEquals(start, restarted.Cached(berlin)?.fetchedAt)
        assertEquals(null, restarted.Cached(geoPoint(48.85, 2.35)))
        assertEquals(0, http.requests)
    }

    @Test
    fun ConcurrentCallsForOnePointMakeOneRequest() = runBlocking {
        val http = fakeHttpClient()
        val repository = forecastRepository(http, folder.root, mutableClock(start))
        listOf(async { repository.Forecast(berlin) }, async { repository.Forecast(berlin) }).awaitAll()
        assertEquals(1, http.requests)
    }
}
