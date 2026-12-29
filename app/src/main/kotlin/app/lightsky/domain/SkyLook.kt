package app.lightsky.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

data class skyAir(
    val cover: Float,
    val density: Float,
    val dark: Float,
    val wet: Float,
    val snow: Float,
    val fog: Float,
    val storm: Float = 0f,
)

fun SkyAir(condition: skyCondition): skyAir = when (condition) {
    skyCondition.Clear -> skyAir(0f, 3f, 0f, 0f, 0f, 0f)
    skyCondition.PartlyCloudy -> skyAir(0.34f, 5f, 0f, 0f, 0f, 0f)
    skyCondition.Cloudy -> skyAir(0.66f, 3.6f, 0.3f, 0f, 0f, 0.08f)
    skyCondition.Fog -> skyAir(0.8f, 2.4f, 0.2f, 0f, 0f, 0.9f)
    skyCondition.Drizzle -> skyAir(0.84f, 3f, 0.5f, 0.5f, 0f, 0.32f)
    skyCondition.Rain -> skyAir(0.92f, 3.2f, 0.72f, 0.85f, 0f, 0.38f)
    skyCondition.HeavyRain -> skyAir(0.94f, 3.6f, 0.85f, 1f, 0f, 0.42f)
    skyCondition.Snow -> skyAir(0.86f, 2.4f, 0.25f, 0f, 1f, 0.45f)
    skyCondition.Sleet -> skyAir(0.88f, 2.8f, 0.45f, 0.5f, 0.5f, 0.42f)
    skyCondition.Storm -> skyAir(0.9f, 5.5f, 1f, 1f, 0f, 0.16f, storm = 1f)
}

fun Mix(a: skyAir, b: skyAir, share: Float): skyAir {
    fun Between(from: Float, to: Float) = from + (to - from) * share
    return skyAir(
        Between(a.cover, b.cover),
        Between(a.density, b.density),
        Between(a.dark, b.dark),
        Between(a.wet, b.wet),
        Between(a.snow, b.snow),
        Between(a.fog, b.fog),
        Between(a.storm, b.storm),
    )
}

data class skyScene(
    val elevation: Float,
    val dayShare: Float,
    val evening: Boolean,
    val moonAge: Float,
    val minutesFromNoon: Float,
    val air: skyAir,
    val windKmh: Float,
    val seed: Float = 0f,
    val relief: Float = 1f,
    val south: Boolean = false,
)

private const val DayMinutes = 1440f

private fun Around(minutes: Float) = (minutes + DayMinutes / 2).mod(DayMinutes) - DayMinutes / 2

fun Mix(a: skyScene, b: skyScene, share: Float): skyScene {
    fun Between(from: Float, to: Float) = from + (to - from) * share
    return skyScene(
        elevation = Between(a.elevation, b.elevation),
        dayShare = if (a.dayShare >= 0f && b.dayShare >= 0f) Between(a.dayShare, b.dayShare) else if (share < 0.5f) a.dayShare else b.dayShare,
        evening = if (share < 0.5f) a.evening else b.evening,
        moonAge = b.moonAge,
        minutesFromNoon = a.minutesFromNoon + Around(b.minutesFromNoon - a.minutesFromNoon) * share,
        air = Mix(a.air, b.air, share),
        windKmh = Between(a.windKmh, b.windKmh),
        seed = b.seed,
        relief = b.relief,
        south = b.south,
    )
}

private fun SunTimes(forecast: forecast, date: LocalDate): Pair<Instant, Instant>? {
    val day = forecast.daily.minByOrNull { abs(it.date.toEpochDay() - date.toEpochDay()) } ?: return null
    val shift = (date.toEpochDay() - day.date.toEpochDay()) * 86_400
    val rise = day.sunrise?.plusSeconds(shift) ?: return null
    val set = day.sunset?.plusSeconds(shift) ?: return null
    return if (set.isAfter(rise)) rise to set else null
}

