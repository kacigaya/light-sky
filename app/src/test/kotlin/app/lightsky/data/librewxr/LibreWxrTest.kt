package app.lightsky.data.librewxr

import app.lightsky.data.net.binaryClient
import app.lightsky.data.net.httpClient
import app.lightsky.domain.geoPoint
import app.lightsky.domain.radarFrame
import app.lightsky.domain.radarMaps
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class librewxrTest {
    private fun Fixture(name: String) = javaClass.getResource("/librewxr/$name")!!.readText()

    private class fakeHttp(private val body: String) : httpClient {
        override suspend fun Get(url: String): String = body
    }

    @Test
    fun ParsesPastAndNowcastFramesInTimeOrder() = runBlocking {
        val maps = RadarMaps(fakeHttp(Fixture("weather-maps.json")))
        assertEquals("https://api.librewxr.net", maps.host)
        assertEquals(18, maps.radar.size)
        assertEquals(maps.radar.map { it.time }.sorted(), maps.radar.map { it.time })
        assertEquals(12, maps.radar.count { !it.isForecast })
        assertFalse(maps.radar.first().isForecast)
        assertTrue(maps.radar.last().isForecast)
        assertEquals(12, maps.satellite.size)
        assertFalse(maps.satellite.any { it.isForecast })
    }

    @Test
    fun MissingArraysBecomeEmptyLists() = runBlocking {
        val maps = RadarMaps(fakeHttp("""{"host":"https://maps.example","radar":{"past":[{"time":100,"path":"/v2/radar/100"}]}}"""))
        assertEquals(1, maps.radar.size)
        assertTrue(maps.satellite.isEmpty())
    }

    @Test
    fun DropsFramesWithoutAbsolutePath() = runBlocking {
        val maps = RadarMaps(fakeHttp("""{"host":"https://maps.example","radar":{"past":[{"time":1,"path":"x@evil.example/a"},{"time":2,"path":"/v2/radar/2"}]}}"""))
        assertEquals(listOf("/v2/radar/2"), maps.radar.map { it.path })
    }

    @Test
    fun RejectsNonHttpsHost() {
        assertThrows(IOException::class.java) {
            runBlocking { RadarMaps(fakeHttp("""{"host":"http://maps.example","radar":{}}""")) }
        }
    }

    @Test
    fun BuildsTileUrlWithDottedCoordinates() = assertEquals(
        "https://h/v2/radar/1/256/8/13.0/52.52/255/0_0.png",
        TileUrl("https://h", "/v2/radar/1", geoPoint(13.0, 52.520008)),
    )

    @Test
    fun MapsPixelValuesToDbz() {
        assertEquals(-32.0, PixelToDbz(0), 0.0)
        assertEquals(23.0, PixelToDbz(110), 0.0)
    }

    @Test
    fun ConvertsDbzToMarshallPalmerRate() {
        assertEquals(1.0, DbzToRate(23.0), 0.01)
        assertEquals(1.33, DbzToRate(25.0), 0.01)
        assertEquals(11.5, DbzToRate(40.0), 0.1)
        assertEquals(0.0, DbzToRate(0.0), 0.0)
        assertEquals(0.0, DbzToRate(-10.0), 0.0)
    }

    @Test
    fun SampleFrameFetchesTheTileAndSamplesIt() = runBlocking {
        val requested = mutableListOf<String>()
        val binary = binaryClient { url -> requested += url; ByteArray(3) }
        val frame = radarFrame(Instant.EPOCH, "/v2/radar/1", true)
        val maps = radarMaps("https://h", listOf(frame), emptyList())
        assertEquals(2.5, SampleFrame(binary, pngSampler { 2.5 }, maps, frame, geoPoint(13.0, 52.52))!!, 0.0)
        assertEquals(listOf("https://h/v2/radar/1/256/8/13.0/52.52/255/0_0.png"), requested)
    }

    @Test
    fun FailedTileFetchIsSkipped() = runBlocking {
        val binary = binaryClient { throw IOException("offline") }
        val frame = radarFrame(Instant.EPOCH, "/v2/radar/1", true)
        val maps = radarMaps("https://h", listOf(frame), emptyList())
        assertNull(SampleFrame(binary, pngSampler { 2.5 }, maps, frame, geoPoint(13.0, 52.52)))
    }
}
