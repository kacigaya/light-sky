package app.lightsky.domain

const val RainThreshold = 0.1f
const val LightRainLimit = 2.5f
const val HeavyRainLimit = 7.6f
const val ExtremeRainLimit = 20f

fun IsRaining(rate: Float) = rate >= RainThreshold

enum class rainIntensity { None, Light, Moderate, Heavy }

fun RainIntensity(rate: Float) = when {
    !IsRaining(rate) -> rainIntensity.None
    rate < LightRainLimit -> rainIntensity.Light
    rate < HeavyRainLimit -> rainIntensity.Moderate
    else -> rainIntensity.Heavy
}

fun RainLevel(rate: Float): Float = when {
    rate <= LightRainLimit -> rate.coerceAtLeast(0f) / LightRainLimit / 3
    rate <= HeavyRainLimit -> (1 + (rate - LightRainLimit) / (HeavyRainLimit - LightRainLimit)) / 3
    else -> ((2 + (rate - HeavyRainLimit) / (ExtremeRainLimit - HeavyRainLimit)) / 3).coerceAtMost(1f)
}

sealed interface nextHour {
    data object noData : nextHour
    data object dry : nextHour
    data class allHour(val intensity: rainIntensity) : nextHour
    data class stopping(val intensity: rainIntensity, val minutes: Int) : nextHour
    data class starting(val intensity: rainIntensity, val minutes: Int, val lastsMinutes: Int?) : nextHour
}

fun NextHour(rainPerMinute: List<Float>): nextHour {
    if (rainPerMinute.isEmpty()) return nextHour.noData
    val intensity = RainIntensity(rainPerMinute.max())
    if (IsRaining(rainPerMinute.first())) {
        val stop = rainPerMinute.indexOfFirst { !IsRaining(it) }
        return if (stop < 0) nextHour.allHour(intensity) else nextHour.stopping(intensity, stop)
    }
    val start = rainPerMinute.indexOfFirst(::IsRaining)
    if (start < 0) return nextHour.dry
    val length = rainPerMinute.drop(start).indexOfFirst { !IsRaining(it) }
    return nextHour.starting(intensity, start, length.takeIf { it >= 0 })
}
