package app.lightsky.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import app.lightsky.domain.LikelyRainPercent
import androidx.compose.ui.platform.LocalDensity
import android.content.res.Resources
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.lightsky.R
import app.lightsky.domain.CurrentHours
import app.lightsky.domain.FeelsOutlook
import app.lightsky.domain.IsRaining
import app.lightsky.domain.MomentCard
import app.lightsky.domain.NextHour
import app.lightsky.domain.NextRain
import app.lightsky.domain.RainIntensity
import app.lightsky.domain.RainLevel
import app.lightsky.domain.SameDay
import app.lightsky.domain.SunElevationDegrees
import app.lightsky.domain.UvOutlook
import app.lightsky.domain.appSettings
import app.lightsky.domain.forecast
import app.lightsky.domain.hourForecast
import app.lightsky.domain.momentCard
import app.lightsky.domain.nextRain
import app.lightsky.domain.uvOutlook
import java.time.Duration
import java.time.Instant
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val MomentChartHeight = 104.dp
private val ReadoutGap = 16.dp
private val MomentIcons = listOf(
    momentCard.Rain to (R.drawable.ic_umbrella to R.string.layer_rain),
    momentCard.Uv to (R.drawable.ic_sun to R.string.uv_index),
    momentCard.Heat to (R.drawable.ic_thermometer to R.string.moment_feels),
    momentCard.Daylight to (R.drawable.ic_sunset to R.string.moment_daylight),
)

private class momentChart(
    val label: String,
    val title: String,
    val steps: Int,
    val rest: Int,
    val restText: String,
    val read: (Int) -> String,
    val level: (Int) -> Float,
    val axis: List<String>,
    val lines: List<Float> = emptyList(),
    val marks: List<Pair<Float, String>> = emptyList(),
    val axisIcons: List<Pair<Int, String>?> = emptyList(),
    val bars: Boolean = false,
    val place: (Int) -> Float = { if (bars) (it + 0.5f) / (steps + 1) else it.toFloat() / steps.coerceAtLeast(1) },
    val draw: DrawScope.(width: Float, accent: Color, content: Color) -> Unit,
)

private fun AreaPath(levels: List<Float>, width: Float, height: Float, close: Boolean): Path = Path().apply {
    val step = width / (levels.size - 1).coerceAtLeast(1)
    if (close) moveTo(0f, height)
    levels.forEachIndexed { index, level ->
        val y = height * (1f - level)
        if (index == 0 && !close) moveTo(0f, y) else lineTo(index * step, y)
    }
    if (close) {
        lineTo(width, height)
        close()
    }
}

