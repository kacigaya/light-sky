package app.lightsky.domain

import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

enum class conditionKind { Cold, HighUv, StrongWind }

data class conditionAlert(val on: Boolean, val limit: Int)

data class conditionRule(val default: Int, val range: IntRange, val step: Int)

fun RuleOf(kind: conditionKind) = when (kind) {
    conditionKind.Cold -> conditionRule(0, -10..10, 1)
    conditionKind.HighUv -> conditionRule(6, 3..11, 1)
    conditionKind.StrongWind -> conditionRule(60, 30..100, 10)
}

val DefaultConditions: Map<conditionKind, conditionAlert> = conditionKind.entries.associateWith { conditionAlert(false, RuleOf(it).default) }

fun ConditionHit(kind: conditionKind, hour: hourForecast, limit: Int): Boolean = when (kind) {
    conditionKind.Cold -> hour.temperatureC < limit
    conditionKind.HighUv -> hour.uvIndex.roundToInt() >= limit
    conditionKind.StrongWind -> hour.windGustKmh >= limit
}

fun NextCondition(kind: conditionKind, limit: Int, hours: List<hourForecast>): hourForecast? = hours.firstOrNull { ConditionHit(kind, it, limit) }

fun StepLimit(kind: conditionKind, limit: Int, steps: Int): Int = RuleOf(kind).let { (limit + steps * it.step).coerceIn(it.range) }

fun ConditionsAhead(conditions: Map<conditionKind, conditionAlert>, hours: List<hourForecast>): List<Pair<conditionKind, hourForecast>> =
    conditions.entries.filter { it.value.on }.mapNotNull { (kind, alert) -> NextCondition(kind, alert.limit, hours)?.let { kind to it } }

fun HoursLeftToday(hourly: List<hourForecast>, now: Instant, zone: ZoneId): List<hourForecast> {
    val today = now.atZone(zone).toLocalDate()
    return hourly.filter { it.time.plusSeconds(3600).isAfter(now) && it.time.atZone(zone).toLocalDate() == today }
}
