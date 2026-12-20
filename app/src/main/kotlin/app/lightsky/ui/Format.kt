package app.lightsky.ui

import android.content.res.Resources
import app.lightsky.R
import app.lightsky.domain.appSettings
import app.lightsky.domain.precipitationUnit
import app.lightsky.domain.temperatureUnit
import app.lightsky.domain.windUnit
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.concurrent.ConcurrentHashMap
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
    if (unit == precipitationUnit.Inches) "%.2f in".format(mm / 25.4) else "%.1f mm".format(mm)

fun FormatRate(mmPerHour: Float, unit: precipitationUnit): String =
    if (unit == precipitationUnit.Inches) "%.2f in/h".format(mmPerHour / 25.4f) else "%.1f mm/h".format(mmPerHour)

fun FormatDistance(meters: Double, settings: appSettings): String =
    if (settings.wind == windUnit.MilesPerHour) "${(meters / 1609.344).roundToInt()} mi" else "${(meters / 1000).roundToInt()} km"

fun CompassLabel(res: Resources, degrees: Int): String =
    res.getStringArray(R.array.compass)[Math.floorMod(((degrees + 22.5) / 45).toInt(), 8)]

fun UvLabel(res: Resources, uv: Double): String = res.getStringArray(R.array.uv_levels)[
    when {
        uv < 3 -> 0
        uv < 6 -> 1
        uv < 8 -> 2
        uv < 11 -> 3
        else -> 4
    },
]

fun VisibilityLabel(res: Resources, meters: Double): String = res.getStringArray(R.array.visibility_levels)[
    when {
        meters >= 10_000 -> 0
        meters >= 4_000 -> 1
        meters >= 1_000 -> 2
        else -> 3
    },
]

private val formatters = ConcurrentHashMap<Pair<String, Locale>, DateTimeFormatter>()

private fun Formatter(pattern: String): DateTimeFormatter =
    Locale.getDefault().let { locale -> formatters.getOrPut(pattern to locale) { DateTimeFormatter.ofPattern(pattern, locale) } }

fun ClockText(instant: Instant, zone: ZoneId, is24Hour: Boolean): String =
    instant.atZone(zone).format(Formatter(if (is24Hour) "HH:mm" else "h:mm a"))

fun MinuteText(minuteOfDay: Int, is24Hour: Boolean): String =
    LocalTime.of(minuteOfDay / 60 % 24, minuteOfDay % 60).format(Formatter(if (is24Hour) "HH:mm" else "h:mm a"))

fun HourText(instant: Instant, zone: ZoneId, is24Hour: Boolean): String =
    instant.atZone(zone).format(Formatter(if (is24Hour) "HH" else "h a"))

fun DayText(res: Resources, date: LocalDate, today: LocalDate): String = when (date) {
    today -> res.getString(R.string.today)
    else -> date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
}

fun RelativeDay(res: Resources, instant: Instant, zone: ZoneId, today: LocalDate = LocalDate.now(zone)): String {
    val date = instant.atZone(zone).toLocalDate()
    return when (date) {
        today -> res.getString(R.string.today)
        today.minusDays(1) -> res.getString(R.string.yesterday)
        else -> date.format(Formatter("d MMM"))
    }
}