private fun DrawScope.DrawCurve(levels: List<Float>, width: Float, accent: Color) {
    drawPath(AreaPath(levels, width, size.height, close = true), accent.copy(alpha = 0.25f))
    drawPath(AreaPath(levels, width, size.height, close = false), accent, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}

private fun RateText(mmPerHour: Float, settings: appSettings): String = FormatRate(mmPerHour, settings.precipitation)

private fun DayClock(res: Resources, time: Instant, forecast: forecast, is24Hour: Boolean): String {
    val today = forecast.current.time.atZone(forecast.zone).toLocalDate()
    val date = time.atZone(forecast.zone).toLocalDate()
    val clock = ClockText(time, forecast.zone, is24Hour)
    return if (date == today) clock else "${date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())} $clock"
}

private fun DurationText(res: Resources, minutes: Long): String =
    if (minutes >= 60) res.getString(R.string.hours_minutes, (minutes / 60).toInt(), (minutes % 60).toInt()) else res.getString(R.string.minutes, minutes.toInt())

private fun HourAxis(hours: List<hourForecast>, forecast: forecast, is24Hour: Boolean): List<String> =
    listOf(0, 6, 12, 18, 24).mapNotNull { hours.getOrNull(it.coerceAtMost(hours.lastIndex)) }.map { HourText(it.time, forecast.zone, is24Hour) }

private fun RainChart(res: Resources, forecast: forecast, rates: List<Float>, hours: List<hourForecast>, settings: appSettings, is24Hour: Boolean): momentChart {
    val now = forecast.current.time
    if (rates.any(::IsRaining)) {
        val peak = rates.indices.maxBy { rates[it] }
        val clock = { minute: Int -> ClockText(now.plusSeconds(minute * 60L), forecast.zone, is24Hour) }
        return momentChart(
            label = res.getString(R.string.next_hour),
            title = NextHourText(res, NextHour(rates)),
            steps = rates.lastIndex,
            rest = peak,
            restText = res.getString(R.string.moment_peak, clock(peak), RateText(rates[peak], settings)),
            read = { res.getString(R.string.moment_value, clock(it), RainIntensityLabel(res, RainIntensity(rates[it])), RateText(rates[it], settings)) },
            level = { RainLevel(rates[it]) },
            axis = listOf(res.getString(R.string.now), "15", "30", "45", res.getString(R.string.minutes, 60)),
            lines = listOf(1f / 3, 2f / 3, 1f),
            marks = listOf(1f / 6 to res.getString(R.string.graph_light), 0.5f to res.getString(R.string.graph_medium), 5f / 6 to res.getString(R.string.graph_heavy)),
            draw = { width, accent, _ -> drawPath(AreaPath(rates.map(::RainLevel), width, size.height, close = true), accent) },
        )
    }
    val peak = hours.indices.maxByOrNull { hours[it].precipitationProbability } ?: 0
    val title = when (val next = NextRain(hours)) {
        nextRain.dry -> res.getString(R.string.next_rain_dry)
        nextRain.allPeriod -> res.getString(R.string.next_rain_all)
        is nextRain.from -> res.getString(R.string.next_rain_from, DayClock(res, next.time, forecast, is24Hour))
        is nextRain.until -> res.getString(R.string.next_rain_until, DayClock(res, next.time, forecast, is24Hour))
    }
    val chance = { index: Int -> res.getString(R.string.moment_chance, DayClock(res, hours[index].time, forecast, is24Hour), hours[index].precipitationProbability) }
    return momentChart(
        label = res.getString(R.string.moment_next_rain),
        title = title,
        steps = hours.lastIndex.coerceAtLeast(0),
        rest = peak,
        restText = if (hours.isEmpty()) "" else res.getString(R.string.moment_peak_chance, chance(peak)),
        read = chance,
        level = { hours[it].precipitationProbability / 100f },
        axis = listOf(res.getString(R.string.now)) + listOf(12, 24, 36, 48).map { res.getString(R.string.plus_hours, it) },
        lines = listOf(0.5f, 1f),
        marks = listOf(0.5f to "50%", 1f to "100%"),
        draw = { width, accent, _ ->
            val step = width / hours.size.coerceAtLeast(1)
            hours.forEachIndexed { index, hour ->
                val bar = (size.height * hour.precipitationProbability / 100f).coerceAtLeast(2.dp.toPx())
                drawRoundRect(
                    accent.copy(alpha = if (hour.precipitationProbability >= LikelyRainPercent) 1f else 0.4f),
                    topLeft = Offset(index * step + step * 0.15f, size.height - bar),
                    size = Size(step * 0.7f, bar),
                    cornerRadius = CornerRadius(1.dp.toPx()),
                )
            }
        },
        bars = true,
    )
}

private fun UvChart(res: Resources, forecast: forecast, hours: List<hourForecast>, today: List<hourForecast>, is24Hour: Boolean): momentChart {
    val clock = { time: Instant -> ClockText(time, forecast.zone, is24Hour) }
    val levels = hours.map { (it.uvIndex / 12).toFloat().coerceIn(0f, 1f) }
    val value = { index: Int, at: String -> res.getString(R.string.moment_uv_value, at, hours[index].uvIndex.roundToInt(), UvLabel(res, hours[index].uvIndex)) }
    return momentChart(
        label = res.getString(R.string.uv_index),
        title = when (val outlook = UvOutlook(today)) {
            uvOutlook.low -> res.getString(R.string.uv_low_today)
            is uvOutlook.highNow -> res.getString(R.string.uv_high_now, res.getStringArray(R.array.uv_levels)[outlook.level.ordinal], clock(outlook.until))
            is uvOutlook.reaches -> res.getString(R.string.uv_reaches, outlook.peak.roundToInt(), clock(outlook.at))
        },
        steps = hours.lastIndex.coerceAtLeast(0),
        rest = 0,
        restText = if (hours.isEmpty()) "" else value(0, res.getString(R.string.now)),
        read = { value(it, clock(hours[it].time)) },
        level = { levels[it] },
        axis = HourAxis(hours, forecast, is24Hour),
        lines = listOf(3f / 12, 6f / 12, 11f / 12),
        marks = listOf(3f / 12 to "UV 3", 6f / 12 to "UV 6", 11f / 12 to "UV 11"),
        draw = { width, accent, _ -> if (levels.size > 1) DrawCurve(levels, width, accent) },
    )
}

private fun HeatChart(res: Resources, forecast: forecast, hours: List<hourForecast>, today: List<hourForecast>, settings: appSettings, is24Hour: Boolean): momentChart {
    val temp = { celsius: Double -> FormatTemperature(celsius, settings.temperature) }
    val clock = { time: Instant -> ClockText(time, forecast.zone, is24Hour) }
    val floor = (hours.minOfOrNull { minOf(it.feelsLikeC, it.temperatureC) } ?: 0.0) - 3
    val ceiling = (hours.maxOfOrNull { maxOf(it.feelsLikeC, it.temperatureC) } ?: 1.0) + 2
    val scale = { celsius: Double -> ((celsius - floor) / (ceiling - floor)).toFloat() }
    val feels = hours.map { scale(it.feelsLikeC) }
    val air = hours.map { scale(it.temperatureC) }
    val high = hours.maxByOrNull { it.feelsLikeC }
    val low = hours.minByOrNull { it.feelsLikeC }
    val outlook = FeelsOutlook(today)
    val value = { index: Int, at: String -> res.getString(R.string.moment_feels_value, at, temp(hours[index].feelsLikeC), temp(hours[index].temperatureC)) }
    return momentChart(
        label = res.getString(R.string.moment_feels),
        title = when {
            outlook == null -> res.getString(R.string.feels_like, temp(forecast.current.feelsLikeC))
            outlook.peakC.roundToInt() > outlook.nowC.roundToInt() -> res.getString(R.string.feels_peak, temp(outlook.nowC), temp(outlook.peakC), clock(outlook.peakAt))
            else -> res.getString(R.string.feels_down, temp(outlook.nowC), temp(outlook.lowC), clock(outlook.lowAt))
        },
        steps = hours.lastIndex.coerceAtLeast(0),
        rest = 0,
        restText = if (hours.isEmpty()) "" else value(0, res.getString(R.string.now)),
        read = { value(it, clock(hours[it].time)) },
        level = { feels[it] },
        axis = HourAxis(hours, forecast, is24Hour),
        lines = listOfNotNull(high?.let { scale(it.feelsLikeC) }, low?.let { scale(it.feelsLikeC) }),
        marks = listOfNotNull(high?.let { scale(it.feelsLikeC) to temp(it.feelsLikeC) }, low?.let { scale(it.feelsLikeC) to temp(it.feelsLikeC) }),
        draw = { width, accent, content ->
            if (feels.size > 1) {
                DrawCurve(feels, width, accent)
                drawPath(
                    AreaPath(air, width, size.height, close = false),
                    content,
                    style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 5.dp.toPx()))),
                )
            }
        },
    )
}

