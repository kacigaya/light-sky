package app.lightsky.ui

import android.content.res.Resources
import app.lightsky.R
import app.lightsky.domain.appSettings
import app.lightsky.domain.conditionKind
import app.lightsky.domain.daySummary
import app.lightsky.domain.hourForecast
import app.lightsky.domain.moon
import app.lightsky.domain.outsideActivity
import app.lightsky.domain.outsideLevel
import app.lightsky.domain.outsideRating
import app.lightsky.domain.outsideReason
import app.lightsky.domain.outsideWindow
import app.lightsky.domain.temperatureUnit
import java.time.ZoneId
import kotlin.math.roundToInt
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

fun YesterdayText(res: Resources, nowC: Double, yesterdayC: Double, unit: temperatureUnit): String {
    val scale = if (unit == temperatureUnit.Fahrenheit) 1.8 else 1.0
    val difference = ((nowC - yesterdayC) * scale).roundToInt()
    return when {
        difference == 0 -> res.getString(R.string.yesterday_same)
        difference > 0 -> res.getString(R.string.yesterday_warmer, "$difference°")
        else -> res.getString(R.string.yesterday_colder, "${-difference}°")
    }
}

fun ActivityLabel(activity: outsideActivity): Int = when (activity) {
    outsideActivity.Walk -> R.string.activity_walk
    outsideActivity.Run -> R.string.activity_run
    outsideActivity.Ride -> R.string.activity_ride
}

fun OutsideTitle(res: Resources, window: outsideWindow?, count: Int, timeAt: (index: Int, dayFrom: Int) -> String): String {
    if (window == null) return res.getString(R.string.outside_none)
    val good = window.level == outsideLevel.Good
    return when {
        window.start == 0 && window.end >= count -> res.getString(if (good) R.string.outside_good_all else R.string.outside_fair_all)
        window.start == 0 -> res.getString(if (good) R.string.outside_good_now else R.string.outside_fair_now, timeAt(window.end, 0))
        else -> res.getString(
            if (good) R.string.outside_good_from else R.string.outside_fair_from,
            timeAt(window.start, 0),
            timeAt(window.end, window.start),
        )
    }
}

fun OutsideShortTitle(res: Resources, window: outsideWindow?, count: Int, clock: (Int) -> String, tomorrow: (Int) -> Boolean): String {
    if (window == null) return res.getString(R.string.outside_short_none)
    val open = window.end >= count
    val text = when {
        window.start == 0 && open -> res.getString(R.string.outside_short_all)
        window.start == 0 -> res.getString(if (tomorrow(window.end)) R.string.outside_short_until_tomorrow else R.string.outside_short_until, clock(window.end))
        open -> res.getString(if (tomorrow(window.start)) R.string.outside_short_from_tomorrow else R.string.outside_short_from, clock(window.start))
        else -> res.getString(if (tomorrow(window.start)) R.string.outside_short_between_tomorrow else R.string.outside_short_between, clock(window.start), clock(window.end))
    }
    return if (window.level == outsideLevel.Good) text else res.getString(R.string.outside_short_fair, text)
}

fun OutsideReadout(res: Resources, rating: outsideRating, settings: appSettings): String {
    val level = res.getStringArray(R.array.outside_levels)[rating.level.ordinal]
    val reason = when (val r = rating.reason) {
        null -> null
        is outsideReason.rain -> res.getString(R.string.outside_reason_rain, r.percent)
        is outsideReason.wind -> res.getString(R.string.outside_reason_wind, FormatSpeed(r.kmh, settings.wind))
        is outsideReason.feels -> res.getString(R.string.outside_reason_feels, FormatTemperature(r.celsius, settings.temperature))
        outsideReason.dark -> res.getString(R.string.outside_reason_dark)
    }
    return listOfNotNull(level, reason).joinToString(" · ")
}

fun MoonNextText(res: Resources, moon: moon): String = when (moon.daysToNext) {
    0 -> res.getString(if (moon.nextIsFull) R.string.moon_full_today else R.string.moon_new_today)
    1 -> res.getString(if (moon.nextIsFull) R.string.moon_full_tomorrow else R.string.moon_new_tomorrow)
    else -> res.getQuantityString(if (moon.nextIsFull) R.plurals.moon_full_in else R.plurals.moon_new_in, moon.daysToNext, moon.daysToNext)
}

fun ConditionName(kind: conditionKind): Int = when (kind) {
    conditionKind.Cold -> R.string.condition_cold
    conditionKind.HighUv -> R.string.condition_high_uv
    conditionKind.StrongWind -> R.string.condition_strong_wind
}

fun ConditionLimitValue(kind: conditionKind, limit: Int, settings: appSettings): String = when (kind) {
    conditionKind.Cold -> FormatTemperature(limit.toDouble(), settings.temperature)
    conditionKind.HighUv -> "$limit"
    conditionKind.StrongWind -> FormatSpeed(limit.toDouble(), settings.wind)
}

fun ConditionLimitText(res: Resources, kind: conditionKind, limit: Int, settings: appSettings): String = when (kind) {
    conditionKind.Cold -> res.getString(R.string.condition_cold_limit, ConditionLimitValue(kind, limit, settings))
    conditionKind.HighUv -> res.getString(R.string.condition_uv_limit, limit)
    conditionKind.StrongWind -> res.getString(R.string.condition_wind_limit, ConditionLimitValue(kind, limit, settings))
}

fun ConditionReading(res: Resources, kind: conditionKind, hour: hourForecast, settings: appSettings): String = when (kind) {
    conditionKind.Cold -> FormatTemperature(hour.temperatureC, settings.temperature)
    conditionKind.HighUv -> res.getString(R.string.uv_value, hour.uvIndex.roundToInt())
    conditionKind.StrongWind -> res.getString(R.string.gusts_value, FormatSpeed(hour.windGustKmh, settings.wind))
}

fun ConditionNoticeLine(res: Resources, kind: conditionKind, hour: hourForecast, zone: ZoneId, settings: appSettings, is24Hour: Boolean): String {
    val time = ClockText(hour.time, zone, is24Hour)
    return when (kind) {
        conditionKind.Cold -> res.getString(R.string.condition_line_cold, FormatTemperature(hour.temperatureC, settings.temperature), time)
        conditionKind.HighUv -> res.getString(R.string.condition_line_uv, hour.uvIndex.roundToInt(), time)
        conditionKind.StrongWind -> res.getString(R.string.condition_line_wind, FormatSpeed(hour.windGustKmh, settings.wind), time)
    }
}
