@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.lightsky.ui

import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.animateColorAsState
import kotlin.math.abs
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.core.animateDpAsState
import app.lightsky.domain.outsideActivity
import app.lightsky.domain.tileSetting
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import app.lightsky.domain.LikelyRainPercent
import kotlin.math.roundToInt
import app.lightsky.domain.airQualityHour
import app.lightsky.domain.airQualityBand
import app.lightsky.domain.airQuality
import app.lightsky.domain.airPollutant
import app.lightsky.domain.PollutantValue
import app.lightsky.domain.PollutantShare
import app.lightsky.domain.MainPollutant
import app.lightsky.domain.AirQualityBand
import app.lightsky.domain.AirQualityAt
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import app.lightsky.domain.alertSeverity
import app.lightsky.domain.dayForecast
import app.lightsky.domain.weatherAlert
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import java.time.Instant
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
    val air: airQuality? = null,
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
    onChoose: (place?) -> Unit = {},
    alerts: List<weatherAlert> = emptyList(),
    onOpenAlert: (weatherAlert) -> Unit = {},
    onTiles: (List<tileSetting>) -> Unit = {},
    onActivity: (outsideActivity) -> Unit = {},
    onWeekHourly: (Boolean) -> Unit = {},
) {
    var placeSheet by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val list = rememberLazyListState()
    val density = LocalDensity.current
    val compact by remember(density) { derivedStateOf { list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > with(density) { CompactAfter.toPx() } } }
    val covered by remember(density) { derivedStateOf { list.SheetTop(with(density) { SheetLead.toPx() }) <= 0f } }
    val scheme = MaterialTheme.colorScheme
    val header by animateColorAsState(scheme.surface.copy(alpha = if (covered || state.forecast == null) 1f else 0f), MaterialTheme.motionScheme.fastEffectsSpec(), label = "header")
    val moving = rememberMotion()
    val tilt = rememberTilt(moving && !covered && state.forecast != null)
    val shift = remember { Animatable(0f) }
    val reach = with(density) { SwipeThreshold.toPx() }
    val drift = { tilt().let { Offset((it.x - if (moving) shift.value / reach else 0f).coerceIn(-1f, 1f), it.y) } }
    if (placeSheet) PlaceSheet(state.settings, onChoose, onSearch, onDismiss = { placeSheet = false })
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = header),
                title = {
                    Row(
                        Modifier.clip(MaterialTheme.shapes.large).clickable(onClickLabel = stringResource(R.string.places), role = Role.Button) { placeSheet = true }.padding(end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (state.place?.isDeviceLocation != false) {
                            Icon(painterResource(R.drawable.ic_location_arrow), contentDescription = stringResource(R.string.current_location), Modifier.size(20.dp))
                        }
                        PageTitle(state.place?.name ?: stringResource(R.string.current_location), Modifier.weight(1f, fill = false))
                        Icon(painterResource(R.drawable.ic_chevron_down), contentDescription = null, Modifier.size(20.dp))
                    }
                },
                subtitle = {
                    val area = state.place?.region?.substringBefore(",")?.trim()?.takeIf { it.isNotEmpty() && !it.equals(state.place.name, ignoreCase = true) }
                    val updated = state.forecast?.let {
                        stringResource(if (state.isStale) R.string.offline_updated else R.string.updated, ClockText(it.fetchedAt, it.zone, is24Hour))
                    }
                    Text(listOfNotNull(area, updated).joinToString(" · "), maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                actions = {
                    val current = state.forecast?.current
                    AnimatedVisibility(
                        compact && current != null,
                        enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) + expandHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
                        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) + shrinkHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
                    ) {
                        if (current != null) {
                            Row(
                                Modifier.padding(horizontal = 4.dp).semantics(mergeDescendants = true) {},
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    painterResource(ConditionIcon(current.condition, current.isDay)),
                                    contentDescription = ConditionLabel(LocalResources.current, current.condition, current.isDay),
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(FormatTemperature(current.temperatureC, state.settings.temperature), style = MaterialTheme.typography.titleLargeEmphasized)
                            }
                        }
                    }
                    IconButton(onClick = onSearch) {
                        Icon(painterResource(R.drawable.ic_search), contentDescription = stringResource(R.string.places))
                    }
                    IconButton(onClick = onSettings) {
                        Icon(painterResource(R.drawable.ic_gear), contentDescription = stringResource(R.string.settings))
                    }
                },
            )
        },
    ) { padding ->
        val forecast = state.forecast
        val refresh = rememberPullToRefreshState()
        if (forecast != null) Sky(forecast.current.condition, forecast.current.isDay, list, padding.calculateTopPadding(), moving, drift, swiping = { shift.value != 0f })
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onRefresh()
            },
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
                forecast != null -> PlaceSwipe(state.settings, state.place, shift, onChoose) { places, index, step ->
                    ForecastList(state, forecast, is24Hour, padding.calculateBottomPadding(), onOpenDay, onHistory, list, alerts, onOpenAlert, places, index, step, onTiles, onActivity, onWeekHourly, moving, drift)
                }
                state.error != null && needsLocation -> ErrorState(stringResource(state.error), onAllowLocation, stringResource(R.string.allow_location), stringResource(R.string.choose_place), onSearch)
                state.error != null -> ErrorState(stringResource(state.error), onRefresh, secondaryLabel = stringResource(R.string.choose_place), onSecondary = onSearch)
                else -> NowSkeleton(padding.calculateBottomPadding())
            }
        }
    }
}

