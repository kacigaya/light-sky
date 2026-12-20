package app.lightsky.data

import app.lightsky.data.librewxr.pngSampler
import app.lightsky.data.net.binaryClient
import app.lightsky.data.net.httpClient
import app.lightsky.domain.geoPoint
import app.lightsky.domain.nowcastSource
import app.lightsky.domain.precipitationStep
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.async
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class nowcastRepositoryTest {
    private val berlin = geoPoint(52.52, 13.405)
    private val oslo = geoPoint(59.913, 10.752)
    private val now = Instant.parse("2026-12-07T21:12:34Z")
    private val steps = listOf(precipitationStep(Instant.parse("2026-12-07T21:00:00Z"), 0.5))
    private val allSucceed = pngSampler { 1.0 }

    private class fakeHttp(private val respond: (String) -> String) : httpClient {
        val urls = mutableListOf<String>()

        override suspend fun Get(url: String): String {
            urls += url
            return respond(url)
        }
    }

    private class fakeBinary : binaryClient {
        val urls = mutableListOf<String>()

        override suspend fun GetBytes(url: String): ByteArray {
            urls += url
            yield()
            return url.toByteArray()
        }
    }

    private class mutableClock(var now: Instant) : Clock() {
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
        override fun instant(): Instant = now
    }

    private fun Fixture(name: String) = javaClass.getResource("/$name")!!.readText()

    private fun http(met: String? = null, maps: String? = Fixture("librewxr/weather-maps.json")) = fakeHttp { url ->
        when {
            url.contains("api.met.no") -> met ?: throw IOException("no met")
            url.contains("weather-maps") -> maps ?: throw IOException("no maps")
            else -> throw IOException("unexpected")
        }
    }

    private fun repository(
        http: fakeHttp,
        binary: fakeBinary = fakeBinary(),
        sampler: pngSampler = allSucceed,
        clock: mutableClock = mutableClock(now),
    ) = nowcastRepository(http, binary, sampler, clock)

    @Test
    fun UsesMetNorwayInsideItsArea() = runBlocking {
        val binary = fakeBinary()
        val result = repository(http(met = Fixture("metno/nowcast_oslo.json")), binary).Nowcast(oslo, steps)!!
        assertEquals(nowcastSource.MetNorway, result.source)
        assertEquals(61, result.ratesMmPerHour.size)
        assertTrue(binary.urls.isEmpty())
    }

    @Test
    fun FallsBackToLibreWxrWhenMetNorwayFails() = runBlocking {
        val binary = fakeBinary()
        val result = repository(http(met = null), binary).Nowcast(oslo, steps)!!
        assertEquals(nowcastSource.LibreWxr, result.source)
        assertEquals(7, binary.urls.size)
    }

    @Test
    fun UsesLibreWxrOutsideMetNorwayAndSamplesNewestPastAndNowcastFrames() = runBlocking {
        val binary = fakeBinary()
        val result = repository(http(), binary).Nowcast(berlin, steps)!!
        assertEquals(nowcastSource.LibreWxr, result.source)
        assertEquals(61, result.ratesMmPerHour.size)
        assertTrue(result.ratesMmPerHour.all { it == 1f })
        assertEquals(7, binary.urls.size)
        assertTrue(binary.urls.any { it.contains("/v2/radar/1796677800/") })
        assertTrue(binary.urls.any { it.contains("/v2/radar/1796681400/") })
    }

    @Test
    fun SingleSuccessfulSampleFallsThroughToOpenMeteo() = runBlocking {
        val sampler = pngSampler { png -> 1.0.takeIf { String(png).contains("/v2/radar/1796677800/") } }
        val result = repository(http(), sampler = sampler).Nowcast(berlin, steps)!!
        assertEquals(nowcastSource.OpenMeteo, result.source)
    }

    @Test
    fun MissingRadarUsesOpenMeteo() = runBlocking {
        val result = repository(http(maps = null)).Nowcast(berlin, steps)!!
        assertEquals(nowcastSource.OpenMeteo, result.source)
        assertEquals(61, result.ratesMmPerHour.size)
    }

    @Test
    fun MalformedRadarIndexDoesNotThrow() = runBlocking {
        val result = repository(http(maps = "{not json")).Nowcast(berlin, steps)!!
        assertEquals(nowcastSource.OpenMeteo, result.source)
    }

    @Test
    fun ReturnsNullWithoutAnySource() = runBlocking {
        assertNull(repository(http(maps = null)).Nowcast(berlin, emptyList()))
    }

    @Test
    fun ResultsAreCachedPerPointForFiveMinutes() = runBlocking {
        val server = http()
        val binary = fakeBinary()
        val clock = mutableClock(now)
        val subject = repository(server, binary, clock = clock)
        subject.Nowcast(berlin, steps)
        subject.Nowcast(berlin, steps)
        assertEquals(1, server.urls.size)
        assertEquals(7, binary.urls.size)
        clock.now = now.plus(Duration.ofMinutes(6))
        subject.Nowcast(berlin, steps)
        assertEquals(2, server.urls.size)
        assertEquals(14, binary.urls.size)
    }

    @Test
    fun ConcurrentCallsForOnePointSampleOnce() = runBlocking {
        val server = http()
        val binary = fakeBinary()
        val subject = repository(server, binary)
        listOf(async { subject.Nowcast(berlin, steps) }, async { subject.Nowcast(berlin, steps) }).awaitAll()
        assertEquals(1, server.urls.size)
        assertEquals(7, binary.urls.size)
    }

    @Test
    fun CachedNowcastStartsAtTheCurrentMinute() = runBlocking {
        val clock = mutableClock(now)
        val subject = repository(http(), clock = clock)
        subject.Nowcast(berlin, steps)
        clock.now = now.plus(Duration.ofMinutes(2))
        val result = subject.Nowcast(berlin, steps)!!
        assertEquals(Instant.parse("2026-12-07T21:14:00Z"), result.start)
    }

    @Test
    fun MapsAreCachedAndNullOnFailure() = runBlocking {
        val server = http()
        val subject = repository(server)
        assertEquals("https://api.librewxr.net", subject.Maps()!!.host)
        subject.Maps()
        assertEquals(1, server.urls.size)
        assertNull(repository(http(maps = null)).Maps())
    }
}