private fun DaylightChart(res: Resources, forecast: forecast, is24Hour: Boolean): momentChart {
    val now = forecast.current.time
    val day = forecast.daily.firstOrNull()
    val rise = day?.sunrise
    val set = day?.sunset
    val clock = { time: Instant -> ClockText(time, forecast.zone, is24Hour) }
    if (rise == null || set == null || !set.isAfter(rise)) {
        return momentChart(res.getString(R.string.moment_daylight), res.getString(R.string.no_sun_times), 0, 0, "", { "" }, { 0f }, emptyList(), draw = { _, _, _ -> })
    }
    val steps = 48
    val length = Duration.between(rise, set).seconds
    val at = { step: Int -> rise.plusSeconds(length * step / steps) }
    val share = (Duration.between(rise, now).seconds.toFloat() / length).coerceIn(0f, 1f)
    val across = { part: Float -> (1f - cos(PI * part).toFloat()) / 2f }
    val up = { part: Float -> 0.92f * sin(PI * part).toFloat() }
    val value = { time: Instant, label: String -> res.getString(R.string.moment_sun_value, label, SunElevationDegrees(forecast.point, time).roundToInt()) }
    return momentChart(
        label = res.getString(R.string.moment_daylight),
        title = when {
            now.isBefore(rise) -> res.getString(R.string.sunrise_in, DurationText(res, Duration.between(now, rise).toMinutes()))
            now.isBefore(set) -> res.getString(R.string.sunset_in, DurationText(res, Duration.between(now, set).toMinutes()))
            else -> forecast.daily.getOrNull(1)?.sunrise?.let { res.getString(R.string.sunrise_tomorrow, clock(it)) } ?: res.getString(R.string.no_sun_times)
        },
        steps = steps,
        rest = (share * steps).roundToInt(),
        restText = value(now, res.getString(R.string.now)),
        read = { value(at(it), clock(at(it))) },
        level = { up(it.toFloat() / steps) },
        axis = listOf(clock(rise), DurationText(res, length / 60), clock(set)),
        axisIcons = listOf(R.drawable.ic_sunrise to res.getString(R.string.sunrise), null, R.drawable.ic_sunset to res.getString(R.string.sunset)),
        place = { across(it.toFloat() / steps) },
        draw = { width, accent, content ->
            val arc = Path().apply { arcTo(Rect(0f, size.height * 0.08f, width, size.height * 1.92f), 180f, 180f, forceMoveTo = true) }
            drawPath(arc, content.copy(alpha = 0.6f), style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 5.dp.toPx()))))
            clipRect(right = width * across(share)) {
                drawPath(Path().apply { addPath(arc); lineTo(0f, size.height); close() }, content.copy(alpha = 0.1f))
                drawPath(arc, accent, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
            }
            val sun = Offset(width * across(share), size.height * (1f - up(share)))
            drawCircle(accent.copy(alpha = 0.25f), 16.dp.toPx(), sun)
            drawCircle(accent, 10.dp.toPx(), sun)
        },
    )
}