private val CompactAfter = 60.dp
private val HeroFades = 70.dp
private val HeroFadeLength = 80.dp
private val HeroLean = 8.dp
private const val HeroHold = 0.55f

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
private fun ForecastList(
    state: nowState,
    forecast: forecast,
    is24Hour: Boolean,
    bottom: Dp,
    onOpenDay: (LocalDate) -> Unit,
    onHistory: () -> Unit,
    list: LazyListState,
    alerts: List<weatherAlert>,
    onOpenAlert: (weatherAlert) -> Unit,
    places: Int,
    placeIndex: Int,
    onStep: (Int) -> Unit,
    onTiles: (List<tileSetting>) -> Unit,
    onActivity: (outsideActivity) -> Unit,
    onWeekHourly: (Boolean) -> Unit,
    moving: Boolean,
    drift: () -> Offset,
) {
    val scheme = MaterialTheme.colorScheme
    var editing by rememberSaveable { mutableStateOf(false) }
    if (editing) TileEditor(state.settings.tiles, onTiles, onDismiss = { editing = false })
    val gutter = Modifier.padding(horizontal = 16.dp)
    val haptics = LocalHapticFeedback.current
    val hours = remember(forecast) { HoursFromNow(forecast) }
    var picked by rememberSaveable(forecast.point.latitude, forecast.point.longitude) { mutableIntStateOf(0) }
    val hour = hours.getOrNull(picked)?.takeIf { picked > 0 }
    val air = state.air?.let { AirQualityAt(it, hour?.time ?: forecast.current.time) }
    val warning = alerts.maxByOrNull { if (it.severity == alertSeverity.Unknown) -1 else it.severity.ordinal }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = list,
        contentPadding = PaddingValues(top = 8.dp, bottom = bottom + LocalBottomBarSpace.current + 24.dp),
        verticalArrangement = Arrangement.spacedBy(ForecastSpacing),
    ) {
        item {
            Column(
                Modifier.padding(bottom = 8.dp).graphicsLayer {
                    val scroll = if (list.firstVisibleItemIndex == 0) list.firstVisibleItemScrollOffset.toFloat() else 0f
                    if (moving) translationY = scroll * HeroHold
                    alpha = 1f - ((scroll - HeroFades.toPx()) / HeroFadeLength.toPx()).coerceIn(0f, 1f)
                },
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (places > 1) PlaceDots(places, placeIndex, onStep, gutter.padding(horizontal = 8.dp))
                CurrentConditions(forecast, state.settings, drift, gutter.padding(horizontal = 8.dp))
            }
        }
        item {
            Column(Modifier.fillMaxWidth().ForecastSheet(list, scheme.surface, scheme.scrim), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                warning?.let { WarningBar(it, ZoneId.systemDefault(), is24Hour, { onOpenAlert(it) }, gutter) }
                MomentCardView(forecast, state.nowcast?.ratesMmPerHour.orEmpty(), state.settings, is24Hour, gutter)
            }
        }
        if (hours.isNotEmpty()) item { HourlyStrip(hours, forecast, state.settings, is24Hour, picked, onSelect = {
                if (it != picked) haptics.Tick()
                picked = it
            }) }
        item {
            Column(gutter, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TileGrid(forecast, hour, hours, state.settings, air, onActivity, is24Hour)
                EditTilesButton(onClick = { editing = true })
            }
        }
        if (forecast.daily.isNotEmpty()) item { WeekList(forecast, state.settings, onOpenDay, alerts, onWeekHourly, is24Hour, gutter) }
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
private fun CurrentConditions(forecast: forecast, settings: appSettings, drift: () -> Offset, modifier: Modifier = Modifier) {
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
            forecast.yesterdayC?.let {
                Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(painterResource(R.drawable.ic_history), contentDescription = null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        YesterdayText(res, current.temperatureC, it, unit),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        HeroIcon(
            current.condition,
            current.isDay,
            Modifier.size(120.dp).graphicsLayer {
                val lean = drift()
                translationX = -lean.x * HeroLean.toPx()
                translationY = -lean.y * HeroLean.toPx() / 2
            },
        )
    }
}

@Composable
private fun WarningBar(alert: weatherAlert, zone: ZoneId, is24Hour: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val res = LocalResources.current
    val headline = listOfNotNull(AlertWindow(res, alert, zone, is24Hour), SeverityLabel(res, alert.severity)).joinToString(" · ")
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(start = 16.dp, top = 8.dp, end = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(painterResource(R.drawable.ic_warning), contentDescription = stringResource(R.string.warning))
            Column(Modifier.weight(1f)) {
                Text(alert.title, style = MaterialTheme.typography.titleMediumEmphasized)
                if (headline.isNotEmpty()) Text(headline, style = MaterialTheme.typography.bodySmall)
            }
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, Modifier.size(20.dp))
        }
    }
}

