package app.lightsky.domain

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Test

class sunTest {
    private val equator = geoPoint(0.0, 0.0)
    private val berlin = geoPoint(52.52, 13.405)

    @Test
    fun SunIsOverheadAtEquinoxNoonOnTheEquator() =
        assertEquals(90.0, SunElevationDegrees(equator, Instant.parse("2026-03-20T12:07:00Z")), 1.0)

    @Test
    fun SunIsOnTheHorizonAtEquinoxSunriseOnTheEquator() =
        assertEquals(0.0, SunElevationDegrees(equator, Instant.parse("2026-03-20T06:07:00Z")), 1.0)

    @Test
    fun BerlinSummerSolsticeNoonIsNinetyMinusLatitudePlusTilt() =
        assertEquals(90 - 52.52 + 23.44, SunElevationDegrees(berlin, Instant.parse("2026-06-21T11:08:00Z")), 1.0)

    @Test
    fun BerlinWinterSolsticeNoonIsNinetyMinusLatitudeMinusTilt() =
        assertEquals(90 - 52.52 - 23.44, SunElevationDegrees(berlin, Instant.parse("2026-12-21T11:05:00Z")), 1.0)

    @Test
    fun BerlinWinterSolsticeMidnightIsFarBelowTheHorizon() =
        assertEquals(52.52 - 23.44 - 90, SunElevationDegrees(berlin, Instant.parse("2026-12-21T23:05:00Z")), 1.0)
}
