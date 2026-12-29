package app.lightsky.ui

import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import app.lightsky.domain.SkySceneAt
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onPlaced
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.core.animateFloatAsState
import app.kit.ui.StatusMessage
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
import androidx.compose.foundation.layout.fillMaxSize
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
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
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
    val scheme = MaterialTheme.colorScheme
    val list = rememberLazyListState()
    val lead = with(LocalDensity.current) { SheetLead.toPx() }
    val covered by remember(lead) { derivedStateOf { list.SheetTop(lead) <= 0f } }
    val header = animateFloatAsState(if (covered || day == null) 1f else 0f, MaterialTheme.motionScheme.fastEffectsSpec(), label = "header")
    val overSky by remember(day == null) { derivedStateOf { day != null && header.value < 0.5f } }
    val stages = rememberPageStages(day == null)
    val moving = rememberMotion()
    val stage = remember { skyStage() }
    var picked by rememberSaveable(date.toEpochDay(), forecast?.hourly?.firstOrNull()?.time?.epochSecond) { mutableStateOf<Int?>(null) }
    LightStatusIcons(overSky)
    Scaffold(
        topBar = {
            TopAppBar(
                modifier = Modifier.drawBehind { drawRect(scheme.surface, alpha = header.value) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = if (overSky) Color.White else scheme.onSurface,
                    subtitleContentColor = if (overSky) Color.White else scheme.onSurfaceVariant,
                    navigationIconContentColor = if (overSky) Color.White else scheme.onSurface,
                ),
                title = { PageTitle(date.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, locale)) },
                subtitle = { Text(date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back)) }
                },
            )
        },
    ) { padding ->
        if (forecast == null || day == null) {
            StatusMessage(
                title = stringResource(R.string.no_forecast_for_day),
                modifier = Modifier.padding(padding).fillMaxSize(),
                icon = painterResource(R.drawable.ic_cloud_large),
                actionLabel = stringResource(R.string.back),
                onAction = onBack,
            )
            return@Scaffold
        }
        if (!stages.started) return@Scaffold
        val units = state.settings
        val hours = remember(forecast, date) { forecast.hourly.filter { it.time.atZone(forecast.zone).toLocalDate() == date } }
        val dates = forecast.daily.map { it.date }
        val swipe = 56.dp
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        val goTo by rememberUpdatedState(onDay)
        val scene = remember(forecast, day, hours, picked) {
            val hour = picked?.let(hours::getOrNull)
            if (hour != null) SkySceneAt(forecast, hour.time, hour.condition, hour.windSpeedKmh)
            else SkySceneAt(forecast, date.atTime(13, 0).atZone(forecast.zone).toInstant(), day.condition, day.windMaxKmh)
        }
        val shown = rememberUpdatedState(scene)
        val sheetColor = rememberUpdatedState(scheme.surface)
        val sheet = remember(list) { Modifier.ForecastSheet(list) { sheetColor.value } }
        val gutter = Modifier.padding(horizontal = SkyGutter)
        CompositionLocalProvider(LocalPageStages provides stages) {
            BoxWithConstraints { SkyBackdrop({ shown.value }, stage, list, padding.calculateTopPadding(), maxWidth, DaySpacing, moving, { covered }) }
            StatusStrip()
            LazyColumn(
                state = list,
                modifier = Modifier.padding(
                    start = padding.calculateStartPadding(LocalLayoutDirection.current),
                    top = padding.calculateTopPadding(),
                    end = padding.calculateEndPadding(LocalLayoutDirection.current),
                ).pointerInput(date, dates, rtl) {
                    var total = 0f
                    detectHorizontalDragGestures(onDragStart = { total = 0f }, onDragEnd = {
                        val step = when {
                            total < -swipe.toPx() -> 1
                            total > swipe.toPx() -> -1
                            else -> 0
                        } * if (rtl) -1 else 1
                        if (step != 0) dates.getOrNull(dates.indexOf(date) + step)?.let(goTo)
                    }) { change, amount ->
                        change.consume()
                        total += amount
                    }
                },
                contentPadding = PaddingValues(top = HeroTop, bottom = padding.calculateBottomPadding() + LocalBottomBarSpace.current + 24.dp),
                verticalArrangement = Arrangement.spacedBy(DaySpacing),
                cacheWindow = PreparedItems(list),
            ) {
                item {
                    val today = forecast.current.time.atZone(forecast.zone).toLocalDate()
                    val chips = rememberLazyListState((forecast.daily.indexOfFirst { it.date == date } - 1).coerceAtLeast(0))
                    CompositionLocalProvider(LocalContentColor provides Color.White) {
                        Column(Modifier.padding(bottom = 16.dp).onSizeChanged { stage.heroHeight = it.height }) {
                            Column(gutter.semantics(mergeDescendants = true) {}.onPlaced {
                                val width = it.parentLayoutCoordinates?.size?.width ?: 0
                                stage.textBottom = it.positionInParent().y + it.size.height
                                stage.textEnd = if (rtl || width == 0) 1f else (it.positionInParent().x + it.size.width) / width + 0.02f
                            }) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    val size = with(LocalDensity.current) { (88.dp * fontScale.coerceAtMost(1.3f)).toSp() }
                                    Text(
                                        FormatTemperature(day.maxC, units.temperature),
                                        Modifier.alignByBaseline(),
                                        style = MaterialTheme.typography.displayLargeEmphasized.copy(fontSize = size, lineHeight = size * 0.8f, letterSpacing = (-2).sp),
                                        maxLines = 1,
                                    )
                                    Text(FormatTemperature(day.minC, units.temperature), Modifier.alignByBaseline(), style = MaterialTheme.typography.displaySmallEmphasized, maxLines = 1)
                                }
                                Text(ConditionLabel(res, day.condition, true), style = MaterialTheme.typography.headlineMediumEmphasized)
                                val summary = DaySummaryText(res, DaySummary(day, hours, forecast.zone))
                                if (summary != ConditionLabel(res, day.condition, true)) Text(summary, Modifier.padding(top = 2.dp), style = MaterialTheme.typography.titleMediumEmphasized)
                            }
                            Later(ChipsGuess, Modifier.padding(top = 28.dp).onPlaced { stage.hoursTop = it.positionInParent().y }) {
                                LazyRow(
                                    state = chips,
                                    contentPadding = PaddingValues(horizontal = SkyGutter),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(forecast.daily, key = { it.date.toEpochDay() }) { other ->
                                        val selected = other.date == date
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onDay(other.date) },
                                            label = { Text("${DayText(res, other.date, today)} ${other.date.dayOfMonth}", Modifier.padding(vertical = 12.dp)) },
                                            leadingIcon = { Icon(painterResource(ConditionIcon(other.condition)), contentDescription = null, Modifier.size(FilterChipDefaults.IconSize)) },
                                            shape = if (selected) CircleShape else MaterialTheme.shapes.large,
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = ChipGlass,
                                                labelColor = Color.White,
                                                iconColor = Color.White,
                                                selectedContainerColor = ChipGlass,
                                                selectedLabelColor = Color.White,
                                                selectedLeadingIconColor = Color.White,
                                            ),
                                            border = FilterChipDefaults.filterChipBorder(enabled = true, selected = selected, borderColor = Color.Transparent, selectedBorderColor = Color.White, selectedBorderWidth = 2.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    val bands = uncertainty?.hourly.orEmpty().filter { it.time.atZone(forecast.zone).toLocalDate() == date }
                    Box(Modifier.fillMaxWidth().then(sheet).then(gutter)) {
                        if (hours.size >= 2) Later(ChartGuess) { HourlyChart(hours, bands, forecast.zone, units, is24Hour, picked) { picked = it } }
                    }
                }
                uncertainty?.daily?.firstOrNull { it.date == date }?.let { spread ->
                    item { Later(CardGuess) { ConfidenceCard(spread, units.temperature, gutter) } }
                }
                normal?.let { item { Later(CardGuess) { NormalCard(it, day.maxC, units.temperature, gutter, forecastLowC = day.minC) } } }
                item {
                    val clock = { time: Instant -> ClockText(time, forecast.zone, is24Hour) }
                    val rainPeak = hours.maxByOrNull { it.precipitationProbability }?.takeIf { it.precipitationProbability > 0 }
                    val likely = hours.filter { it.precipitationProbability >= LikelyRainPercent }
                    val gale = hours.maxByOrNull { it.windSpeedKmh }?.takeIf { it.windSpeedKmh > 0 }
                    val sunPeak = hours.maxByOrNull { it.uvIndex }?.takeIf { it.uvIndex >= 0.5 }
                    val tiles = listOf(
                        factTile(R.drawable.ic_umbrella, res.getString(R.string.chance_of_rain), "${day.precipitationProbability}%", rainPeak?.let { res.getString(R.string.highest_at, clock(it.time)) }),
                        factTile(
                            R.drawable.ic_droplet,
                            res.getString(R.string.precipitation),
                            FormatPrecipitation(day.precipitationSumMm, units.precipitation),
                            when {
                                day.precipitationSumMm <= 0.0 -> res.getString(R.string.none_expected)
                                likely.isNotEmpty() -> res.getString(R.string.mostly_between, clock(likely.first().time), clock(likely.last().time.plusSeconds(3600)))
                                else -> null
                            },
                        ),
                        factTile(R.drawable.ic_wind, res.getString(R.string.strongest_wind), FormatSpeed(day.windMaxKmh, units.wind), gale?.let { res.getString(R.string.wind_peak_note, clock(it.time), SpeedNumber(it.windGustKmh, units.wind)) }),
                        factTile(R.drawable.ic_sun, res.getString(R.string.uv_index), "${day.uvIndexMax.toInt()} · ${UvLabel(res, day.uvIndexMax)}", sunPeak?.let { res.getString(R.string.highest_at, clock(it.time)) }),
                    )
                    Column(gutter, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        tiles.chunked(2).forEach { row ->
                            Later(FactGuess) {
                                Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    row.forEach { FactTile(it.icon, it.label, it.value, Modifier.weight(1f).fillMaxHeight(), it.note) }
                                }
                            }
                        }
                        Later(FactGuess) { DaylightTile(day.sunrise, day.sunset, forecast.current.time, clock) }
                    }
                }
            }
        }
    }
}

