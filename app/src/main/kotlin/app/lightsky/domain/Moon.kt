package app.lightsky.domain

import java.time.Duration
import java.time.Instant
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt

private val KnownNewMoon: Instant = Instant.parse("2000-01-06T18:14:00Z")
private const val SynodicDays = 29.530588853

enum class moonPhase { New, WaxingCrescent, FirstQuarter, WaxingGibbous, Full, WaningGibbous, LastQuarter, WaningCrescent }

data class moon(val age: Double, val litPercent: Int, val phase: moonPhase, val nextIsFull: Boolean, val daysToNext: Int)

fun MoonAt(time: Instant): moon {
    val days = Duration.between(KnownNewMoon, time).toMinutes() / 1440.0
    val age = ((days / SynodicDays) % 1 + 1) % 1
    val waxing = age < 0.5
    val phase = when {
        age < 0.03 || age > 0.97 -> moonPhase.New
        age < 0.22 -> moonPhase.WaxingCrescent
        age < 0.28 -> moonPhase.FirstQuarter
        age < 0.47 -> moonPhase.WaxingGibbous
        age < 0.53 -> moonPhase.Full
        age < 0.72 -> moonPhase.WaningGibbous
        age < 0.78 -> moonPhase.LastQuarter
        else -> moonPhase.WaningCrescent
    }
    return moon(
        age = age,
        litPercent = ((1 - cos(2 * PI * age)) / 2 * 100).roundToInt(),
        phase = phase,
        nextIsFull = waxing,
        daysToNext = (((if (waxing) 0.5 else 1.0) - age) * SynodicDays).roundToInt(),
    )
}
