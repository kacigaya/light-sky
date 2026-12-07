package app.lightsky.data.alerts

import app.lightsky.domain.HeavyRainLimit
import app.lightsky.domain.LightRainLimit
import app.lightsky.domain.NextHourSummary
import app.lightsky.domain.RainIntensityLabel
import app.lightsky.domain.RainThreshold as DetectableRain
import app.lightsky.domain.alertKind
import app.lightsky.domain.alertSeverity
import app.lightsky.domain.alertSettings
import app.lightsky.domain.rainSensitivity
import app.lightsky.domain.weatherAlert
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val StartLookaheadMinutes = 60
private const val StopLookaheadMinutes = 30
private const val RainStartingId = 1
private const val RainStoppingId = 2
private val RainCooldown: Duration = Duration.ofMinutes(60)
private val SevereLevels = setOf(alertSeverity.Moderate, alertSeverity.Severe, alertSeverity.Extreme)
private val UntilClock = DateTimeFormatter.ofPattern("HH:mm")

fun RainThreshold(s: rainSensitivity): Float = when (s) {
    rainSensitivity.AnyRain -> DetectableRain
    rainSensitivity.Moderate -> LightRainLimit
    rainSensitivity.HeavyOnly -> HeavyRainLimit
}

data class rainState(val raining: Boolean, val startsInMinutes: Int?, val stopsInMinutes: Int?)

fun RainStateOf(rates: List<Float>, threshold: Float): rainState {
    val raining = rates.firstOrNull()?.let { it >= threshold } == true
    val change = rates.indexOfFirst { (it >= threshold) != raining }.takeIf { it > 0 }
    return rainState(raining, startsInMinutes = change.takeIf { !raining }, stopsInMinutes = change.takeIf { raining })
}

data class alertMemory(
    val lastRaining: Boolean = false,
    val notifiedStartAt: Instant? = null,
    val notifiedStopAt: Instant? = null,
    val notifiedUris: Set<String> = emptySet(),
    val lastSummaryDate: LocalDate? = null,
)

data class pendingNotification(val kind: alertKind, val title: String, val text: String, val id: Int)

fun Decide(
    now: Instant,
    settings: alertSettings,
    rates: List<Float>?,
    alerts: List<weatherAlert>?,
    memory: alertMemory,
    zone: ZoneId,
): Pair<List<pendingNotification>, alertMemory> {
    val threshold = RainThreshold(settings.sensitivity)
    val state = rates?.let { RainStateOf(it, threshold) }
    val active = alerts?.mapTo(mutableSetOf()) { it.uri }
    val kept = memory.notifiedUris.filterTo(mutableSetOf()) { active == null || it in active }
    var next = memory.copy(lastRaining = state?.raining ?: memory.lastRaining, notifiedUris = kept)
    if (settings.snoozedUntil?.isAfter(now) == true) return emptyList<pendingNotification>() to next

    val notifications = mutableListOf<pendingNotification>()
    if (rates != null && state != null) {
        val gated = rates.map { if (it >= threshold) it else 0f }
        val summary = NextHourSummary(gated)
        state.startsInMinutes?.takeIf { settings.rainStarting && it <= StartLookaheadMinutes }?.let { minutes ->
            if (Cooled(memory.notifiedStartAt, now)) {
                notifications += pendingNotification(
                    alertKind.RainStarting,
                    "${RainIntensityLabel(gated.max())} starting in $minutes min",
                    summary,
                    RainStartingId,
                )
                next = next.copy(notifiedStartAt = now)
            }
        }
        state.stopsInMinutes?.takeIf { settings.rainStopping && it <= StopLookaheadMinutes }?.let { minutes ->
            if (Cooled(memory.notifiedStopAt, now)) {
                notifications += pendingNotification(alertKind.RainStopping, "Rain stopping in $minutes min", summary, RainStoppingId)
                next = next.copy(notifiedStopAt = now)
            }
        }
    }

    if (settings.severeWeather && alerts != null) {
        val fresh = alerts
            .filter { it.severity in SevereLevels && it.uri !in next.notifiedUris }
            .distinctBy { it.uri }
        notifications += fresh.map { SevereNotice(it, zone) }
        next = next.copy(notifiedUris = next.notifiedUris + fresh.map { it.uri })
    }
    return notifications to next
}

private fun Cooled(last: Instant?, now: Instant) = last == null || Duration.between(last, now) >= RainCooldown

private fun SevereNotice(alert: weatherAlert, zone: ZoneId) = pendingNotification(
    alertKind.Severe,
    alert.title,
    alert.description.ifBlank { alert.regions } +
        alert.end?.let { " Until ${UntilClock.format(it.atZone(zone))}." }.orEmpty(),
    alert.uri.hashCode() and Int.MAX_VALUE,
)
