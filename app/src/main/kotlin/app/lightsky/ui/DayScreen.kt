package app.lightsky.ui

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
                    ConditionBadge(day.condition, true, Modifier.size(96.dp))
                }
            }
            if (hours.size >= 2) {
                item { HourlyChart(hours, forecast.zone, units, is24Hour) }
            }
            uncertainty?.daily?.firstOrNull { it.date == date }?.let { spread ->
                val bands = uncertainty.hourly.filter { it.time.atZone(forecast.zone).toLocalDate() == date }
                item { ConfidenceCard(spread, bands, units.temperature) }
            }
            normal?.let { item { NormalCard(it, day.maxC, units.temperature) } }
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

@Composable
private fun HourlyChart(hours: List<hourForecast>, zone: ZoneId, units: appSettings, is24Hour: Boolean) {
    val line = MaterialTheme.colorScheme.tertiary
    val bars = MaterialTheme.colorScheme.primary
    val guide = MaterialTheme.colorScheme.onSurfaceVariant
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = guide)
    val measurer = rememberTextMeasurer()
    val low = hours.minOf { it.temperatureC }
    val high = hours.maxOf { it.temperatureC }
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.temperature_and_rain), style = MaterialTheme.typography.labelLarge)
            val description = stringResource(
                R.string.day_chart_description,
                FormatTemperature(low, units.temperature),
                FormatTemperature(high, units.temperature),
                hours.maxOf { it.precipitationProbability },
            )
            Canvas(
                Modifier.fillMaxWidth().height(160.dp).semantics {
                    contentDescription = description
                },
            ) {
                val labels = 18.dp.toPx()
                val chartHeight = size.height - labels
                val step = size.width / hours.size
                val span = (high - low).coerceAtLeast(1.0)
                hours.forEachIndexed { index, hour ->
                    val h = chartHeight * 0.45f * hour.precipitationProbability / 100f
                    drawRoundRect(
                        bars.copy(alpha = 0.35f),
                        topLeft = Offset(index * step + step * 0.2f, chartHeight - h),
                        size = Size(step * 0.6f, h),
                        cornerRadius = CornerRadius(step * 0.3f),
                    )
                }
                val path = Path()
                hours.forEachIndexed { index, hour ->
                    val x = index * step + step / 2
                    val y = chartHeight * (0.9f - 0.75f * ((hour.temperatureC - low) / span).toFloat())
                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, line, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                hours.forEachIndexed { index, hour ->
                    if (index % 3 == 0) {
                        val text = measurer.measure(HourText(hour.time, zone, is24Hour), labelStyle)
                        drawText(text, topLeft = Offset(index * step + step / 2 - text.size.width / 2, size.height - text.size.height))
                    }
                }
            }
        }
    }
}
