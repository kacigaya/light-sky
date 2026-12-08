package app.lightsky.data.librewxr

import app.lightsky.domain.alertSeverity
import app.lightsky.domain.geoPoint
import java.time.Instant
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class alertsTest {
    private fun Fixture(name: String) = javaClass.getResource("/librewxr/$name")!!.readText()

    @Test
    fun ParsesRecordedFeatureCollectionSortedByStart() {
        val alerts = ParseAlerts(Fixture("alerts_queensland.json"))
        assertEquals(listOf(Instant.ofEpochSecond(1796652000), Instant.ofEpochSecond(1796662800)), alerts.map { it.start })
        assertEquals(setOf(alertSeverity.Moderate), alerts.map { it.severity }.toSet())
        assertEquals("Queensland: Sunshine Coast Waters and Moreton Bay", alerts[0].regions)
        assertEquals(Instant.ofEpochSecond(1796738400), alerts[0].end)
    }

    @Test
    fun EmptyCollectionHasNoAlerts() {
        assertTrue(ParseAlerts(Fixture("alerts_berlin_empty.json")).isEmpty())
    }

    @Test
    fun NormalisesSeverityTimesTextAndDuplicates() {
        val body = """{"type":"FeatureCollection","features":[
            {"properties":{"title":"Gale","severity":"extreme","time":"2026-12-07T10:00:00+01:00","expires":null,
             "description":"  Strong\n   wind ${"x".repeat(600)}","regions":["North","South"],"uri":"u1"}},
            {"properties":{"title":"Odd","severity":"Bogus","time":1796662800,"description":"","regions":[],"uri":"u2"}},
            {"properties":{"title":"Gale copy","severity":"Extreme","uri":"u1"}}
        ]}"""
        val alerts = ParseAlerts(body)
        assertEquals(listOf("Gale", "Odd"), alerts.map { it.title })
        assertEquals(alertSeverity.Extreme, alerts[0].severity)
        assertEquals(Instant.parse("2026-12-07T09:00:00Z"), alerts[0].start)
        assertEquals(null, alerts[0].end)
        assertEquals(500, alerts[0].description.length)
        assertTrue(alerts[0].description.startsWith("Strong wind x"))
        assertEquals("North, South", alerts[0].regions)
        assertEquals(alertSeverity.Unknown, alerts[1].severity)
    }

    @Test
    fun MergesTranslationsAndRepeatedWarningsInTheAppLanguageInAnyFeedOrder() {
        val dwd = "https://www.dwd.de/DWD/warnungen/cap-feed/de/2.49.0.0.276.0.DWD.PVW"
        val dwdEnglish = "https://www.dwd.de/DWD/warnungen/cap-feed/en/2.49.0.0.276.0.DWD.PVW"
        val features = listOf(
            """{"properties":{"title":"Amtliche WARNUNG vor GLÄTTE","severity":"Minor","time":1796752380,"expires":1796788800,"description":"Es besteht Glättegefahr.","uri":"$dwd.1796752380000.0aaa.DEU.xml"}}""",
            """{"properties":{"title":"Amtliche WARNUNG vor GLÄTTE","severity":"Minor","time":1796752320,"expires":1796788800,"description":"Es besteht Glättegefahr.","uri":"$dwd.1796752320000.5eca.DEU.xml"}}""",
            """{"properties":{"title":"Amtliche WARNUNG vor GLÄTTE","severity":"Minor","time":1796752380,"expires":1796788800,"description":"Es besteht Glättegefahr.","uri":"$dwd.1796752380000.1160.DEU.xml"}}""",
            """{"properties":{"title":"Amtliche WARNUNG vor GLÄTTE","severity":"Minor","time":1796729460,"expires":1796788800,"description":"Es besteht Glättegefahr.","uri":"$dwd.1796729460000.dcbf.DEU.xml"}}""",
            """{"properties":{"title":"Amtliche WARNUNG vor FROST","severity":"Minor","time":1796729460,"expires":1796788800,"description":"Es tritt leichter Frost bis -2 °C auf.","uri":"$dwd.1796729460000.3484.DEU.xml"}}""",
            """{"properties":{"title":"Official WARNING of ICY SURFACES","severity":"Minor","time":1796752380,"expires":1796788800,"description":"There is a risk of icy surfaces (level 1 of 4).","uri":"$dwdEnglish.1796752380000.1160.ENG.xml"}}""",
            """{"properties":{"title":"Official WARNING of FROST","severity":"Minor","time":1796729460,"expires":1796788800,"description":"There is a risk of frost (level 1 of 2).","uri":"$dwdEnglish.1796729460000.3484.ENG.xml"}}""",
        )
        val german = listOf("Amtliche WARNUNG vor FROST", "Amtliche WARNUNG vor GLÄTTE")
        val results = listOf(features, features.reversed()).map { order ->
            val body = """{"type":"FeatureCollection","features":[${order.joinToString(",")}]}"""
            val english = ParseAlerts(body, language = "eng")
            assertEquals(listOf("Official WARNING of FROST", "Official WARNING of ICY SURFACES"), english.map { it.title })
            assertEquals(Instant.ofEpochSecond(1796752380), english[1].start)
            assertEquals(german, ParseAlerts(body, language = "deu").map { it.title })
            val french = ParseAlerts(body, language = "fra")
            assertEquals(german, french.map { it.title })
            assertEquals(Instant.ofEpochSecond(1796752380), french[1].start)
            listOf(english, french, ParseAlerts(body, language = "deu"))
        }
        assertEquals(results[0], results[1])
    }

    @Test
    fun RequestsRoundedCoordinatesOnly() = runBlocking {
        var requested = ""
        val http = object : app.lightsky.data.net.httpClient {
            override suspend fun Get(url: String): String {
                requested = url
                return Fixture("alerts_berlin_empty.json")
            }
        }
        ActiveAlerts(http, geoPoint(-26.5123456, 153.1))
        assertEquals("https://api.librewxr.net/v2/alerts?lat=-26.512&lon=153.1&simplify=1000", requested)
    }
}
