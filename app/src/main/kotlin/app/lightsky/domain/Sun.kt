package app.lightsky.domain

import java.time.Instant
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

fun SunElevationDegrees(point: geoPoint, time: Instant): Double {
    val days = time.epochSecond / 86400.0 + 2440587.5 - 2451545.0
    val meanLongitude = Math.toRadians((280.460 + 0.9856474 * days).mod(360.0))
    val meanAnomaly = Math.toRadians((357.528 + 0.9856003 * days).mod(360.0))
    val eclipticLongitude = meanLongitude + Math.toRadians(1.915 * sin(meanAnomaly) + 0.020 * sin(2 * meanAnomaly))
    val obliquity = Math.toRadians(23.439 - 0.0000004 * days)
    val declination = asin(sin(obliquity) * sin(eclipticLongitude))
    val rightAscension = atan2(cos(obliquity) * sin(eclipticLongitude), cos(eclipticLongitude))
    val siderealHours = (18.697374558 + 24.06570982441908 * days).mod(24.0)
    val hourAngle = siderealHours / 24 * 2 * PI + Math.toRadians(point.longitude) - rightAscension
    val latitude = Math.toRadians(point.latitude)
    return Math.toDegrees(asin(sin(latitude) * sin(declination) + cos(latitude) * cos(declination) * cos(hourAngle)))
}
