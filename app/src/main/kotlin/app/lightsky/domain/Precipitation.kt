package app.lightsky.domain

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