fun SkySceneAt(forecast: forecast, time: Instant, condition: skyCondition, windKmh: Double): skyScene {
    val date = time.atZone(forecast.zone).toLocalDate()
    val today = SunTimes(forecast, date)
    val sun = SunTimes(forecast, date.minusDays(1))?.takeIf { today != null && !time.isAfter(it.second) } ?: today
    val rise = sun?.first
    val set = sun?.second
    val elevation = SunElevationDegrees(forecast.point, time).toFloat()
    val noon = if (rise != null && set != null) rise.plusSeconds(Duration.between(rise, set).seconds / 2) else date.atTime(12, 0).atZone(forecast.zone).toInstant()
    val minutes = Around(Duration.between(noon, time).seconds / 60f)
    val share = when {
        rise == null || set == null -> if (elevation > 0f) 0.5f + minutes / 1440f else -1f
        time.isBefore(rise) || time.isAfter(set) -> -1f
        else -> Duration.between(rise, time).seconds.toFloat() / Duration.between(rise, set).seconds.coerceAtLeast(1)
    }
    val point = forecast.point
    return skyScene(
        elevation = elevation,
        dayShare = share,
        evening = minutes > 0f,
        moonAge = MoonAt(time).age.toFloat(),
        minutesFromNoon = minutes,
        air = SkyAir(condition),
        windKmh = windKmh.toFloat(),
        seed = ((point.latitude * 7.3 + point.longitude * 3.1).mod(97.0)).toFloat(),
        relief = if (abs(point.latitude) < 15) 0.5f else 0.7f + 0.3f * ((point.latitude * 13.7).mod(1.0)).toFloat(),
        south = point.latitude < 0,
    )
}

fun SkySceneAt(forecast: forecast, hours: List<hourForecast>, position: Float): skyScene {
    if (hours.isEmpty()) return SkySceneAt(forecast, forecast.current.time, forecast.current.condition, forecast.current.windSpeedKmh)
    val from = position.toInt().coerceIn(0, hours.lastIndex)
    val to = (from + 1).coerceAtMost(hours.lastIndex)
    fun Hour(index: Int): skyScene {
        val hour = hours[index]
        return SkySceneAt(forecast, if (index == 0) forecast.current.time else hour.time, hour.condition, if (index == 0) forecast.current.windSpeedKmh else hour.windSpeedKmh)
    }
    val share = (position - from).coerceIn(0f, 1f)
    return if (share == 0f || from == to) Hour(from) else Mix(Hour(from), Hour(to), share)
}

private class skyLight(val elevation: Float, val zenith: FloatArray, val horizon: FloatArray, val sun: FloatArray, val ambient: FloatArray)

private fun Linear(rgb: Int) = FloatArray(3) { ((rgb shr (16 - 8 * it) and 255) / 255f).pow(2.2f) }

private val Lights = listOf(
    skyLight(-18f, Linear(0x060C20), Linear(0x20304F), Linear(0x000000), Linear(0x1A2238)),
    skyLight(-9f, Linear(0x0C1A3C), Linear(0x34406A), Linear(0x1A1420), Linear(0x1C2744)),
    skyLight(-4f, Linear(0x234170), Linear(0xC58474), Linear(0x8A4028), Linear(0x424C70)),
    skyLight(0f, Linear(0x345A92), Linear(0xF0935C), Linear(0xFF7436), Linear(0x6D6F92)),
    skyLight(5f, Linear(0x3A70B6), Linear(0xECC9A0), Linear(0xFFB070), Linear(0x8D9FC2)),
    skyLight(8f, Linear(0x2F70BF), Linear(0xBDD6EA), Linear(0xFFD0A0), Linear(0x98B2D6)),
    skyLight(12f, Linear(0x2A6ABC), Linear(0xB9D6EE), Linear(0xFFDCB4), Linear(0x9DB6D8)),
    skyLight(30f, Linear(0x1F5FB8), Linear(0xA3CBE8), Linear(0xFFF0DC), Linear(0xA9C2E0)),
    skyLight(90f, Linear(0x164FAE), Linear(0x8EC0EA), Linear(0xFFF8EE), Linear(0xB0C8E6)),
)

private fun Mix(a: FloatArray, b: FloatArray, share: Float) = FloatArray(3) { a[it] + (b[it] - a[it]) * share }

private fun Luminance(color: FloatArray) = color[0] * 0.3f + color[1] * 0.59f + color[2] * 0.11f

private fun Dull(color: FloatArray, share: Float): FloatArray {
    val gray = Luminance(color)
    return Mix(color, FloatArray(3) { gray * (0.93f + 0.085f * it) }, share)
}

private fun FloatArray.Times(factor: Float) = FloatArray(3) { this[it] * factor }

class skyLook(
    val zenith: FloatArray,
    val horizon: FloatArray,
    val sunlight: FloatArray,
    val ambient: FloatArray,
    val sunX: Float,
    val sunY: Float,
    val night: Float,
    val stars: Float,
    val moon: Float,
    val moonAge: Float,
    val air: skyAir,
    val seed: Float,
    val relief: Float,
)

