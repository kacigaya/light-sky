package app.lightsky.ui

import app.lightsky.domain.geoPoint
import app.lightsky.domain.place
import app.lightsky.domain.precipitationUnit
import app.lightsky.domain.temperatureUnit
import app.lightsky.domain.windUnit
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rGB")
class formatTest {
    private val res get() = RuntimeEnvironment.getApplication().resources

    private fun Place(name: String, region: String?) = place(name, region, geoPoint(0.0, 0.0))

    @Test
    fun TitleDropsRepeatedRegion() = assertEquals("Berlin", PlaceTitle(res, Place("Berlin", "State of Berlin, Germany")))

    @Test
    fun TitleKeepsDistinctArea() = assertEquals("Kreuzberg, Berlin", PlaceTitle(res, Place("Kreuzberg", "Berlin")))

    @Test
    fun TitleForDeviceLocation() = assertEquals("Current location", PlaceTitle(res, null))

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
    fun PrecipitationUsesTheLocaleDecimalSeparator() {
        assertEquals("1.5 mm", FormatPrecipitation(1.5, precipitationUnit.Millimeters))
        assertEquals("0.06 in", FormatPrecipitation(1.5, precipitationUnit.Inches))
    }

    @Test
    fun CompassWrapsAround() {
        assertEquals("North", CompassLabel(res, 355))
        assertEquals("Southwest", CompassLabel(res, 225))
    }
}
