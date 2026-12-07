package app.lightsky.ui

import app.lightsky.domain.geoPoint
import app.lightsky.domain.place
import app.lightsky.domain.temperatureUnit
import app.lightsky.domain.windUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class formatTest {
    private fun Place(name: String, region: String?) = place(name, region, geoPoint(0.0, 0.0))

    @Test
    fun TitleDropsRepeatedRegion() = assertEquals("Berlin", PlaceTitle(Place("Berlin", "State of Berlin, Germany")))

    @Test
    fun TitleKeepsDistinctArea() = assertEquals("Kreuzberg, Berlin", PlaceTitle(Place("Kreuzberg", "Berlin")))

    @Test
    fun TitleForDeviceLocation() = assertEquals("Current location", PlaceTitle(null))

    @Test
    fun Fahrenheit() = assertEquals("57°", FormatTemperature(14.0, temperatureUnit.Fahrenheit))

    @Test
    fun RoundsNegativeTemperatures() = assertEquals("-2°", FormatTemperature(-1.6, temperatureUnit.Celsius))

    @Test
    fun WindUnits() {
        assertEquals("11 mph", FormatSpeed(18.0, windUnit.MilesPerHour))
        assertEquals("5 m/s", FormatSpeed(18.0, windUnit.MetersPerSecond))
        assertEquals("10 kn", FormatSpeed(18.0, windUnit.Knots))
    }

    @Test
    fun CompassWrapsAround() {
        assertEquals("North", CompassLabel(355))
        assertEquals("Southwest", CompassLabel(225))
    }
}
