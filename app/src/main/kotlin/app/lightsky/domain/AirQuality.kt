package app.lightsky.domain

import java.time.Duration
import java.time.Instant

fun AirQualityBand(aqi: Int): airQualityBand = when {
    aqi < 20 -> airQualityBand.Good
    aqi < 40 -> airQualityBand.Fair
    aqi < 60 -> airQualityBand.Moderate
    aqi < 80 -> airQualityBand.Poor
    aqi < 100 -> airQualityBand.VeryPoor
    else -> airQualityBand.ExtremelyPoor
}

fun PoorLimit(pollutant: airPollutant): Double = when (pollutant) {
    airPollutant.Pm25 -> 25.0
    airPollutant.Pm10 -> 50.0
    airPollutant.Ozone -> 130.0
    airPollutant.NitrogenDioxide -> 120.0
}

fun PollutantValue(hour: airQualityHour, pollutant: airPollutant): Double = when (pollutant) {
    airPollutant.Pm25 -> hour.pm25
    airPollutant.Pm10 -> hour.pm10
    airPollutant.Ozone -> hour.ozone
    airPollutant.NitrogenDioxide -> hour.nitrogenDioxide
}

private fun Ratio(hour: airQualityHour, pollutant: airPollutant) = PollutantValue(hour, pollutant) / PoorLimit(pollutant)

fun PollutantShare(hour: airQualityHour, pollutant: airPollutant): Float = Ratio(hour, pollutant).toFloat().coerceIn(0f, 1f)

fun MainPollutant(hour: airQualityHour): airPollutant = airPollutant.entries.maxBy { Ratio(hour, it) }

fun AirQualityAt(air: airQuality, time: Instant): airQualityHour? {
    val hour = Duration.ofHours(1)
    return air.hourly.firstOrNull { !time.isBefore(it.time) && time.isBefore(it.time.plus(hour)) }
        ?: air.hourly.filter { Duration.between(it.time, time).abs() <= hour }
            .minByOrNull { Duration.between(it.time, time).abs() }
}
