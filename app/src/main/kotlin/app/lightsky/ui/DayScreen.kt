package app.lightsky.ui

import app.lightsky.domain.LikelyRainPercent
import app.lightsky.domain.temperatureBand
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import android.text.format.DateFormat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import app.lightsky.R
import app.lightsky.domain.DaySummary
import app.lightsky.domain.appSettings
import app.lightsky.domain.climateNormal
import app.lightsky.domain.forecastUncertainty
import app.lightsky.domain.hourForecast
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun DayScreen(
    state: nowState,
    date: LocalDate,
    onBack: () -> Unit,
    uncertainty: forecastUncertainty? = null,
    normal: climateNormal? = null,
    onDay: (LocalDate) -> Unit = {},
) {
    val forecast = state.forecast
    val day = forecast?.daily?.firstOrNull { it.date == date }
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val locale = LocalConfiguration.current.locales[0]
    val res = LocalResources.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(date.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, locale)) },
                subtitle = { Text(date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back)) }
                },
            )
        },
    ) { padding ->
        if (forecast == null || day == null) {
            ErrorState(stringResource(R.string.no_forecast_for_day), onBack, retryLabel = stringResource(R.string.back), modifier = Modifier.padding(padding))
            return@Scaffold
        }
        val units = state.settings
        val hours = forecast.hourly.filter { it.time.atZone(forecast.zone).toLocalDate() == date }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, top = padding.calculateTopPadding() + 8.dp, end = 16.dp, bottom = padding.calculateBottomPadding() + LocalBottomBarSpace.current + 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            item {
                val today = forecast.current.time.atZone(forecast.zone).toLocalDate()
                val chips = rememberLazyListState((forecast.daily.indexOfFirst { it.date == date } - 1).coerceAtLeast(0))
                LazyRow(
                    Modifier.Bleed(16.dp),
                    state = chips,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(forecast.daily, key = { it.date.toEpochDay() }) { other ->
                        FilterChip(
                            selected = other.date == date,
                            onClick = { onDay(other.date) },
                            label = { Text("${DayText(res, other.date, today)} ${other.date.dayOfMonth}") },
                            leadingIcon = { Icon(painterResource(ConditionIcon(other.condition)), contentDescription = null, Modifier.size(FilterChipDefaults.IconSize)) },
                        )
                    }
                }
            }
            item {
                Row(Modifier.padding(horizontal = 8.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${FormatTemperature(day.maxC, units.temperature)} / ${FormatTemperature(day.minC, units.temperature)}",
                            style = MaterialTheme.typography.displaySmallEmphasized,
                        )
                        Text(ConditionLabel(res, day.condition, true), style = MaterialTheme.typography.titleLarge)
                        Text(
                            DaySummaryText(res, DaySummary(day, forecast.hourly, forecast.zone)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HeroIcon(day.condition, true, Modifier.size(104.dp))
                }
            }
            if (hours.size >= 2) {
                val bands = uncertainty?.hourly.orEmpty().filter { it.time.atZone(forecast.zone).toLocalDate() == date }
                item { HourlyChart(hours, bands, forecast.zone, units, is24Hour) }
            }
            uncertainty?.daily?.firstOrNull { it.date == date }?.let { spread ->
                item { ConfidenceCard(spread, units.temperature) }
            }
            normal?.let { item { NormalCard(it, day.maxC, units.temperature, forecastLowC = day.minC) } }
            item {
                val tiles = listOf(
                    Triple(R.drawable.ic_umbrella, res.getString(R.string.chance_of_rain), "${day.precipitationProbability}%"),
                    Triple(R.drawable.ic_droplet, res.getString(R.string.precipitation), FormatPrecipitation(day.precipitationSumMm, units.precipitation)),
                    Triple(R.drawable.ic_wind, res.getString(R.string.strongest_wind), FormatSpeed(day.windMaxKmh, units.wind)),
                    Triple(R.drawable.ic_sun, res.getString(R.string.uv_index), "${day.uvIndexMax.toInt()} · ${UvLabel(res, day.uvIndexMax)}"),
                    Triple(R.drawable.ic_sunrise, res.getString(R.string.sunrise), day.sunrise?.let { ClockText(it, forecast.zone, is24Hour) } ?: "—"),
                    Triple(R.drawable.ic_sunset, res.getString(R.string.sunset), day.sunset?.let { ClockText(it, forecast.zone, is24Hour) } ?: "—"),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    tiles.chunked(2).forEach { row ->
                        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { (icon, label, value) -> FactTile(icon, label, value, Modifier.weight(1f).fillMaxHeight()) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FactTile(icon: Int, label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.largeIncreased,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(icon), contentDescription = null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(value, style = MaterialTheme.typography.titleLargeEmphasized)
        }
    }
}

private val ChartGutter = 36.dp

@Composable
private fun HourlyChart(hours: List<hourForecast>, bands: List<temperatureBand>, zone: ZoneId, units: appSettings, is24Hour: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = scheme.onSurfaceVariant)
    val pointStyle = MaterialTheme.typography.labelMediumEmphasized.copy(color = scheme.onSurface)
    var picked by rememberSaveable(hours.first().time.epochSecond) { mutableStateOf<Int?>(null) }
    var showRange by rememberSaveable { mutableStateOf(false) }
    val range = remember(hours, bands) { hours.mapNotNull { hour -> bands.firstOrNull { it.time == hour.time } } }
    val hasRange = range.size == hours.size
    val highAt = hours.indices.maxBy { hours[it].temperatureC }
    val lowAt = hours.indices.minBy { hours[it].temperatureC }
    val floor = minOf(hours[lowAt].temperatureC, range.minOfOrNull { it.lowC } ?: Double.MAX_VALUE)
    val ceiling = maxOf(hours[highAt].temperatureC, range.maxOfOrNull { it.highC } ?: -Double.MAX_VALUE)
    val temp = { celsius: Double -> FormatTemperature(celsius, units.temperature) }
    val clock = { index: Int -> ClockText(hours[index].time, zone, is24Hour) }
    val at = picked?.coerceIn(0, hours.lastIndex) ?: highAt
    val value = when {
        picked == null -> stringResource(R.string.day_high_low, temp(hours[highAt].temperatureC), clock(highAt), temp(hours[lowAt].temperatureC), clock(lowAt))
        showRange && hasRange -> stringResource(R.string.hour_value_range, clock(at), temp(hours[at].temperatureC), temp(range[at].lowC), temp(range[at].highC), hours[at].precipitationProbability)
        else -> stringResource(R.string.hour_value, clock(at), temp(hours[at].temperatureC), hours[at].precipitationProbability)
    }
    val description = stringResource(
        R.string.day_chart_description,
        temp(hours[lowAt].temperatureC),
        temp(hours[highAt].temperatureC),
        hours.maxOf { it.precipitationProbability },
    )
    Surface(shape = MaterialTheme.shapes.extraLarge, color = scheme.surfaceContainer) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.temperature_and_rain), style = MaterialTheme.typography.labelLarge)
            Readout(value, picked != null, onReset = { picked = null })
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .Scrub(hours.lastIndex, ChartGutter) { picked = it }
                    .ScrubSemantics(description, value, at, hours.lastIndex) { picked = it },
            ) {
                val plot = size.width - ChartGutter.toPx()
                val inset = 6.dp.toPx()
                val rainBottom = size.height - 18.dp.toPx()
                val rainHeight = 40.dp.toPx()
                val rainTop = rainBottom - rainHeight
                val tempTop = 26.dp.toPx()
                val tempBottom = rainTop - 30.dp.toPx()
                val span = (ceiling - floor).coerceAtLeast(1.0)
                val x = { index: Int -> inset + (plot - 2 * inset) * index / hours.lastIndex.coerceAtLeast(1) }
                val y = { celsius: Double -> tempBottom - (tempBottom - tempTop) * ((celsius - floor) / span).toFloat() }
                val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
                drawLine(scheme.outline, Offset(0f, rainTop), Offset(plot, rainTop), 1.dp.toPx(), pathEffect = dash)
                drawLine(scheme.outline, Offset(0f, rainBottom), Offset(plot, rainBottom), 1.dp.toPx())
                val barWidth = minOf((plot - 2 * inset) / hours.size * 0.7f, 10.dp.toPx())
                hours.forEachIndexed { index, hour ->
                    val bar = (rainHeight * hour.precipitationProbability / 100f).coerceAtLeast(1.dp.toPx())
                    drawRoundRect(
                        scheme.primary.copy(alpha = if (hour.precipitationProbability >= LikelyRainPercent) 0.9f else 0.4f),
                        topLeft = Offset(x(index) - barWidth / 2, rainBottom - bar),
                        size = Size(barWidth, bar),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                    )
                }
                if (showRange && hasRange) {
                    val band = Path().apply {
                        range.forEachIndexed { index, step -> if (index == 0) moveTo(x(index), y(step.highC)) else lineTo(x(index), y(step.highC)) }
                        range.indices.reversed().forEach { lineTo(x(it), y(range[it].lowC)) }
                        close()
                    }
                    drawPath(band, scheme.tertiary.copy(alpha = 0.25f))
                }
                val line = Path().apply {
                    hours.forEachIndexed { index, hour -> if (index == 0) moveTo(x(index), y(hour.temperatureC)) else lineTo(x(index), y(hour.temperatureC)) }
                }
                drawPath(line, scheme.tertiary, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                DrawCursor(x(at), y(hours[at].temperatureC), 0f, rainBottom, scheme.tertiary, scheme.surfaceContainer, picked != null)
                listOf(highAt to true, lowAt to false).forEach { (index, above) ->
                    val text = measurer.measure(temp(hours[index].temperatureC), pointStyle)
                    val left = (x(index) - text.size.width / 2).coerceIn(0f, plot - text.size.width)
                    val top = if (above) y(hours[index].temperatureC) - text.size.height - 10.dp.toPx() else y(hours[index].temperatureC) + 10.dp.toPx()
                    drawRoundRect(
                        scheme.surfaceContainer,
                        topLeft = Offset(left - 4.dp.toPx(), top),
                        size = Size(text.size.width + 8.dp.toPx(), text.size.height.toFloat()),
                        cornerRadius = CornerRadius(6.dp.toPx()),
                    )
                    drawText(text, topLeft = Offset(left, top))
                }
                listOf("100%" to rainTop, "0%" to rainBottom).forEach { (label, level) ->
                    val text = measurer.measure(label, labelStyle)
                    drawText(text, topLeft = Offset(size.width - text.size.width, level - text.size.height / 2))
                }
                hours.forEachIndexed { index, hour ->
                    if (index % 3 == 0) {
                        val text = measurer.measure(HourText(hour.time, zone, is24Hour), labelStyle)
                        drawText(text, topLeft = Offset((x(index) - text.size.width / 2).coerceIn(0f, plot - text.size.width), size.height - text.size.height))
                    }
                }
            }
            if (hasRange) {
                FilterChip(
                    selected = showRange,
                    onClick = { showRange = !showRange },
                    label = { Text(stringResource(R.string.model_range)) },
                    leadingIcon = if (showRange) {
                        { Icon(painterResource(R.drawable.ic_check), contentDescription = null, Modifier.size(FilterChipDefaults.IconSize)) }
                    } else {
                        null
                    },
                )
            }
        }
    }
}