fun SkyLook(scene: skyScene): skyLook {
    val air = scene.air
    val above = Lights.indexOfFirst { it.elevation >= scene.elevation }.let { if (it < 0) Lights.lastIndex else it.coerceAtLeast(1) }
    val low = Lights[above - 1]
    val high = Lights[above]
    val share = ((scene.elevation - low.elevation) / (high.elevation - low.elevation)).coerceIn(0f, 1f)
    val night = ((-scene.elevation - 2f) / 9f).coerceIn(0f, 1f)
    val gray = minOf(1f, air.cover * air.cover * 1.15f)
    val shade = 1f - 0.34f * air.dark
    val thin = 1f - 0.86f * minOf(1f, maxOf(0f, air.cover - 0.55f) * 2.6f)
    val path = if (scene.dayShare >= 0f) scene.dayShare.pow(0.42f) else if (scene.evening) 1.05f else -0.05f
    val up = maxOf(0f, scene.elevation)
    val sinceTransit = Around(scene.minutesFromNoon - scene.moonAge * DayMinutes)
    val rise = cos(sinceTransit / DayMinutes * 2 * PI).toFloat()
    val moon = if (night > 0.25f && rise > 0f && air.cover < 0.6f) night else 0f
    return skyLook(
        zenith = Dull(Mix(low.zenith, high.zenith, share), gray * 0.85f).Times(shade * (1f - gray * 0.15f)),
        horizon = Dull(Mix(low.horizon, high.horizon, share), gray * 0.72f).Times(shade),
        sunlight = Dull(Mix(low.sun, high.sun, share), gray * 0.8f).Times(thin * 1.15f),
        ambient = Dull(Mix(low.ambient, high.ambient, share), gray * 0.35f).Times(1f - 0.2f * air.dark),
        sunX = if (moon > 0f) 0.05f + sinceTransit / 1100f else -0.4f + 0.8f * path,
        sunY = if (moon > 0f) 0.1f + 0.62f * rise else 0.035f + 0.012f * minOf(up, 12f) + 0.0062f * up,
        night = night,
        stars = night * (1f - minOf(1f, air.cover * 1.7f)),
        moon = moon,
        moonAge = if (scene.south) 1f - scene.moonAge else scene.moonAge,
        air = air,
        seed = scene.seed,
        relief = scene.relief,
    )
}

const val TextLuminance = 0.136f
const val HoursLuminance = 0.105f
private const val OpenLuminance = 0.6f

fun SkyColorAt(look: skyLook, height: Float, limit: Float): FloatArray {
    val climb = (height / sqrt(1f + height * height) * 1.5f).coerceIn(0f, 1f)
    val mixed = Mix(look.horizon, look.zenith, climb.pow(0.55f))
    val grayed = Mix(mixed, look.ambient, look.air.cover * 0.6f)
    val toned = FloatArray(3) { Tone(grayed[it]) }
    val light = Relative(toned)
    if (light <= 0f) return toned
    val held = light / (1f + light * (1f / limit - 1f))
    return toned.Times(held / light)
}

private fun Tone(value: Float): Float {
    val v = value * 0.66f
    return ((v * (2.51f * v + 0.03f)) / (v * (2.43f * v + 0.59f) + 0.14f)).coerceIn(0f, 1f)
}

private fun Relative(linear: FloatArray) = linear[0] * 0.2126f + linear[1] * 0.7152f + linear[2] * 0.0722f

fun SkyLimit(y: Float, textBottom: Float, hoursTop: Float): Float {
    val open = exp(ln(TextLuminance) + (ln(OpenLuminance) - ln(TextLuminance)) * Smooth(textBottom, textBottom + 0.36f, y))
    return minOf(open, 1f + (HoursLuminance - 1f) * Smooth(hoursTop - 0.15f, hoursTop, y))
}

private const val ClearOfText = 0.36f

fun SunBesideText(look: skyLook, horizonY: Float, textBottom: Float): Float {
    val y = horizonY - look.sunY
    val beside = 1f - Smooth(textBottom + 0.04f, textBottom + 0.2f, y)
    return look.sunX + maxOf(0f, ClearOfText - look.sunX) * beside
}

private fun Smooth(from: Float, to: Float, value: Float): Float {
    val t = ((value - from) / (to - from).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
    return t * t * (3 - 2 * t)
}
