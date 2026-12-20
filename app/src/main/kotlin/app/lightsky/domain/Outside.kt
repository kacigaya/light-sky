package app.lightsky.domain

enum class outsideActivity { Walk, Run, Ride }

enum class outsideLevel { Poor, Fair, Good }

sealed interface outsideReason {
    data class rain(val percent: Int) : outsideReason
    data class wind(val kmh: Double) : outsideReason
    data class feels(val celsius: Double) : outsideReason
    data object dark : outsideReason
}

data class outsideRating(val level: outsideLevel, val reason: outsideReason?)

data class outsideWindow(val start: Int, val end: Int, val level: outsideLevel)

private data class comfort(val rainPercent: Int, val windKmh: Double, val coldC: Double, val warmC: Double)

private fun ComfortOf(activity: outsideActivity) = when (activity) {
    outsideActivity.Walk -> comfort(30, 40.0, -5.0, 28.0)
    outsideActivity.Run -> comfort(20, 30.0, 0.0, 22.0)
    outsideActivity.Ride -> comfort(20, 25.0, 3.0, 28.0)
}

fun RateHour(hour: hourForecast, activity: outsideActivity): outsideRating {
    val c = ComfortOf(activity)
    val feels = hour.feelsLikeC
    val poor = when {
        hour.precipitationProbability >= LikelyRainPercent -> outsideReason.rain(hour.precipitationProbability)
        hour.windSpeedKmh > c.windKmh * 1.5 -> outsideReason.wind(hour.windSpeedKmh)
        feels < c.coldC - 8 || feels > c.warmC + 6 -> outsideReason.feels(feels)
        else -> null
    }
    if (poor != null) return outsideRating(outsideLevel.Poor, poor)
    val fair = when {
        hour.precipitationProbability > c.rainPercent -> outsideReason.rain(hour.precipitationProbability)
        hour.windSpeedKmh > c.windKmh -> outsideReason.wind(hour.windSpeedKmh)
        feels < c.coldC || feels > c.warmC -> outsideReason.feels(feels)
        activity == outsideActivity.Ride && !hour.isDay -> outsideReason.dark
        else -> null
    }
    return outsideRating(if (fair == null) outsideLevel.Good else outsideLevel.Fair, fair)
}

fun BestWindow(levels: List<outsideLevel>): outsideWindow? {
    for (level in listOf(outsideLevel.Good, outsideLevel.Fair)) {
        var best: outsideWindow? = null
        var start = 0
        for (index in 0..levels.size) {
            if (index < levels.size && levels[index] >= level) continue
            if (index - start > (best?.let { it.end - it.start } ?: 0)) best = outsideWindow(start, index, level)
            start = index + 1
        }
        if (best != null) return best
    }
    return null
}
