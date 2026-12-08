package app.lightsky.domain

import java.time.ZoneId

private const val WetProbability = 50
private const val WetMillimeters = 0.1
private const val MinimumHours = 6

enum class precipitationKind { Rain, Snow, Sleet, Storms }

sealed interface daySummary {
    data class condition(val condition: skyCondition) : daySummary
    data object dryAllDay : daySummary
    data class mostOfTheDay(val kind: precipitationKind) : daySummary
    data class until(val kind: precipitationKind, val hour: Int, val returnsLater: Boolean) : daySummary
    data class after(val kind: precipitationKind, val hour: Int) : daySummary
}

private fun PrecipitationKind(condition: skyCondition) = when (condition) {
    skyCondition.Storm -> precipitationKind.Storms
    skyCondition.Snow -> precipitationKind.Snow
    skyCondition.Sleet -> precipitationKind.Sleet
    else -> precipitationKind.Rain
}

fun DaySummary(day: dayForecast, hourly: List<hourForecast>, zone: ZoneId): daySummary {
    val hours = hourly.filter { it.time.atZone(zone).toLocalDate() == day.date }
    if (hours.size < MinimumHours) return daySummary.condition(day.condition)
    val wet = hours.map { it.precipitationProbability >= WetProbability || it.precipitationMm >= WetMillimeters }
    if (wet.none { it }) return daySummary.dryAllDay
    val kind = PrecipitationKind(day.condition)
    if (wet.count { it } * 4 >= wet.size * 3) return daySummary.mostOfTheDay(kind)
    val hourOf = { index: Int -> hours[index].time.atZone(zone).hour }
    if (wet.first()) {
        val dry = wet.indexOfFirst { !it }
        return daySummary.until(kind, hourOf(dry), returnsLater = wet.drop(dry).any { it })
    }
    return daySummary.after(kind, hourOf(wet.indexOfFirst { it }))
}
