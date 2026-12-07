package app.lightsky.ui

import app.lightsky.domain.appSettings
import app.lightsky.domain.precipitationUnit
import app.lightsky.domain.temperatureUnit
import app.lightsky.domain.windUnit
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

fun FormatTemperature(celsius: Double, unit: temperatureUnit): String {
    val value = if (unit == temperatureUnit.Fahrenheit) celsius * 9 / 5 + 32 else celsius
    return "${value.roundToInt()}°"
}

fun FormatSpeed(kmh: Double, unit: windUnit): String = when (unit) {
    windUnit.KilometersPerHour -> "${kmh.roundToInt()} km/h"
    windUnit.MilesPerHour -> "${(kmh / 1.609344).roundToInt()} mph"
    windUnit.MetersPerSecond -> "${(kmh / 3.6).roundToInt()} m/s"
    windUnit.Knots -> "${(kmh / 1.852).roundToInt()} kn"
}

fun SpeedNumber(kmh: Double, unit: windUnit): Int = when (unit) {
    windUnit.KilometersPerHour -> kmh
    windUnit.MilesPerHour -> kmh / 1.609344
    windUnit.MetersPerSecond -> kmh / 3.6
    windUnit.Knots -> kmh / 1.852
}.roundToInt()

fun FormatPrecipitation(mm: Double, unit: precipitationUnit): String =
    if (unit == precipitationUnit.Inches) "%.2f in".format(Locale.ROOT, mm / 25.4) else "%.1f mm".format(Locale.ROOT, mm)

fun FormatDistance(meters: Double, settings: appSettings): String =
    if (settings.wind == windUnit.MilesPerHour) "${(meters / 1609.344).roundToInt()} mi" else "${(meters / 1000).roundToInt()} km"

fun CompassLabel(degrees: Int): String =
    listOf("North", "Northeast", "East", "Southeast", "South", "Southwest", "West", "Northwest")[Math.floorMod(((degrees + 22.5) / 45).toInt(), 8)]

fun UvLabel(uv: Double) = when {
    uv < 3 -> "Low"
    uv < 6 -> "Moderate"
    uv < 8 -> "High"
    uv < 11 -> "Very high"
    else -> "Extreme"
}

fun VisibilityLabel(meters: Double) = when {
    meters >= 10_000 -> "Clear"
    meters >= 4_000 -> "Light haze"
    meters >= 1_000 -> "Haze"
    else -> "Fog"
}

fun ClockText(instant: Instant, zone: ZoneId, is24Hour: Boolean): String =
    instant.atZone(zone).format(DateTimeFormatter.ofPattern(if (is24Hour) "HH:mm" else "h:mm a", Locale.getDefault()))

fun HourText(instant: Instant, zone: ZoneId, is24Hour: Boolean): String =
    instant.atZone(zone).format(DateTimeFormatter.ofPattern(if (is24Hour) "HH" else "h a", Locale.getDefault()))

fun DayText(date: LocalDate, today: LocalDate): String = when (date) {
    today -> "Today"
    else -> date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
}

fun RelativeDay(instant: Instant, zone: ZoneId, today: LocalDate = LocalDate.now(zone)): String {
    val date = instant.atZone(zone).toLocalDate()
    return when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
    }
}
