package app.lightsky.domain

import java.time.ZoneId

private const val WetProbability = 50
private const val WetMillimeters = 0.1
private const val MinimumHours = 6

private fun PrecipitationWord(condition: skyCondition) = when (condition) {
    skyCondition.Storm -> "Storms"
    skyCondition.Snow -> "Snow"
    skyCondition.Sleet -> "Sleet"
    else -> "Rain"
}

private fun ConditionWords(day: dayForecast) = when (day.condition) {
    skyCondition.Clear -> "Clear"
    skyCondition.PartlyCloudy -> "Partly cloudy"
    skyCondition.Cloudy -> "Overcast"
    skyCondition.Fog -> "Foggy"
    skyCondition.Drizzle -> "Drizzle"
    skyCondition.Rain -> "Rain"
    skyCondition.HeavyRain -> "Heavy rain"
    skyCondition.Snow -> "Snow"
    skyCondition.Sleet -> "Sleet"
    skyCondition.Storm -> "Storms"
}

fun DaySummary(day: dayForecast, hourly: List<hourForecast>, zone: ZoneId): String {
    val hours = hourly.filter { it.time.atZone(zone).toLocalDate() == day.date }
    if (hours.size < MinimumHours) return ConditionWords(day)
    val wet = hours.map { it.precipitationProbability >= WetProbability || it.precipitationMm >= WetMillimeters }
    if (wet.none { it }) return "Dry all day"
    val word = PrecipitationWord(day.condition)
    if (wet.count { it } * 4 >= wet.size * 3) return "$word most of the day"
    val hourOf = { index: Int -> "%02d:00".format(hours[index].time.atZone(zone).hour) }
    if (wet.first()) {
        val dry = wet.indexOfFirst { !it }
        return if (wet.drop(dry).none { it }) "$word until ${hourOf(dry)}" else "$word until ${hourOf(dry)}, then again later"
    }
    return "$word after ${hourOf(wet.indexOfFirst { it })}"
}

fun ConditionLabel(condition: skyCondition, isDay: Boolean) = when (condition) {
    skyCondition.Clear -> if (isDay) "Sunny" else "Clear"
    skyCondition.PartlyCloudy -> "Partly cloudy"
    skyCondition.Cloudy -> "Cloudy"
    skyCondition.Fog -> "Fog"
    skyCondition.Drizzle -> "Drizzle"
    skyCondition.Rain -> "Rain"
    skyCondition.HeavyRain -> "Heavy rain"
    skyCondition.Snow -> "Snow"
    skyCondition.Sleet -> "Sleet"
    skyCondition.Storm -> "Thunderstorm"
}
