@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.lightsky.ui

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.lightsky.R
import app.lightsky.domain.DaySummary
import app.lightsky.domain.NextHour
import app.lightsky.domain.appSettings
import app.lightsky.domain.forecast
import app.lightsky.domain.hourForecast
import app.lightsky.domain.nowcast
import app.lightsky.domain.place
import java.time.LocalDate
import java.time.ZoneId

data class nowState(
    val place: place?,
    val forecast: forecast?,
    val nowcast: nowcast?,
    val settings: appSettings,
    val isRefreshing: Boolean = false,
    val isStale: Boolean = false,
    @param:StringRes val error: Int? = null,
)

fun PlaceTitle(res: Resources, place: place?): String {
    if (place == null) return res.getString(R.string.current_location)
    val area = place.region?.substringBefore(",")?.trim().orEmpty()
    return if (area.isEmpty() || area.contains(place.name, ignoreCase = true) || place.name.contains(area, ignoreCase = true)) place.name else "${place.name}, $area"
}

@Composable
fun NowScreen(
    state: nowState,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onRefresh: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    onAllowLocation: () -> Unit = {},
    needsLocation: Boolean = false,
    onHistory: () -> Unit = {},
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (state.place?.isDeviceLocation != false) {
                            Icon(painterResource(R.drawable.ic_location_arrow), contentDescription = stringResource(R.string.current_location), Modifier.size(20.dp))
                        }
                        Text(PlaceTitle(LocalResources.current, state.place), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                subtitle = {
                    state.forecast?.let {
                        val time = ClockText(it.fetchedAt, it.zone, is24Hour)
                        Text(stringResource(if (state.isStale) R.string.offline_updated else R.string.updated, time))
                    }
                },
                actions = {
                    IconButton(onClick = onSearch) {
                        Icon(painterResource(R.drawable.ic_search), contentDescription = stringResource(R.string.places))
                    }
                    IconButton(onClick = onSettings) {
                        Icon(painterResource(R.drawable.ic_gear), contentDescription = stringResource(R.string.settings))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        val forecast = state.forecast
        val refresh = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            state = refresh,
            modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    state = refresh,
                    isRefreshing = state.isRefreshing,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            },
        ) {
            when {
                forecast != null -> ForecastList(state, forecast, is24Hour, padding.calculateBottomPadding(), onOpenDay, onHistory)
                state.error != null && needsLocation -> ErrorState(stringResource(state.error), onAllowLocation, stringResource(R.string.allow_location), stringResource(R.string.choose_place), onSearch)
                state.error != null -> ErrorState(stringResource(state.error), onRefresh, secondaryLabel = stringResource(R.string.choose_place), onSecondary = onSearch)
                else -> NowSkeleton(padding.calculateBottomPadding())
            }
        }
    }
}

