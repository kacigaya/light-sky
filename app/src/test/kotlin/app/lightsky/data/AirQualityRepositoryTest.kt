package app.lightsky.data

import app.lightsky.data.net.httpClient
import app.lightsky.domain.geoPoint
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class airQualityRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val berlin = geoPoint(52.52, 13.405)
    private val start = Instant.parse("2026-12-07T10:00:00Z")

    private class fakeHttpClient : httpClient {
        var requests = 0
        var failure: IOException? = null
        var body: String = javaClass.getResource("/openmeteo/air_quality_berlin.json")!!.readText()

        override suspend fun Get(url: String): String {
            requests++
            failure?.let { throw it }
            return body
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
        val clock = mutableClock(start)
        val repository = airQualityRepository(http, folder.root, clock)
        repository.AirQuality(berlin)
        clock.now = start.plus(Duration.ofMinutes(59))
        val second = repository.AirQuality(berlin)!!
        assertEquals(1, http.requests)
        assertFalse(second.isStale)
        assertEquals(48, second.value.hourly.size)
    }

    @Test
    fun ExpiredOrForcedCopyIsRefreshed() = runBlocking {
        val http = fakeHttpClient()
        val clock = mutableClock(start)
        val repository = airQualityRepository(http, folder.root, clock)
        repository.AirQuality(berlin)
        repository.AirQuality(berlin, forceRefresh = true)
        clock.now = start.plus(Duration.ofMinutes(61))
        assertEquals(clock.now, repository.AirQuality(berlin)!!.fetchedAt)
        assertEquals(3, http.requests)
    }

    @Test
    fun FailureReturnsStaleCopy() = runBlocking {
        val http = fakeHttpClient()
        val clock = mutableClock(start)
        val first = airQualityRepository(http, folder.root, clock).AirQuality(berlin)!!
        clock.now = start.plus(Duration.ofHours(2))
        http.failure = IOException("offline")
        val stale = airQualityRepository(http, folder.root, clock).AirQuality(berlin)!!
        assertTrue(stale.isStale)
        assertEquals(first.value, stale.value)
        assertEquals(first.fetchedAt, stale.fetchedAt)
    }

    @Test
    fun FailureWithoutCacheReturnsNull() = runBlocking {
        val http = fakeHttpClient().apply { failure = IOException("offline") }
        assertNull(airQualityRepository(http, folder.root, mutableClock(start)).AirQuality(berlin))
    }

    @Test
    fun BadOrEmptyBodyWithoutCacheReturnsNull() = runBlocking {
        val repository = airQualityRepository(fakeHttpClient().apply { body = "not json" }, folder.root, mutableClock(start))
        assertNull(repository.AirQuality(berlin))
        val empty = airQualityRepository(fakeHttpClient().apply { body = """{"hourly":{"time":[]}}""" }, folder.root, mutableClock(start))
        assertNull(empty.AirQuality(berlin))
    }
}
