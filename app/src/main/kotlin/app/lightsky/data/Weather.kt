package app.lightsky.data

import kotlin.math.PI
import kotlin.math.sin

enum class skyCondition(val label: String) {
    Clear("Clear"),
    PartlyCloudy("Partly cloudy"),
    Cloudy("Cloudy"),
    LightRain("Light rain"),
    Rain("Rain"),
    Storm("Thunderstorm"),
    ClearNight("Clear"),
}

data class hourForecast(
    val label: String,
    val temperature: Int,
    val condition: skyCondition,
    val rainChance: Int,
)

data class dayForecast(
    val day: String,
    val condition: skyCondition,
    val summary: String,
    val low: Int,
    val high: Int,
)

data class weatherDetail(
    val label: String,
    val value: String,
    val note: String,
)

data class weatherReport(
    val place: String,
    val updated: String,
    val nowMinutes: Int,
    val temperature: Int,
    val feelsLike: Int,
    val condition: skyCondition,
    val rainPerMinute: List<Float>,
    val hourly: List<hourForecast>,
    val daily: List<dayForecast>,
    val wind: weatherDetail,
    val humidity: weatherDetail,
    val uvIndex: weatherDetail,
    val visibility: weatherDetail,
)

const val RainThreshold = 0.1f
const val LightRainLimit = 2.5f
const val HeavyRainLimit = 7.6f
const val ExtremeRainLimit = 20f

fun IsRaining(rate: Float) = rate >= RainThreshold

fun RainIntensityLabel(rate: Float) = when {
    !IsRaining(rate) -> "No rain"
    rate < LightRainLimit -> "Light rain"
    rate < HeavyRainLimit -> "Rain"
    else -> "Heavy rain"
}

fun RainLevel(rate: Float): Float = when {
    rate <= LightRainLimit -> rate.coerceAtLeast(0f) / LightRainLimit / 3
    rate <= HeavyRainLimit -> (1 + (rate - LightRainLimit) / (HeavyRainLimit - LightRainLimit)) / 3
    else -> ((2 + (rate - HeavyRainLimit) / (ExtremeRainLimit - HeavyRainLimit)) / 3).coerceAtMost(1f)
}

fun NextHourSummary(rainPerMinute: List<Float>): String {
    if (rainPerMinute.isEmpty()) return "No rain data for the next hour."
    val kind = RainIntensityLabel(rainPerMinute.max())
    if (IsRaining(rainPerMinute.first())) {
        val stop = rainPerMinute.indexOfFirst { !IsRaining(it) }
        return if (stop < 0) "$kind for the hour." else "$kind stopping in $stop min."
    }
    val start = rainPerMinute.indexOfFirst(::IsRaining)
    if (start < 0) return "No rain for the next hour."
    val length = rainPerMinute.drop(start).indexOfFirst { !IsRaining(it) }
    return if (length < 0) "$kind starting in $start min." else "$kind starting in $start min, stopping $length min later."
}

fun ClockLabel(minutesOfDay: Int): String {
    val minutes = Math.floorMod(minutesOfDay, 24 * 60)
    return "%02d:%02d".format(minutes / 60, minutes % 60)
}

val SampleWeather = weatherReport(
    place = "Kreuzberg, Berlin",
    updated = "Updated 14:20",
    nowMinutes = 14 * 60 + 20,
    temperature = 14,
    feelsLike = 12,
    condition = skyCondition.Cloudy,
    rainPerMinute = List(61) { minute ->
        if (minute in 12..46) 4.4f * sin(PI * (minute - 11) / 36).toFloat() * (1f + 0.2f * sin(minute * 0.9f)) else 0f
    },
    hourly = listOf(
        hourForecast("Now", 14, skyCondition.Cloudy, 60),
        hourForecast("15", 13, skyCondition.LightRain, 85),
        hourForecast("16", 13, skyCondition.Rain, 70),
        hourForecast("17", 14, skyCondition.Cloudy, 30),
        hourForecast("18", 15, skyCondition.PartlyCloudy, 10),
        hourForecast("19", 14, skyCondition.PartlyCloudy, 5),
        hourForecast("20", 12, skyCondition.ClearNight, 0),
        hourForecast("21", 11, skyCondition.ClearNight, 0),
    ),
    daily = listOf(
        dayForecast("Today", skyCondition.LightRain, "Rain until 15:00", 9, 16),
        dayForecast("Tue", skyCondition.PartlyCloudy, "Dry all day", 8, 18),
        dayForecast("Wed", skyCondition.Clear, "Clear", 10, 21),
        dayForecast("Thu", skyCondition.Clear, "Clear", 12, 23),
        dayForecast("Fri", skyCondition.Storm, "Storms after 18:00", 13, 22),
        dayForecast("Sat", skyCondition.Rain, "Rain most of the day", 9, 15),
        dayForecast("Sun", skyCondition.Cloudy, "Overcast", 7, 14),
    ),
    wind = weatherDetail("Wind", "18 km/h", "Southwest, gusts 34"),
    humidity = weatherDetail("Humidity", "82%", "Dew point 11°"),
    uvIndex = weatherDetail("UV index", "2", "Low"),
    visibility = weatherDetail("Visibility", "9 km", "Light haze"),
)