@Composable
fun ErrorState(
    message: String,
    onRetry: () -> Unit,
    retryLabel: String = stringResource(R.string.try_again),
    secondaryLabel: String? = null,
    onSecondary: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(painterResource(R.drawable.ic_cloud_large), contentDescription = null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(message, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        Button(onClick = onRetry, shapes = ButtonDefaults.shapes()) { Text(retryLabel) }
        if (secondaryLabel != null) OutlinedButton(onClick = onSecondary, shapes = ButtonDefaults.shapes()) { Text(secondaryLabel) }
    }
}

fun HoursFromNow(forecast: forecast): List<hourForecast> {
    val current = forecast.current
    return forecast.hourly.filter { it.time.isAfter(current.time.minusSeconds(3600)) }.take(24).mapIndexed { index, hour ->
        if (index == 0) hour.copy(temperatureC = current.temperatureC, condition = current.condition, isDay = current.isDay) else hour
    }
}

@Composable
private fun ForecastList(state: nowState, forecast: forecast, is24Hour: Boolean, bottom: Dp, onOpenDay: (LocalDate) -> Unit, onHistory: () -> Unit) {
    val gutter = Modifier.padding(horizontal = 16.dp)
    val hours = remember(forecast) { HoursFromNow(forecast) }
    LazyColumn(
        contentPadding = PaddingValues(top = 8.dp, bottom = bottom + LocalBottomBarSpace.current + 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item { CurrentConditions(forecast, state.settings, gutter.padding(horizontal = 8.dp)) }
        state.nowcast?.let { item { NextHourCard(it.ratesMmPerHour, gutter) } }
        if (hours.isNotEmpty()) item { HourlyStrip(hours, forecast.zone, state.settings, is24Hour) }
        item { DetailGrid(forecast, state.settings, gutter) }
        if (forecast.daily.isNotEmpty()) item { WeekList(forecast, state.settings, onOpenDay, gutter) }
        item {
            OutlinedButton(onClick = onHistory, shapes = ButtonDefaults.shapes(), modifier = gutter.fillMaxWidth()) {
                Icon(painterResource(R.drawable.ic_history), contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.past_weather))
            }
        }
    }
}

@Composable
private fun CurrentConditions(forecast: forecast, settings: appSettings, modifier: Modifier = Modifier) {
    val current = forecast.current
    val today = forecast.daily.firstOrNull()
    val unit = settings.temperature
    val res = LocalResources.current
    Row(modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(FormatTemperature(current.temperatureC, unit), style = MaterialTheme.typography.displayLargeEmphasized)
            Text(ConditionLabel(res, current.condition, current.isDay), style = MaterialTheme.typography.titleLarge)
            Text(
                if (today == null) {
                    stringResource(R.string.feels_like, FormatTemperature(current.feelsLikeC, unit))
                } else {
                    stringResource(
                        R.string.feels_like_high_low,
                        FormatTemperature(current.feelsLikeC, unit),
                        FormatTemperature(today.maxC, unit),
                        FormatTemperature(today.minC, unit),
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ConditionBadge(current.condition, current.isDay, Modifier.size(112.dp))
    }
}

@Composable
private fun NextHourCard(rainPerMinute: List<Float>, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLargeIncreased,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(R.drawable.ic_umbrella), contentDescription = null, Modifier.size(20.dp))
                Text(stringResource(R.string.next_hour), style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(12.dp))
            Text(NextHourText(LocalResources.current, NextHour(rainPerMinute)), style = MaterialTheme.typography.headlineMediumEmphasized)
            Spacer(Modifier.height(20.dp))
            PrecipitationGraph(rainPerMinute, Modifier.fillMaxWidth().height(132.dp))
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(stringResource(R.string.now), "15", "30", "45", stringResource(R.string.minutes, 60)).forEach {
                    Text(it, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun HourlyStrip(hours: List<hourForecast>, zone: ZoneId, settings: appSettings, is24Hour: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle(stringResource(R.string.today), Modifier.padding(horizontal = 24.dp))
        val now = stringResource(R.string.now)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(hours) { index, hour ->
                HourChip(hour, if (index == 0) now else HourText(hour.time, zone, is24Hour), settings, current = index == 0)
            }
        }
    }
}

@Composable
private fun HourChip(hour: hourForecast, label: String, settings: appSettings, current: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        shape = if (current) CircleShape else MaterialTheme.shapes.largeIncreased,
        color = if (current) scheme.primary else scheme.surfaceContainer,
    ) {
        Column(
            Modifier.widthIn(min = 64.dp).padding(horizontal = 12.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
            Icon(
                painterResource(ConditionIcon(hour.condition, hour.isDay)),
                contentDescription = ConditionLabel(LocalResources.current, hour.condition, hour.isDay),
                modifier = Modifier.size(24.dp),
            )
            Text(FormatTemperature(hour.temperatureC, settings.temperature), style = MaterialTheme.typography.titleMediumEmphasized)
            Text(
                "${hour.precipitationProbability}%",
                style = MaterialTheme.typography.labelMedium,
                color = when {
                    current -> LocalContentColor.current
                    hour.precipitationProbability >= 30 -> scheme.primary
                    else -> scheme.onSurfaceVariant
                },
            )
        }
    }
}

private data class detail(val icon: Int, val label: String, val value: String, val note: String)

@Composable
private fun DetailGrid(forecast: forecast, settings: appSettings, modifier: Modifier = Modifier) {
    val c = forecast.current
    val res = LocalResources.current
    val rows = listOf(
        listOf(
            detail(
                R.drawable.ic_wind,
                res.getString(R.string.wind),
                FormatSpeed(c.windSpeedKmh, settings.wind),
                res.getString(R.string.wind_note, CompassLabel(res, c.windDirectionDegrees), SpeedNumber(c.windGustKmh, settings.wind)),
            ),
            detail(R.drawable.ic_droplet, res.getString(R.string.humidity), "${c.humidityPercent}%", res.getString(R.string.dew_point, FormatTemperature(c.dewPointC, settings.temperature))),
        ),
        listOf(
            detail(R.drawable.ic_sun, res.getString(R.string.uv_index), "${c.uvIndex.toInt()}", UvLabel(res, c.uvIndex)),
            detail(R.drawable.ic_eye, res.getString(R.string.visibility), FormatDistance(c.visibilityMeters, settings), VisibilityLabel(res, c.visibilityMeters)),
        ),
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { DetailTile(it, Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
}

@Composable
private fun DetailTile(detail: detail, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.largeIncreased,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(detail.icon), contentDescription = null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(detail.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(detail.value, style = MaterialTheme.typography.titleLargeEmphasized)
            Text(detail.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun WeekList(forecast: forecast, settings: appSettings, onOpenDay: (LocalDate) -> Unit, modifier: Modifier = Modifier) {
    val days = forecast.daily
    val today = forecast.current.time.atZone(forecast.zone).toLocalDate()
    val weekLow = days.minOf { it.minC }
    val weekHigh = days.maxOf { it.maxC }
    val res = LocalResources.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle(pluralStringResource(R.plurals.next_days, days.size, days.size), Modifier.padding(horizontal = 8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            days.forEachIndexed { index, day ->
                SegmentedListItem(
                    onClick = { onOpenDay(day.date) },
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = days.size),
                    colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    leadingContent = {
                        Icon(painterResource(ConditionIcon(day.condition)), contentDescription = ConditionLabel(res, day.condition, true))
                    },
                    supportingContent = { Text(DaySummaryText(res, DaySummary(day, forecast.hourly, forecast.zone))) },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                FormatTemperature(day.minC, settings.temperature),
                                modifier = Modifier.widthIn(min = 28.dp),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                            )
                            TemperatureRangeBar(day.minC, day.maxC, weekLow, weekHigh, Modifier.width(72.dp))
                            Text(
                                FormatTemperature(day.maxC, settings.temperature),
                                modifier = Modifier.widthIn(min = 28.dp),
                                style = MaterialTheme.typography.bodyLargeEmphasized,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    },
                ) {
                    Text(DayText(res, day.date, today))
                }
            }
        }
    }
}
