@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.lightsky.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.lightsky.R
import app.lightsky.domain.LikelyRainPercent
import app.lightsky.domain.appSettings
import app.lightsky.domain.forecast
import app.lightsky.domain.weatherAlert
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

const val WeekDays = 7

private const val TemperatureTop = 0.08f
private const val TemperatureBottom = 0.62f
private const val RainShare = 0.28f

@Composable
fun WeekChart(
    forecast: forecast,
    settings: appSettings,
    alerts: List<weatherAlert>,
    is24Hour: Boolean,
    onOpenDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val res = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val zone = forecast.zone
    val days = forecast.daily.take(WeekDays)
    val today = forecast.current.time.atZone(zone).toLocalDate()
    val start = days.first().date.atStartOfDay(zone).toInstant()
    val end = days.last().date.plusDays(1).atStartOfDay(zone).toInstant()
    val span = Duration.between(start, end).seconds.toFloat()
    val hours = remember(forecast) { forecast.hourly.filter { !it.time.isBefore(start) && it.time.isBefore(end) } }
    if (hours.isEmpty()) return
    val steps = Duration.between(start, end).toHours().toInt() - 1
    val first = Duration.between(start, hours.first().time).toHours().toInt()
    var picked by rememberSaveable(forecast.point.latitude, forecast.point.longitude) { mutableIntStateOf(-1) }
    val index = (picked - first).coerceIn(0, hours.lastIndex)
    val hour = hours[index]
    val warning = alerts.firstOrNull { a -> a.start?.let { !hour.time.isBefore(it) } == true && a.end?.let { hour.time.isBefore(it) } == true }
    val label = if (picked < 0) stringResource(R.string.now) else DayText(res, hour.time.atZone(zone).toLocalDate(), today) + " " + ClockText(hour.time, zone, is24Hour)
    val readout = res.getString(R.string.hour_value, label, FormatTemperature(hour.temperatureC, settings.temperature), hour.precipitationProbability) +
        " · " + (warning?.title ?: FormatSpeed(hour.windSpeedKmh, settings.wind))
    val pick = { step: Int ->
        if (step != picked) haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
        picked = step.coerceAtLeast(first)
    }
    val pickedDay = hour.time.atZone(zone).toLocalDate().takeIf { picked >= 0 }
    val low = hours.minOf { it.temperatureC } - 1
    val high = hours.maxOf { it.temperatureC } + 1
    val morph = LocalDayMorph.current
    fun X(time: Instant, width: Float) = Duration.between(start, time).seconds / span * width
    Surface(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, color = scheme.surfaceContainer) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Readout(readout, picked >= 0, onReset = { picked = -1 })
            Row(Modifier.fillMaxWidth()) {
                days.forEach { day ->
                    val selected = day.date == pickedDay
                    Surface(
                        onClick = {
                            morph?.Open(day.date)
                            onOpenDay(day.date)
                        },
                        modifier = Modifier.weight(1f).DayOrigin(morph, day.date),
                        shape = if (selected) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.medium,
                        color = if (selected) scheme.secondaryContainer else scheme.surfaceContainer,
                    ) {
                        Column(Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(DayText(res, day.date, today), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            Icon(painterResource(ConditionIcon(day.condition)), contentDescription = ConditionLabel(res, day.condition, true), Modifier.size(20.dp))
                            Text(FormatTemperature(day.maxC, settings.temperature), style = MaterialTheme.typography.titleSmallEmphasized)
                            Text(
                                FormatTemperature(day.minC, settings.temperature),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) LocalContentColor.current else scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            val description = stringResource(R.string.week_chart)
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .Scrub(steps, onPick = pick)
                    .ScrubSemantics(description, readout, picked.coerceAtLeast(first), steps, pick),
            ) {
                val w = size.width
                val h = size.height
                val shade = scheme.onSurface.copy(alpha = 0.06f)
                val nights = buildList {
                    var from: Instant? = start
                    days.forEach { day ->
                        day.sunrise?.let { rise -> from?.let { add(it to rise) } }
                        from = day.sunset
                    }
                    from?.let { add(it to end) }
                }
                nights.forEach { (a, b) -> drawRect(shade, Offset(X(a, w), 0f), Size(X(b, w) - X(a, w), h)) }
                (1 until days.size).forEach { k ->
                    val x = X(days[k].date.atStartOfDay(zone).toInstant(), w)
                    drawLine(scheme.outlineVariant, Offset(x, 0f), Offset(x, h), 1.dp.toPx())
                }
                alerts.forEach { alert ->
                    val a = maxOf(alert.start ?: start, start)
                    val b = minOf(alert.end ?: end, end)
                    if (a.isBefore(b)) {
                        drawRect(scheme.error.copy(alpha = 0.16f), Offset(X(a, w), 0f), Size(X(b, w) - X(a, w), h * TemperatureBottom))
                        drawRect(scheme.error, Offset(X(a, w), 0f), Size(X(b, w) - X(a, w), 3.dp.toPx()))
                    }
                }
                val nowX = X(forecast.current.time, w)
                drawLine(scheme.onSurfaceVariant, Offset(nowX, 0f), Offset(nowX, h), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 4.dp.toPx())))
                hours.forEach { x ->
                    if (x.precipitationProbability > 0) {
                        val barH = h * RainShare * x.precipitationProbability / 100f
                        drawRect(
                            scheme.primary.copy(alpha = if (x.precipitationProbability >= LikelyRainPercent) 1f else 0.4f),
                            Offset(X(x.time, w) + w / steps * 0.1f, h - barH),
                            Size(w / steps * 0.8f, barH),
                        )
                    }
                }
                fun Y(t: Double) = h * (TemperatureBottom - (TemperatureBottom - TemperatureTop) * ((t - low) / (high - low)).toFloat())
                val line = Path()
                hours.forEachIndexed { i, x ->
                    val p = Offset(X(x.time.plusSeconds(1800), w), Y(x.temperatureC))
                    if (i == 0) line.moveTo(p.x, p.y) else line.lineTo(p.x, p.y)
                }
                val area = Path().apply {
                    addPath(line)
                    lineTo(X(hours.last().time.plusSeconds(1800), w), h * TemperatureBottom + 4.dp.toPx())
                    lineTo(X(hours.first().time.plusSeconds(1800), w), h * TemperatureBottom + 4.dp.toPx())
                    close()
                }
                drawPath(area, scheme.tertiary.copy(alpha = 0.14f))
                drawPath(line, scheme.tertiary, style = Stroke(3.dp.toPx(), join = androidx.compose.ui.graphics.StrokeJoin.Round))
                drawLine(scheme.onSurface, Offset(0f, h), Offset(w, h), 2.dp.toPx())
                DrawCursor(X(hour.time.plusSeconds(1800), w), Y(hour.temperatureC), 0f, h, scheme.onSurface, scheme.surfaceContainer, picked >= 0)
            }
            Row(Modifier.clearAndSetSemantics {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(14.dp, 3.dp).background(scheme.tertiary))
                Text(stringResource(R.string.temperature), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                Box(Modifier.padding(start = 10.dp).size(8.dp, 10.dp).background(scheme.primary, MaterialTheme.shapes.extraSmall))
                Text(stringResource(R.string.chance_of_rain), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant, textAlign = TextAlign.Start)
            }
        }
    }
}