private data class factTile(val icon: Int, val label: String, val value: String, val note: String?)

@Composable
private fun DaylightTile(sunrise: Instant?, sunset: Instant?, now: Instant, clock: (Instant) -> String) {
    val scheme = MaterialTheme.colorScheme
    val length = if (sunrise != null && sunset != null) Duration.between(sunrise, sunset) else null
    Surface(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.extraLarge,
        color = scheme.surfaceContainer,
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(painterResource(R.drawable.ic_sunrise), contentDescription = null, Modifier.size(18.dp), tint = scheme.onSurfaceVariant)
                    Text(stringResource(R.string.moment_daylight), style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                }
                Text(length?.let { stringResource(R.string.hours_minutes, it.toHours().toInt(), (it.toMinutes() % 60).toInt()) } ?: "—", style = MaterialTheme.typography.titleLargeEmphasized)
                if (sunrise != null && sunset != null) {
                    Text(stringResource(R.string.sun_times, clock(sunrise), clock(sunset)), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }
            if (sunrise != null && sunset != null) {
                val share = (now.epochSecond - sunrise.epochSecond).toFloat() / (sunset.epochSecond - sunrise.epochSecond)
                Canvas(Modifier.size(width = 104.dp, height = 58.dp).clearAndSetSemantics {}) {
                    val stroke = 3.dp.toPx()
                    val radius = size.width / 2 - 8.dp.toPx()
                    val base = size.height - 4.dp.toPx()
                    drawLine(scheme.outlineVariant, Offset(0f, base), Offset(size.width, base), 2.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        scheme.tertiary,
                        180f,
                        180f,
                        useCenter = false,
                        topLeft = Offset(center.x - radius, base - radius),
                        size = Size(radius * 2, radius * 2),
                        style = Stroke(stroke, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 6.dp.toPx()))),
                    )
                    if (share in 0f..1f) {
                        val angle = PI * share
                        drawCircle(scheme.tertiary, 6.dp.toPx(), Offset(center.x - radius * cos(angle).toFloat(), base - radius * sin(angle).toFloat()))
                    }
                }
            }
        }
    }
}

