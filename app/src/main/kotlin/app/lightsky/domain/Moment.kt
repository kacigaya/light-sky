package app.lightsky.domain

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

const val LikelyRainPercent = 50
const val HighUvIndex = 3.0
const val HotFeelsLikeC = 30.0

enum class momentCard { Rain, Uv, Heat, Daylight }

fun CurrentHours(hourly: List<hourForecast>, now: Instant): List<hourForecast> =
    hourly.filter { it.time.plus(Duration.ofHours(1)).isAfter(now) }

fun SameDay(hours: List<hourForecast>, zone: ZoneId): List<hourForecast> {
    val date = hours.firstOrNull()?.time?.atZone(zone)?.toLocalDate() ?: return emptyList()
    return hours.takeWhile { it.time.atZone(zone).toLocalDate() == date }
}

sealed interface nextRain {
    data object dry : nextRain
    data object allPeriod : nextRain
    data class from(val time: Instant) : nextRain
    data class until(val time: Instant) : nextRain
}

private fun IsLikelyRain(hour: hourForecast) = hour.precipitationProbability >= LikelyRainPercent

fun NextRain(hours: List<hourForecast>): nextRain {
    val first = hours.firstOrNull() ?: return nextRain.dry
    if (!IsLikelyRain(first)) return hours.firstOrNull(::IsLikelyRain)?.let { nextRain.from(it.time) } ?: nextRain.dry
    return hours.firstOrNull { !IsLikelyRain(it) }?.let { nextRain.until(it.time) } ?: nextRain.allPeriod
}

enum class uvLevel { Low, Moderate, High, VeryHigh, Extreme }

fun UvLevel(index: Double): uvLevel {
    val rounded = index.roundToInt()
    return when {
        rounded < 3 -> uvLevel.Low
        rounded < 6 -> uvLevel.Moderate
        rounded < 8 -> uvLevel.High
        rounded < 11 -> uvLevel.VeryHigh
        else -> uvLevel.Extreme
    }
}

sealed interface uvOutlook {
    data object low : uvOutlook
    data class highNow(val level: uvLevel, val until: Instant) : uvOutlook
    data class reaches(val peak: Double, val at: Instant) : uvOutlook
}

fun UvOutlook(hours: List<hourForecast>): uvOutlook {
    val first = hours.firstOrNull() ?: return uvOutlook.low
    if (first.uvIndex >= HighUvIndex) {
        val until = hours.firstOrNull { it.uvIndex < HighUvIndex }?.time ?: hours.last().time.plus(Duration.ofHours(1))
        return uvOutlook.highNow(UvLevel(first.uvIndex), until)
    }
    if (hours.none { it.uvIndex >= HighUvIndex }) return uvOutlook.low
    val peak = hours.maxBy { it.uvIndex }
    return uvOutlook.reaches(peak.uvIndex, peak.time)
}

data class feelsOutlook(val nowC: Double, val peakC: Double, val peakAt: Instant, val lowC: Double, val lowAt: Instant)

fun FeelsOutlook(hours: List<hourForecast>): feelsOutlook? {
    val first = hours.firstOrNull() ?: return null
    val peak = hours.maxBy { it.feelsLikeC }
    val low = hours.minBy { it.feelsLikeC }
    return feelsOutlook(first.feelsLikeC, peak.feelsLikeC, peak.time, low.feelsLikeC, low.time)
}

fun MomentCard(rainRates: List<Float>, next48: List<hourForecast>, restOfDay: List<hourForecast>): momentCard = when {
    rainRates.any(::IsRaining) || next48.take(12).any(::IsLikelyRain) -> momentCard.Rain
    UvOutlook(restOfDay) != uvOutlook.low -> momentCard.Uv
    restOfDay.any { it.feelsLikeC >= HotFeelsLikeC } -> momentCard.Heat
    else -> momentCard.Daylight
}
