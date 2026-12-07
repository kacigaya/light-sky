package app.lightsky.data.metno

import app.lightsky.data.net.httpClient
import app.lightsky.data.net.httpException
import app.lightsky.domain.geoPoint
import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class metNoNowcastTest {
    private val oslo = geoPoint(59.913, 10.752)
    private val fixture = javaClass.getResource("/metno/nowcast_oslo.json")!!.readText()

    private class fakeHttp(private val respond: (String) -> String) : httpClient {
        val urls = mutableListOf<String>()

        override suspend fun Get(url: String): String {
            urls += url
            return respond(url)
        }
    }

    @Test
    fun ParsesPrecipitationRatesWhenRadarCoverageIsOk() {
        val points = ParseMetNowcast(fixture)!!
        assertEquals(23, points.size)
        assertEquals("2026-12-07T21:15:00Z", points.first().first.toString())
        assertEquals(0.0, points.first().second, 0.0)
    }

    @Test
    fun NoCoverageMeansNoData() {
        assertNull(ParseMetNowcast(fixture.replace("\"radar_coverage\":\"ok\"", "\"radar_coverage\":\"none\"")))
    }

    @Test
    fun QueriesOsloWithThreeDecimalCoordinates() = runBlocking {
        val http = fakeHttp { fixture }
        assertEquals(23, MetNowcast(http, oslo)!!.size)
        assertEquals(
            listOf("https://api.met.no/weatherapi/nowcast/2.0/complete?lat=59.913&lon=10.752"),
            http.urls,
        )
    }

    @Test
    fun OutsideTheRadarAreaSkipsTheRequest() = runBlocking {
        val http = fakeHttp { fixture }
        assertNull(MetNowcast(http, geoPoint(52.52, 13.405)))
        assertTrue(http.urls.isEmpty())
    }

    @Test
    fun OutOfAreaResponseReturnsNull() = runBlocking {
        val http = fakeHttp { throw httpException(422) }
        assertNull(MetNowcast(http, oslo))
    }

    @Test
    fun NetworkFailureReturnsNull() = runBlocking {
        val http = fakeHttp { throw IOException("offline") }
        assertNull(MetNowcast(http, oslo))
    }
}
