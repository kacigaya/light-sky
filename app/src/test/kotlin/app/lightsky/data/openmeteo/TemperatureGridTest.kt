package app.lightsky.data.openmeteo

import app.lightsky.domain.geoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class temperatureGridTest {
    private val berlin = geoPoint(52.517, 13.389)

    private fun Fixture(name: String) = javaClass.getResource("/openmeteo/$name")!!.readText()

    @Test
    fun SnapsDefaultGridToQuarterDegrees() {
        val points = GridPoints(berlin)
        assertEquals(49, points.size)
        assertTrue(points.all { it.latitude / 0.25 % 1 == 0.0 && it.longitude / 0.25 % 1 == 0.0 })
        assertTrue(geoPoint(52.5, 13.5) in points)
    }

    @Test
    fun ParsesArrayResponseOnRequestedGrid() {
        val points = GridPoints(berlin)
        val temperatures = ParseTemperatureGrid(points, Fixture("grid_berlin.json"))
        assertEquals(49, temperatures.size)
        assertTrue(temperatures.all { it.temperatureC in -40.0..50.0 })
        assertEquals(geoPoint(51.75, 12.75), temperatures.first().point)
    }

    @Test
    fun ParsesSingleObjectResponse() {
        val body = """{"latitude":52.5,"longitude":13.5,"current":{"time":"2026-12-07T21:15","temperature_2m":1.2}}"""
        assertEquals(
            listOf(gridTemperature(geoPoint(52.5, 13.5), 1.2)),
            ParseTemperatureGrid(listOf(geoPoint(52.5, 13.5)), body),
        )
    }

    @Test
    fun SkipsNullTemperatures() {
        val body = """[{"latitude":52.5,"current":{"temperature_2m":null}},{"latitude":52.75,"current":{"temperature_2m":3.0}}]"""
        assertEquals(
            listOf(gridTemperature(geoPoint(52.75, 13.5), 3.0)),
            ParseTemperatureGrid(listOf(geoPoint(52.5, 13.5), geoPoint(52.75, 13.5)), body),
        )
    }
}