sealed interface stripItem {
    data class hour(val index: Int) : stripItem
    data class day(val date: LocalDate) : stripItem
    data class sun(val time: Instant, val rise: Boolean) : stripItem
}

fun StripItems(hours: List<hourForecast>, days: List<dayForecast>, now: Instant, zone: ZoneId): List<stripItem> {
    val events = days.flatMap { day -> listOfNotNull(day.sunrise?.let { stripItem.sun(it, true) }, day.sunset?.let { stripItem.sun(it, false) }) }
        .filter { it.time.isAfter(now) }
        .sortedBy { it.time }
    return hours.flatMapIndexed { index, hour ->
        val date = hour.time.atZone(zone).toLocalDate()
        val newDay = index > 0 && date != hours[index - 1].time.atZone(zone).toLocalDate()
        val end = hour.time.plusSeconds(3600)
        listOfNotNull(stripItem.day(date).takeIf { newDay }, stripItem.hour(index)) +
            events.filter { !it.time.isBefore(hour.time) && it.time.isBefore(end) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HourlyStrip(hours: List<hourForecast>, forecast: forecast, settings: appSettings, is24Hour: Boolean, selected: Int, onSelect: (Int) -> Unit) {
    val zone = forecast.zone
    val res = LocalResources.current
    val items = remember(hours, forecast) { StripItems(hours, forecast.daily, forecast.current.time, zone) }
    val today = forecast.current.time.atZone(zone).toLocalDate()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.padding(horizontal = 24.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(stringResource(R.string.next_24_hours), Modifier.weight(1f))
            if (selected > 0) {
                val label = stringResource(R.string.back_to_now)
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                    tooltip = { PlainTooltip { Text(label) } },
                    state = rememberTooltipState(),
                ) {
                    FilledTonalIconButton(onClick = { onSelect(0) }, shapes = IconButtonDefaults.shapes()) {
                        Icon(painterResource(R.drawable.ic_undo), contentDescription = label)
                    }
                }
            }
        }
        val now = stringResource(R.string.now)
        val canPick = hours.any(::HasDetails)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(items) { item ->
                when (item) {
                    is stripItem.hour -> {
                        val index = item.index
                        HourChip(hours[index], if (index == 0) now else HourText(hours[index].time, zone, is24Hour), settings, index == selected, if (canPick) ({ onSelect(index) }) else null)
                    }
                    is stripItem.day -> DayMark(DayText(res, item.date, today))
                    is stripItem.sun -> SunMark(item.rise, ClockText(item.time, zone, is24Hour))
                }
            }
        }
    }
}

