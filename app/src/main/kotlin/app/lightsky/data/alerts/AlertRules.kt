package app.lightsky.data.alerts

import app.lightsky.domain.HeavyRainLimit
import app.lightsky.domain.LightRainLimit
import app.lightsky.domain.NextHour
import app.lightsky.domain.RainIntensity
import app.lightsky.domain.RainThreshold as DetectableRain
import app.lightsky.domain.alertKind
import app.lightsky.domain.alertSeverity
import app.lightsky.domain.alertSettings
import app.lightsky.domain.nextHour
import app.lightsky.domain.rainIntensity
import app.lightsky.domain.rainSensitivity
import app.lightsky.domain.weatherAlert
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

private const val StartLookaheadMinutes = 60
private const val StopLookaheadMinutes = 30
private const val RainStartingId = 1
private const val RainStoppingId = 2
private val RainCooldown: Duration = Duration.ofMinutes(60)
private val SevereLevels = setOf(alertSeverity.Moderate, alertSeverity.Severe, alertSeverity.Extreme)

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
    val lastConditionDate: LocalDate? = null,
)

sealed interface notice {
    data class rainStarting(val intensity: rainIntensity, val minutes: Int, val summary: nextHour) : notice
    data class rainStopping(val minutes: Int, val summary: nextHour) : notice
    data class severe(val title: String, val text: String, val until: Instant?) : notice
}

data class pendingNotification(val kind: alertKind, val notice: notice, val id: Int)

fun Decide(
    now: Instant,
    settings: alertSettings,
    rates: List<Float>?,
    alerts: List<weatherAlert>?,
    memory: alertMemory,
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
        val summary = NextHour(gated)
        state.startsInMinutes?.takeIf { settings.rainStarting && it <= StartLookaheadMinutes }?.let { minutes ->
            if (Cooled(memory.notifiedStartAt, now)) {
                notifications += pendingNotification(
                    alertKind.RainStarting,
                    notice.rainStarting(RainIntensity(gated.max()), minutes, summary),
                    RainStartingId,
                )
                next = next.copy(notifiedStartAt = now)
            }
        }
        state.stopsInMinutes?.takeIf { settings.rainStopping && it <= StopLookaheadMinutes }?.let { minutes ->
            if (Cooled(memory.notifiedStopAt, now)) {
                notifications += pendingNotification(alertKind.RainStopping, notice.rainStopping(minutes, summary), RainStoppingId)
                next = next.copy(notifiedStopAt = now)
            }
        }
    }

    if (settings.severeWeather && alerts != null) {
        val fresh = alerts
            .filter { it.severity in SevereLevels && it.uri !in next.notifiedUris }
            .distinctBy { it.uri }
        notifications += fresh.map(::SevereNotice)
        next = next.copy(notifiedUris = next.notifiedUris + fresh.map { it.uri })
    }
    return notifications to next
}

private fun Cooled(last: Instant?, now: Instant) = last == null || Duration.between(last, now) >= RainCooldown

private fun SevereNotice(alert: weatherAlert) = pendingNotification(
    alertKind.Severe,
    notice.severe(alert.title, alert.description.ifBlank { alert.regions }, alert.end),
    alert.uri.hashCode() and Int.MAX_VALUE,
)
