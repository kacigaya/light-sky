package app.lightsky.ui

import android.content.res.Resources
import app.lightsky.R
import app.lightsky.domain.daySummary
import app.lightsky.domain.nextHour
import app.lightsky.domain.precipitationKind
import app.lightsky.domain.rainIntensity
import app.lightsky.domain.skyCondition

fun ConditionLabel(res: Resources, condition: skyCondition, isDay: Boolean): String = res.getString(
    when (condition) {
        skyCondition.Clear -> if (isDay) R.string.condition_sunny else R.string.condition_clear
        skyCondition.PartlyCloudy -> R.string.condition_partly_cloudy
        skyCondition.Cloudy -> R.string.condition_cloudy
        skyCondition.Fog -> R.string.condition_fog
        skyCondition.Drizzle -> R.string.condition_drizzle
        skyCondition.Rain -> R.string.condition_rain
        skyCondition.HeavyRain -> R.string.condition_heavy_rain
        skyCondition.Snow -> R.string.condition_snow
        skyCondition.Sleet -> R.string.condition_sleet
        skyCondition.Storm -> R.string.condition_thunderstorm
    },
)

private fun DayConditionLabel(res: Resources, condition: skyCondition): String = when (condition) {
    skyCondition.Clear -> res.getString(R.string.condition_clear)
    skyCondition.Cloudy -> res.getString(R.string.condition_overcast)
    skyCondition.Fog -> res.getString(R.string.condition_foggy)
    skyCondition.Storm -> res.getString(R.string.condition_storms)
    else -> ConditionLabel(res, condition, isDay = true)
}

private fun KindLabel(res: Resources, kind: precipitationKind): String = res.getString(
    when (kind) {
        precipitationKind.Rain -> R.string.condition_rain
        precipitationKind.Snow -> R.string.condition_snow
        precipitationKind.Sleet -> R.string.condition_sleet
        precipitationKind.Storms -> R.string.condition_storms
    },
)

private fun HourLabel(hour: Int) = "%02d:00".format(hour)

fun DaySummaryText(res: Resources, summary: daySummary): String = when (summary) {
    is daySummary.condition -> DayConditionLabel(res, summary.condition)
    daySummary.dryAllDay -> res.getString(R.string.summary_dry_all_day)
    is daySummary.mostOfTheDay -> res.getString(R.string.summary_most_of_the_day, KindLabel(res, summary.kind))
    is daySummary.until -> res.getString(
        if (summary.returnsLater) R.string.summary_until_then_again else R.string.summary_until,
        KindLabel(res, summary.kind),
        HourLabel(summary.hour),
    )
    is daySummary.after -> res.getString(R.string.summary_after, KindLabel(res, summary.kind), HourLabel(summary.hour))
}

fun RainIntensityLabel(res: Resources, intensity: rainIntensity): String = res.getString(
    when (intensity) {
        rainIntensity.None -> R.string.rain_none
        rainIntensity.Light -> R.string.rain_light
        rainIntensity.Moderate -> R.string.rain_moderate
        rainIntensity.Heavy -> R.string.rain_heavy
    },
)

fun NextHourText(res: Resources, next: nextHour): String = when (next) {
    nextHour.noData -> res.getString(R.string.next_hour_no_data)
    nextHour.dry -> res.getString(R.string.next_hour_dry)
    is nextHour.allHour -> res.getString(R.string.next_hour_all_hour, RainIntensityLabel(res, next.intensity))
    is nextHour.stopping -> res.getString(R.string.next_hour_stopping, RainIntensityLabel(res, next.intensity), next.minutes)
    is nextHour.starting -> next.lastsMinutes
        ?.let { res.getString(R.string.next_hour_starting_stopping, RainIntensityLabel(res, next.intensity), next.minutes, it) }
        ?: res.getString(R.string.next_hour_starting, RainIntensityLabel(res, next.intensity), next.minutes)
}
