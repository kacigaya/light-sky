package app.lightsky.data

import app.lightsky.data.net.httpClient
import app.lightsky.domain.geoPoint
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class insightsRepositoryTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val berlin = geoPoint(52.52, 13.405)
    private val start = Instant.parse("2026-12-07T10:00:00Z")

    private class fakeHttpClient : httpClient {
        val urls = mutableListOf<String>()
        var failure: IOException? = null

        override suspend fun Get(url: String): String {
            urls += url
            failure?.let { throw it }
            val name = if (url.contains("ensemble-api")) "ensemble_berlin.json" else "archive_berlin_3y.json"
            return javaClass.getResource("/openmeteo/$name")!!.readText()
        }
    }

    private class mutableClock(var now: Instant) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
        override fun instant(): Instant = now
    }

    @Test
    fun UncertaintyIsCachedForAnHour() = runBlocking {
        val http = fakeHttpClient()
        val clock = mutableClock(start)
        val repository = insightsRepository(http, folder.root, clock)
        assertNotNull(repository.Uncertainty(berlin))
        repository.Uncertainty(berlin)
        assertEquals(1, http.urls.size)
        clock.now = start.plus(Duration.ofMinutes(61))
        repository.Uncertainty(berlin)
        assertEquals(2, http.urls.size)
    }

    @Test
    fun UncertaintyFailureIsNull() = runBlocking {
        val http = fakeHttpClient().apply { failure = IOException("offline") }
        assertNull(insightsRepository(http, folder.root, mutableClock(start)).Uncertainty(berlin))
    }

    @Test
    fun NormalUsesThirtyYearsAndSurvivesRestartFromDisk() = runBlocking {
        val http = fakeHttpClient()
        val date = LocalDate.of(2026, 7, 1)
        val normal = insightsRepository(http, folder.root, mutableClock(start)).Normal(berlin, date)
        assertNotNull(normal)
        assertEquals(1, http.urls.size)
        assertEquals(true, http.urls.single().contains("start_date=1996-01-01&end_date=2025-12-31"))
        insightsRepository(http, folder.root, mutableClock(start)).Normal(berlin, date)
        assertEquals(1, http.urls.size)
    }

    @Test
    fun ExpiredNormalFallsBackToStaleCopyWhenOffline() = runBlocking {
        val http = fakeHttpClient()
        val clock = mutableClock(start)
        val repository = insightsRepository(http, folder.root, clock)
        val date = LocalDate.of(2026, 7, 1)
        assertNotNull(repository.Normal(berlin, date))
        clock.now = start.plus(Duration.ofDays(31))
        http.failure = IOException("offline")
        assertNotNull(insightsRepository(http, folder.root, clock).Normal(berlin, date))
    }

    @Test
    fun NormalFailureWithoutCacheIsNull() = runBlocking {
        val http = fakeHttpClient().apply { failure = IOException("offline") }
        assertNull(insightsRepository(http, folder.root, mutableClock(start)).Normal(berlin, LocalDate.of(2026, 7, 1)))
    }

    @Test
    fun PastDayRequiresFiveDaysOfArchiveDelay() = runBlocking {
        val http = fakeHttpClient()
        val repository = insightsRepository(http, folder.root, mutableClock(Instant.parse("2025-01-10T12:00:00Z")))
        assertNull(repository.Past(berlin, LocalDate.of(2025, 1, 5)))
        assertNull(repository.Past(berlin, LocalDate.of(2025, 1, 11)))
        assertEquals(0, http.urls.size)
        assertEquals(LocalDate.of(2024, 12, 31), repository.Past(berlin, LocalDate.of(2024, 12, 31))?.date)
        assertEquals(1, http.urls.size)
    }
}