@Composable
fun MomentCardView(forecast: forecast, rates: List<Float>, settings: appSettings, is24Hour: Boolean, modifier: Modifier = Modifier) {
    val res = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    val hours = remember(forecast) { CurrentHours(forecast.hourly, forecast.current.time) }
    val today = remember(hours) { SameDay(hours, forecast.zone) }
    var chosen by rememberSaveable(forecast.point.latitude, forecast.point.longitude) { mutableStateOf<momentCard?>(null) }
    val kind = chosen ?: MomentCard(rates, hours.take(48), today)
    var picked by remember(kind, forecast) { mutableStateOf<Int?>(null) }
    val chart = remember(kind, forecast, rates, settings, is24Hour) {
        when (kind) {
            momentCard.Rain -> RainChart(res, forecast, rates, hours.take(48), settings, is24Hour)
            momentCard.Uv -> UvChart(res, forecast, hours.take(25), today, is24Hour)
            momentCard.Heat -> HeatChart(res, forecast, hours.take(25), today, settings, is24Hour)
            momentCard.Daylight -> DaylightChart(res, forecast, is24Hour)
        }
    }
    val rain = kind == momentCard.Rain
    val container by animateColorAsState(if (rain) scheme.primaryContainer else scheme.tertiaryContainer, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "container")
    val content by animateColorAsState(if (rain) scheme.onPrimaryContainer else scheme.onTertiaryContainer, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "content")
    val at = (picked ?: chart.rest).coerceIn(0, chart.steps)
    val value = if (chart.steps == 0) chart.restText else picked?.let { chart.read(at) } ?: chart.restText
    val measurer = rememberTextMeasurer()
    val type = MaterialTheme.typography
    val markStyle = type.labelSmall.copy(color = content)
    val titleLines = if (LocalDensity.current.fontScale > 1.3f) 3 else 2
    val height = with(LocalDensity.current) {
        maxOf(48.dp, type.labelLarge.lineHeight.toDp()) + type.headlineSmallEmphasized.lineHeight.toDp() * titleLines +
            type.labelLarge.lineHeight.toDp() + 12.dp + MomentChartHeight + type.labelMedium.lineHeight.toDp() + 12.dp * 3 + 40.dp
    }
    Surface(modifier = modifier.fillMaxWidth().heightIn(min = height), shape = MaterialTheme.shapes.extraLarge, color = container, contentColor = content) {
        Column(Modifier.padding(start = 24.dp, top = 16.dp, end = 16.dp, bottom = 24.dp)) {
            Later(48.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(chart.label, Modifier.weight(1f), style = type.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    MomentIcons.forEach { (card, look) ->
                        FilledIconToggleButton(
                            checked = kind == card,
                            onCheckedChange = {
                                if (kind != card) haptics.Tick()
                                chosen = card
                            },
                            shapes = PickShapes,
                            colors = IconButtonDefaults.filledIconToggleButtonColors(
                                containerColor = container,
                                contentColor = content,
                                checkedContainerColor = content,
                                checkedContentColor = container,
                            ),
                            modifier = Modifier.semantics { role = Role.RadioButton },
                        ) {
                            Icon(painterResource(look.first), contentDescription = stringResource(look.second))
                        }
                    }
                }
            }
            Column(Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(chart.title, style = type.headlineSmallEmphasized, maxLines = titleLines, overflow = TextOverflow.Ellipsis)
                if (chart.steps > 0) {
                    val point = animateFloatAsState(chart.place(at), MaterialTheme.motionScheme.fastEffectsSpec(), label = "point")
                    val lift by animateDpAsState(if (picked != null) 3.dp else 1.dp, MaterialTheme.motionScheme.fastEffectsSpec(), label = "lift")
                    Readout(value, picked != null, onReset = { picked = null }, Modifier.CenterOn { point.value }, elevation = lift)
                }
                Later(MomentChartHeight, Modifier.weight(1f)) {
                    Canvas(
                        Modifier
                            .fillMaxSize()
                            .then(
                                if (chart.steps > 0) {
                                    Modifier.Scrub(chart.steps, bars = chart.bars) {
                                        if (it != picked) haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                        picked = it
                                    }.ScrubSemantics(chart.label, value, at, chart.steps) { picked = it }
                                } else {
                                    Modifier
                                },
                            ),
                    ) {
                        val width = size.width
                        val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
                        chart.lines.forEach { line ->
                            val y = size.height * (1f - line)
                            drawLine(content.copy(alpha = 0.35f), Offset(0f, y), Offset(width, y), 1.dp.toPx(), pathEffect = dash)
                        }
                        chart.draw(this, width, content, content)
                        drawLine(content, Offset(0f, size.height), Offset(width, size.height), 2.dp.toPx())
                        val marks = chart.marks.map { (level, label) -> level to measurer.measure(label, markStyle) }
                        if (marks.sumOf { it.second.size.height } <= size.height) {
                            val pad = 6.dp.toPx()
                            marks.forEach { (level, text) ->
                                val left = width - text.size.width - pad - 4.dp.toPx()
                                val top = (size.height * (1f - level) - text.size.height / 2).coerceIn(0f, (size.height - text.size.height).coerceAtLeast(0f))
                                drawRoundRect(container, Offset(left - pad, top), Size(text.size.width + pad * 2, text.size.height.toFloat()), CornerRadius(8.dp.toPx()))
                                drawText(text, topLeft = Offset(left, top))
                            }
                        }
                        if (chart.steps > 0) {
                            DrawCursor(width * chart.place(at), size.height * (1f - chart.level(at)), -ReadoutGap.toPx(), size.height, content, container, picked != null)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    chart.axis.forEachIndexed { index, label ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            chart.axisIcons.getOrNull(index)?.let { (icon, name) -> Icon(painterResource(icon), contentDescription = name, Modifier.size(16.dp)) }
                            Text(label, style = type.labelMedium, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