@Composable
private fun DayMark(label: String) {
    Column(
        Modifier.padding(vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = MaterialTheme.typography.labelMediumEmphasized, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box(Modifier.size(width = 2.dp, height = 72.dp).background(MaterialTheme.colorScheme.outlineVariant, CircleShape))
    }
}

@Composable
private fun SunMark(rise: Boolean, time: String) {
    val label = stringResource(if (rise) R.string.sunrise else R.string.sunset)
    Column(
        Modifier.widthIn(min = 44.dp).clearAndSetSemantics { contentDescription = "$label $time" },
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(painterResource(if (rise) R.drawable.ic_sunrise else R.drawable.ic_sunset), contentDescription = null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.tertiary)
        Text(time, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HourChip(hour: hourForecast, label: String, settings: appSettings, current: Boolean, onClick: (() -> Unit)?) {
    val scheme = MaterialTheme.colorScheme
    val shape = if (current) CircleShape else MaterialTheme.shapes.largeIncreased
    val color = if (current) scheme.primary else scheme.surfaceContainer
    val lift by animateFloatAsState(if (current) 1f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "lift")
    val raised = Modifier.graphicsLayer { translationY = -4.dp.toPx() * lift }
    val elevation = 3.dp * lift.coerceAtLeast(0f)
    val content = @Composable {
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
                    hour.precipitationProbability >= LikelyRainPercent -> scheme.primary
                    else -> scheme.onSurfaceVariant
                },
            )
        }
    }
    if (onClick == null) {
        Surface(modifier = raised.semantics(mergeDescendants = true) {}, shape = shape, color = color, shadowElevation = elevation, content = content)
    } else {
        Surface(selected = current, onClick = onClick, modifier = raised.semantics { role = Role.RadioButton }, shape = shape, color = color, shadowElevation = elevation, content = content)
    }
}

private val TileDial = 32.dp

data class detail(val icon: Int, val label: String, val value: String, val note: String, val windFrom: Int? = null, val extra: (@Composable (Modifier) -> Unit)? = null, val footer: (@Composable () -> Unit)? = null)

@Composable
fun DetailTile(detail: detail, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.largeIncreased,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Box {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(painterResource(detail.icon), contentDescription = null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(detail.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(detail.value, style = MaterialTheme.typography.titleLargeEmphasized)
                Text(detail.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                detail.footer?.invoke()
            }
            detail.windFrom?.let { WindDial(it, Modifier.align(Alignment.TopEnd).padding(8.dp).size(TileDial)) }
            detail.extra?.invoke(Modifier.align(Alignment.TopEnd).padding(8.dp).size(TileDial))
        }
    }
}

fun TurnToward(from: Float, target: Float): Float = from + ((target - from) % 360f + 540f) % 360f - 180f

@Composable
private fun WindDial(windFrom: Int, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val heading = (windFrom + 180) % 360f
    val turn = remember { Animatable(heading) }
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(heading) { turn.animateTo(TurnToward(turn.value, heading), spec) }
    Canvas(modifier.clearAndSetSemantics {}) {
        val ring = 2.dp.toPx()
        drawCircle(scheme.outlineVariant, size.minDimension / 2 - ring / 2, style = Stroke(ring))
        drawLine(scheme.onSurfaceVariant, Offset(center.x, 0f), Offset(center.x, 6.dp.toPx()), ring)
        rotate(turn.value) {
            val tip = 9.dp.toPx()
            val arrow = Path().apply {
                moveTo(center.x, center.y - tip)
                lineTo(center.x + tip * 0.62f, center.y + tip * 0.85f)
                lineTo(center.x, center.y + tip * 0.45f)
                lineTo(center.x - tip * 0.62f, center.y + tip * 0.85f)
                close()
            }
            drawPath(arrow, scheme.primary)
        }
    }
}

@Composable
private fun WeekList(
    forecast: forecast,
    settings: appSettings,
    onOpenDay: (LocalDate) -> Unit,
    alerts: List<weatherAlert>,
    onWeekHourly: (Boolean) -> Unit,
    is24Hour: Boolean,
    modifier: Modifier = Modifier,
) {
    val days = forecast.daily
    val today = forecast.current.time.atZone(forecast.zone).toLocalDate()
    val weekLow = days.minOf { it.minC }
    val weekHigh = days.maxOf { it.maxC }
    val res = LocalResources.current
    val hourly = settings.weekHourly && forecast.hourly.size > 24
    val morph = LocalDayMorph.current
    val count = if (hourly) WeekDays.coerceAtMost(days.size) else days.size
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(pluralStringResource(R.plurals.next_days, count, count), Modifier.weight(1f))
            if (forecast.hourly.size > 24) ChoiceGroup(
                WeekViews,
                selected = if (hourly) 1 else 0,
                onSelect = { onWeekHourly(it == 1) },
                description = stringResource(R.string.forecast_view),
                modifier = Modifier.width(WeekToggleWidth),
                iconsOnly = true,
            )
        }
        if (hourly) WeekChart(forecast, settings, alerts, is24Hour, onOpenDay)
        else Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            days.forEachIndexed { index, day ->
                SegmentedListItem(
                    onClick = {
                        morph?.Open(day.date)
                        onOpenDay(day.date)
                    },
                    modifier = Modifier.DayOrigin(morph, day.date),
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = days.size),
                    colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    leadingContent = {
                        Column(Modifier.widthIn(min = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(painterResource(ConditionIcon(day.condition)), contentDescription = ConditionLabel(res, day.condition, true))
                            if (day.precipitationProbability >= LikelyRainPercent) {
                                Text("${day.precipitationProbability}%", style = MaterialTheme.typography.labelSmallEmphasized, color = MaterialTheme.colorScheme.primary, maxLines = 1, softWrap = false)
                            }
                        }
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
                            TemperatureRangeBar(day.minC, day.maxC, weekLow, weekHigh, Modifier.width(72.dp), now = forecast.current.temperatureC.takeIf { day.date == today })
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

private val WeekViews = listOf(R.string.view_list to R.drawable.ic_list, R.string.view_hourly to R.drawable.ic_chart)
private val WeekToggleWidth = 112.dp

@Composable
private fun PlaceDots(count: Int, index: Int, onStep: (Int) -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val res = LocalResources.current
    val description = stringResource(R.string.place_position, index + 1, count)
    Row(modifier.clearAndSetSemantics {
        contentDescription = description
        customActions = listOfNotNull(
            CustomAccessibilityAction(res.getString(R.string.next_place)) { onStep(1); true }.takeIf { index < count - 1 },
            CustomAccessibilityAction(res.getString(R.string.previous_place)) { onStep(-1); true }.takeIf { index > 0 },
        )
    }, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { dot ->
            val width by animateDpAsState(if (dot == index) 18.dp else 6.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "dot")
            Box(Modifier.size(width, 6.dp).background(if (dot == index) scheme.primary else scheme.outline, CircleShape))
        }
    }
}

@Composable
private fun PlaceSwipe(settings: appSettings, selected: place?, shift: Animatable<Float, AnimationVector1D>, onChoose: (place?) -> Unit, content: @Composable (Int, Int, (Int) -> Unit) -> Unit) {
    val places = remember(settings.savedPlaces) { listOf<place?>(null) + settings.savedPlaces.filter { !it.isDeviceLocation } }
    val index = places.indexOf(selected).coerceAtLeast(0)
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val threshold = with(LocalDensity.current) { SwipeThreshold.toPx() }
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val go = { step: Int ->
        if (index + step in places.indices) {
            haptics.Tick()
            onChoose(places[index + step])
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(places, index) {
                if (places.size < 2) return@pointerInput
                var dragged = 0f
                detectHorizontalDragGestures(
                    onDragStart = { dragged = 0f },
                    onDragEnd = {
                        val step = when {
                            dragged <= -threshold && index < places.lastIndex -> 1
                            dragged >= threshold && index > 0 -> -1
                            else -> 0
                        }
                        if (step != 0) go(step)
                        scope.launch { shift.animateTo(0f, spec) }
                    },
                    onDragCancel = { scope.launch { shift.animateTo(0f, spec) } },
                ) { change, amount ->
                    change.consume()
                    dragged += amount
                    scope.launch { shift.snapTo(dragged * 0.5f) }
                }
            }
            .graphicsLayer {
                translationX = shift.value
                alpha = 1f - (abs(shift.value) / (threshold * 2)).coerceIn(0f, 0.4f)
            },
    ) { content(places.size, index, go) }
}

private val SwipeThreshold = 56.dp

fun HasDetails(hour: hourForecast) = hour.humidityPercent > 0 || hour.windSpeedKmh > 0.0 || hour.visibilityMeters > 0.0

private val Pollutants = airPollutant.entries

@Composable
fun AirQualityTile(hour: airQualityHour, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val res = LocalResources.current
    var open by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val turn = animateFloatAsState(if (open) 180f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "chevron")
    val band = AirQualityBand(hour.europeanAqi)
    val bands = res.getStringArray(R.array.air_bands)
    val names = res.getStringArray(R.array.pollutants)
    val severity = when (band) {
        airQualityBand.Good, airQualityBand.Fair -> scheme.primary
        airQualityBand.Moderate -> scheme.tertiary
        else -> scheme.error
    }
    Surface(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.largeIncreased, color = scheme.surfaceContainer) {
        Column(
            Modifier
                .clickable(onClickLabel = stringResource(if (open) R.string.hide_details else R.string.show_details), role = Role.Button) {
                    open = !open
                    haptics.Toggle(open)
                }
                .padding(16.dp)
                .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec()),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(R.drawable.ic_leaf), contentDescription = null, Modifier.size(18.dp), tint = scheme.onSurfaceVariant)
                Text(stringResource(R.string.air_quality), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                Icon(painterResource(R.drawable.ic_chevron_down), contentDescription = null, Modifier.size(20.dp).graphicsLayer { rotationZ = turn.value }, tint = scheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${hour.europeanAqi}", style = MaterialTheme.typography.titleLargeEmphasized)
                Text(bands[band.ordinal], style = MaterialTheme.typography.titleMediumEmphasized, color = severity)
            }
            Text(
                stringResource(R.string.main_pollutant, names[MainPollutant(hour).ordinal]),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
            Canvas(Modifier.fillMaxWidth().padding(top = 8.dp).height(16.dp).clearAndSetSemantics {}) {
                val gap = 2.dp.toPx()
                val segment = (size.width - gap * (bands.size - 1)) / bands.size
                val bar = 8.dp.toPx()
                bands.indices.forEach { index ->
                    drawRoundRect(
                        if (index == band.ordinal) severity else scheme.outlineVariant,
                        topLeft = Offset(index * (segment + gap), (size.height - bar) / 2),
                        size = Size(segment, bar),
                        cornerRadius = CornerRadius(bar / 2),
                    )
                }
                val marker = Offset(size.width * (hour.europeanAqi.coerceIn(0, 119) / 120f), size.height / 2)
                drawCircle(scheme.surfaceContainer, 8.dp.toPx(), marker)
                drawCircle(severity, 5.dp.toPx(), marker)
            }
            Row(Modifier.fillMaxWidth().clearAndSetSemantics {}, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(bands.first(), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                Text(bands.last(), style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
            }
            if (open) {
                Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pollutants.forEach { pollutant ->
                        Row(Modifier.semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(names[pollutant.ordinal], Modifier.width(48.dp), style = MaterialTheme.typography.bodyMedium)
                            Canvas(Modifier.weight(1f).height(6.dp)) {
                                val corner = CornerRadius(size.height / 2)
                                drawRoundRect(scheme.outlineVariant, cornerRadius = corner)
                                drawRoundRect(severity, size = Size(size.width * PollutantShare(hour, pollutant), size.height), cornerRadius = corner)
                            }
                            Text(
                                stringResource(R.string.micrograms, PollutantValue(hour, pollutant).roundToInt()),
                                Modifier.widthIn(min = 72.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.End,
                            )
                        }
                    }
                    Text(stringResource(R.string.air_note), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }
        }
    }
}