@Composable
fun FactTile(icon: Int, label: String, value: String, modifier: Modifier = Modifier, note: String? = null) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(icon), contentDescription = null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(value, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.headlineSmallEmphasized)
            if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private val ChartGutter = 36.dp
private val DaySpacing = 24.dp
private val DayChartHeight = 210.dp
private val ChipsGuess = 48.dp
private val ChartGuess = 420.dp
private val CardGuess = 160.dp
private val FactGuess = 120.dp
private val ChipGlass = Color.White.copy(alpha = 0.12f)
private val MetricIconsWidth = 400.dp
private val Metrics = listOf(
    R.string.temperature to R.drawable.ic_thermometer,
    R.string.wind to R.drawable.ic_wind,
    R.string.uv_index to R.drawable.ic_sun,
)
private const val TemperatureChart = 0
private const val WindChart = 1
private const val UvChart = 2
private const val UvProtection = 3.0

@Composable
private fun HourlyChart(hours: List<hourForecast>, bands: List<temperatureBand>, zone: ZoneId, units: appSettings, is24Hour: Boolean, picked: Int?, onPick: (Int?) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val res = LocalResources.current
    val measurer = rememberTextMeasurer(cacheSize = 32)
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = scheme.onSurfaceVariant)
    val pointStyle = MaterialTheme.typography.labelMediumEmphasized.copy(color = scheme.onSurface)
    var showRange by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    var metric by rememberSaveable { mutableIntStateOf(TemperatureChart) }
    val range = remember(hours, bands) { hours.mapNotNull { hour -> bands.firstOrNull { it.time == hour.time } } }
    val hasRange = range.size == hours.size
    val band = metric == TemperatureChart && showRange && hasRange
    val values = remember(hours, metric) {
        hours.map {
            when (metric) {
                TemperatureChart -> it.temperatureC
                WindChart -> it.windSpeedKmh
                else -> it.uvIndex
            }
        }
    }
    val highAt = remember(values) { values.indices.maxBy { values[it] } }
    val lowAt = remember(values) { values.indices.minBy { values[it] } }
    val floor = if (metric == TemperatureChart) minOf(values[lowAt], range.minOfOrNull { it.lowC } ?: Double.MAX_VALUE) else 0.0
    val ceiling = when (metric) {
        TemperatureChart -> maxOf(values[highAt], range.maxOfOrNull { it.highC } ?: -Double.MAX_VALUE)
        WindChart -> maxOf(values[highAt], hours.maxOf { it.windGustKmh })
        else -> maxOf(values[highAt], UvProtection + 1)
    }
    val temp = { celsius: Double -> FormatTemperature(celsius, units.temperature) }
    val point = { value: Double ->
        when (metric) {
            TemperatureChart -> temp(value)
            WindChart -> FormatSpeed(value, units.wind)
            else -> "UV ${value.roundToInt()}"
        }
    }
    val clock = { index: Int -> ClockText(hours[index].time, zone, is24Hour) }
    val at = picked?.coerceIn(0, hours.lastIndex) ?: highAt
    val hour = hours[at]
    val value = when {
        metric == WindChart && picked == null -> stringResource(R.string.day_wind_peak, FormatSpeed(hour.windSpeedKmh, units.wind), clock(at), SpeedNumber(hour.windGustKmh, units.wind))
        metric == WindChart -> stringResource(R.string.hour_wind_value, clock(at), FormatSpeed(hour.windSpeedKmh, units.wind), CompassLabel(res, hour.windDirectionDegrees), SpeedNumber(hour.windGustKmh, units.wind))
        metric == UvChart && picked == null && hour.uvIndex < 0.5 -> stringResource(R.string.day_uv_none)
        metric == UvChart && picked == null -> stringResource(R.string.day_uv_peak, hour.uvIndex.roundToInt(), clock(at), UvLabel(res, hour.uvIndex))
        metric == UvChart -> stringResource(R.string.moment_uv_value, clock(at), hour.uvIndex.roundToInt(), UvLabel(res, hour.uvIndex))
        picked == null -> stringResource(R.string.day_high_low, temp(values[highAt]), clock(highAt), temp(values[lowAt]), clock(lowAt))
        band -> stringResource(R.string.hour_value_range, clock(at), temp(hour.temperatureC), temp(range[at].lowC), temp(range[at].highC), hour.precipitationProbability)
        else -> stringResource(R.string.hour_value, clock(at), temp(hour.temperatureC), hour.precipitationProbability)
    }
    val description = when (metric) {
        TemperatureChart -> stringResource(R.string.day_chart_description, temp(values[lowAt]), temp(values[highAt]), hours.maxOf { it.precipitationProbability })
        WindChart -> stringResource(R.string.day_wind_description, FormatSpeed(values[highAt], units.wind), FormatSpeed(hours.maxOf { it.windGustKmh }, units.wind))
        else -> stringResource(R.string.day_uv_description, values[highAt].roundToInt())
    }
    Surface(shape = MaterialTheme.shapes.extraLarge, color = scheme.surfaceContainer) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Later(ChipsGuess, Modifier.fillMaxWidth()) { ChoiceGroup(Metrics, metric, onSelect = { metric = it; onPick(null) }, description = stringResource(R.string.chart_metric), modifier = Modifier.fillMaxWidth(), iconsWidth = MetricIconsWidth, labelSelectedOnly = true) }
            Readout(value, picked != null, onReset = { onPick(null) })
            Later(DayChartHeight) {
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .height(DayChartHeight)
                        .Scrub(hours.lastIndex, ChartGutter) {
                            if (it != picked) haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                            onPick(it)
                        }
                        .ScrubSemantics(description, value, at, hours.lastIndex) { onPick(it) },
                ) {
                    val plot = size.width - ChartGutter.toPx()
                    val inset = 6.dp.toPx()
                    val rainBottom = size.height - 18.dp.toPx()
                    val rainHeight = 40.dp.toPx()
                    val rainTop = rainBottom - rainHeight
                    val lineTop = 26.dp.toPx()
                    val lineBottom = rainTop - 30.dp.toPx()
                    val span = (ceiling - floor).coerceAtLeast(1.0)
                    val x = { index: Int -> inset + (plot - 2 * inset) * index / hours.lastIndex.coerceAtLeast(1) }
                    val y = { level: Double -> lineBottom - (lineBottom - lineTop) * ((level - floor) / span).toFloat() }
                    val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
                    drawLine(scheme.outline, Offset(0f, rainTop), Offset(plot, rainTop), 1.dp.toPx(), pathEffect = dash)
                    drawLine(scheme.outline, Offset(0f, rainBottom), Offset(plot, rainBottom), 1.dp.toPx())
                    val barWidth = minOf((plot - 2 * inset) / hours.size * 0.7f, 10.dp.toPx())
                    hours.forEachIndexed { index, step ->
                        val bar = (rainHeight * step.precipitationProbability / 100f).coerceAtLeast(1.dp.toPx())
                        drawRoundRect(
                            scheme.primary.copy(alpha = if (step.precipitationProbability >= LikelyRainPercent) 0.9f else 0.4f),
                            topLeft = Offset(x(index) - barWidth / 2, rainBottom - bar),
                            size = Size(barWidth, bar),
                            cornerRadius = CornerRadius(2.dp.toPx()),
                        )
                    }
                    val Line = { levels: List<Double> ->
                        Path().apply { levels.forEachIndexed { index, level -> if (index == 0) moveTo(x(index), y(level)) else lineTo(x(index), y(level)) } }
                    }
                    if (band) {
                        val area = Path().apply {
                            range.forEachIndexed { index, step -> if (index == 0) moveTo(x(index), y(step.highC)) else lineTo(x(index), y(step.highC)) }
                            range.indices.reversed().forEach { lineTo(x(it), y(range[it].lowC)) }
                            close()
                        }
                        drawPath(area, scheme.tertiary.copy(alpha = 0.25f))
                    }
                    if (metric == WindChart) {
                        drawPath(Line(hours.map { it.windGustKmh }), scheme.tertiary, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 5.dp.toPx()))))
                    }
                    drawPath(Line(values), scheme.tertiary, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    DrawCursor(x(at), y(values[at]), 0f, rainBottom, scheme.tertiary, scheme.surfaceContainer, picked != null)
                    listOfNotNull(highAt to true, (lowAt to false).takeIf { metric == TemperatureChart }).forEach { (index, above) ->
                        val text = measurer.measure(point(values[index]), pointStyle)
                        val left = (x(index) - text.size.width / 2).coerceIn(0f, plot - text.size.width)
                        val top = if (above) y(values[index]) - text.size.height - 10.dp.toPx() else y(values[index]) + 10.dp.toPx()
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
                    val hourLabels = hours.indices.step(3).map { it to measurer.measure(HourText(hours[it].time, zone, is24Hour), labelStyle) }
                    val roomy = hourLabels.sumOf { it.second.size.width + 6.dp.roundToPx() } <= plot
                    hourLabels.forEach { (index, text) ->
                        if (roomy || index % 6 == 0) {
                            drawText(text, topLeft = Offset((x(index) - text.size.width / 2).coerceIn(0f, plot - text.size.width), size.height - text.size.height))
                        }
                    }
                }
            }
            Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) {
                when {
                    metric == WindChart -> ChartKey(scheme.tertiary)
                    metric == UvChart -> Text(stringResource(R.string.uv_protection), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                    hasRange -> FilterChip(
                        selected = showRange,
                        onClick = {
                            showRange = !showRange
                            haptics.Toggle(showRange)
                        },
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
}

@Composable
private fun ChartKey(color: Color) {
    val style = MaterialTheme.typography.labelMedium
    val text = MaterialTheme.colorScheme.onSurfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(Modifier.size(width = 16.dp, height = 3.dp)) { drawLine(color, Offset(0f, center.y), Offset(size.width, center.y), size.height, StrokeCap.Round) }
        Text(stringResource(R.string.wind), style = style, color = text)
        Spacer(Modifier.width(6.dp))
        Canvas(Modifier.size(width = 16.dp, height = 3.dp)) {
            drawLine(color, Offset(0f, center.y), Offset(size.width, center.y), 2.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(1f, 5.dp.toPx())))
        }
        Text(stringResource(R.string.gusts), style = style, color = text)
    }
}
