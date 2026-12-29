@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.lightsky.ui

import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.lazy.itemsIndexed
import app.lightsky.domain.SkySceneAt
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.BoxWithConstraints
import app.kit.ui.RefreshBox
import app.kit.ui.StatusMessage
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.animation.core.AnimationVector1D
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.lightsky.R
import app.lightsky.domain.DaySummary
import app.lightsky.domain.appSettings
import app.lightsky.domain.forecast
import app.lightsky.domain.hourForecast
import app.lightsky.domain.nowcast
import app.lightsky.domain.place
import app.lightsky.domain.alertSeverity
import app.lightsky.domain.dayForecast
import app.lightsky.domain.weatherAlert
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.graphics.CompositingStrategy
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
    val header = animateFloatAsState(if (covered || state.forecast == null) 1f else 0f, MaterialTheme.motionScheme.fastEffectsSpec(), label = "header")
    val overSky by remember(state.forecast == null) { derivedStateOf { state.forecast != null && header.value < 0.5f } }
    val stages = rememberPageStages(state.forecast == null)
    val moving = rememberMotion()
    val tilt = rememberTilt(moving && !covered && state.forecast != null)
    LightStatusIcons(overSky)
    val ink = if (overSky) Color.White else scheme.onSurface
    val quietInk = if (overSky) Color.White else scheme.onSurfaceVariant
    val shift = remember { Animatable(0f) }
    val reach = with(density) { SwipeThreshold.toPx() }
    val drift = { tilt().let { Offset((it.x - if (moving) shift.value / reach else 0f).coerceIn(-1f, 1f), it.y) } }
    if (placeSheet) PlaceSheet(state.settings, onChoose, onSearch, onDismiss = { placeSheet = false })
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                modifier = Modifier.drawBehind { drawRect(scheme.surface, alpha = header.value) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = ink,
                    subtitleContentColor = quietInk,
                    actionIconContentColor = quietInk,
                ),
                title = {
                    Row(
                        Modifier.padding(start = 4.dp).clip(MaterialTheme.shapes.large).clickable(onClickLabel = stringResource(R.string.places), role = Role.Button) { placeSheet = true }.padding(horizontal = 4.dp),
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
                    Text(listOfNotNull(area, updated).joinToString(" · "), Modifier.padding(start = 8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                actions = {
                    val current = state.forecast?.current
                    ExpandAndFade(compact && current != null) {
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
        if (!stages.started) return@Scaffold
        val forecast = state.forecast
        val top = padding.calculateTopPadding()
        val direction = LocalLayoutDirection.current
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val stage = remember { skyStage() }
            val strip = forecast?.let { rememberHourStrip(it) }
            val hours = remember(forecast) { forecast?.let(::HoursFromNow).orEmpty() }
            val peek = maxOf(LocalBottomBarSpace.current + 12.dp, SheetPeek)
            val heroHeight = (maxHeight - top - HeroTop - ForecastSpacing + SheetLead - peek).coerceIn(0.dp, HeroMax)
            if (forecast != null && strip != null) CompositionLocalProvider(LocalPageStages provides stages) {
                SkyBackdrop({ SkySceneAt(forecast, hours, strip.position) }, stage, list, top, maxWidth, ForecastSpacing, moving, { covered }, { strip.busy }, { strip.playing }, drift, forecast.point)
            }
            if (forecast != null) StatusStrip()
            CompositionLocalProvider(LocalPageMoving provides remember(list) { { list.isScrollInProgress } }, LocalPageStages provides stages) {
                RefreshBox(
                    refreshing = state.isRefreshing,
                    onRefresh = {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        onRefresh()
                    },
                    modifier = Modifier.fillMaxSize().padding(start = padding.calculateStartPadding(direction), top = top, end = padding.calculateEndPadding(direction)),
                ) {
                    when {
                        forecast != null && strip != null -> PlaceSwipe(state.settings, state.place, shift, onChoose) { places, index, step ->
                            ForecastList(state, forecast, hours, strip, stage, heroHeight, this@BoxWithConstraints.maxWidth, is24Hour, padding.calculateBottomPadding(), onOpenDay, onHistory, list, alerts, onOpenAlert, places, index, step, onTiles, onActivity, onWeekHourly, moving)
                        }
                        state.error != null -> StatusMessage(
                            title = stringResource(state.error),
                            modifier = Modifier.fillMaxSize(),
                            icon = painterResource(R.drawable.ic_cloud_large),
                            body = when (state.error) {
                                R.string.error_no_fix -> stringResource(R.string.error_no_fix_help)
                                R.string.error_offline -> stringResource(R.string.check_connection)
                                else -> null
                            },
                            actionLabel = stringResource(if (needsLocation) R.string.allow_location else R.string.try_again),
                            onAction = if (needsLocation) onAllowLocation else onRefresh,
                            secondaryLabel = stringResource(R.string.choose_place),
                            onSecondary = onSearch,
                        )
                        else -> NowSkeleton(padding.calculateBottomPadding())
                    }
                }
            }
        }
    }
}

private val CompactAfter = 60.dp
private val SectionGap = 20.dp
private val CardGuess = 340.dp
private val DayRowHeight = 88.dp
private val HeaderGuess = 56.dp
private val HeroFades = 90.dp
private val HeroFadeLength = 180.dp
private val SheetPeek = 96.dp
private val HeroMax = 760.dp
private const val PrepareAfterMillis = 500L
private const val HeroHold = 0.5f

private fun LazyListState.HeroScroll(stage: skyStage) = if (firstVisibleItemIndex == 0) ScrollPastHero(stage.heroHeight) else 0f

private fun Density.HeroOpacity(list: LazyListState, stage: skyStage) = 1f - ((list.HeroScroll(stage) - HeroFades.toPx()) / HeroFadeLength.toPx()).coerceIn(0f, 1f)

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
    hours: List<hourForecast>,
    strip: hourStrip,
    stage: skyStage,
    heroHeight: Dp,
    width: Dp,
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
) {
    val scheme = MaterialTheme.colorScheme
    val sheetColor = rememberUpdatedState(scheme.surface)
    val sheet = remember(list) { Modifier.ForecastSheet(list) { sheetColor.value } }
    var editing by rememberSaveable { mutableStateOf(false) }
    if (editing) TileEditor(state.settings.tiles, onTiles, onDismiss = { editing = false })
    val gutter = Modifier.padding(horizontal = SkyGutter)
    val picked = strip.settled
    val hour = hours.getOrNull(picked)?.takeIf { picked > 0 && HasDetails(it) }
    val air = state.air?.let { AirQualityAt(it, hour?.time ?: forecast.current.time) }
    val warning = alerts.maxByOrNull { if (it.severity == alertSeverity.Unknown) -1 else it.severity.ordinal }
    val tiles = rememberTileRows(forecast, hour, hours, state.settings, air, onActivity, is24Hour)
    val resources = LocalResources.current
    val live = LocalLiveSky.current
    val tileWidth = (width - SkyGutter * 2 - TileGap) / 2
    LaunchedEffect(list, strip) {
        try {
            snapshotFlow { list.isScrollInProgress || skyPace.weak && strip.busy && !strip.playing }.collect { skyPace.scrolling = it }
        } finally {
            skyPace.scrolling = false
        }
    }
    val stages = LocalPageStages.current
    LaunchedEffect(tiles.shots, live, tileWidth) {
        if (!live) return@LaunchedEffect
        snapshotFlow { stages?.open != false }.first { it }
        delay(PrepareAfterMillis)
        tiles.shots.forEach {
            snapshotFlow { list.isScrollInProgress || strip.busy }.first { moving -> !moving }
            LoadPicture(resources, it, tileWidth.value, (if (it.moonRadius > 0f) TileHeight else PictureHeight).value)
        }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = list,
        contentPadding = PaddingValues(top = HeroTop, bottom = bottom + LocalBottomBarSpace.current + 24.dp),
        verticalArrangement = Arrangement.spacedBy(ForecastSpacing),
        cacheWindow = PreparedItems(list),
    ) {
        item {
            NowHero(
                forecast, hours, strip, state.nowcast, state.settings, is24Hour, moving, warning, onOpenAlert, places, placeIndex, onStep, (heroHeight - SectionGap).coerceAtLeast(0.dp),
                onMeasured = { text, end, line ->
                    stage.textBottom = text
                    stage.textEnd = end
                    stage.hoursTop = line
                },
                Modifier.onSizeChanged { stage.heroHeight = it.height }.padding(bottom = SectionGap).graphicsLayer {
                    if (moving) translationY = list.HeroScroll(stage) * HeroHold
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    alpha = HeroOpacity(list, stage)
                },
            )
        }
        item {
            Box(Modifier.fillMaxWidth().then(sheet)) {
                Later(CardGuess) { MomentCardView(forecast, state.nowcast?.ratesMmPerHour.orEmpty(), state.settings, is24Hour, gutter) }
            }
        }
        itemsIndexed(tiles.rows) { index, row -> Later(TileHeight) { TileRow(row, gutter.padding(top = if (index == 0) SectionGap else 0.dp)) } }
        item { EditTilesButton(onClick = { editing = true }, gutter.padding(top = 8.dp)) }
        if (forecast.daily.isNotEmpty()) item { WeekList(forecast, state.settings, onOpenDay, alerts, onWeekHourly, is24Hour, gutter.padding(top = 36.dp, bottom = 8.dp)) }
        item {
            OutlinedButton(onClick = onHistory, shapes = ButtonDefaults.shapes(), modifier = gutter.fillMaxWidth().heightIn(min = 56.dp)) {
                Icon(painterResource(R.drawable.ic_history), contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.past_weather))
            }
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

private val TileDial = 36.dp

data class detail(val icon: Int, val label: String, val value: String, val note: String, val windFrom: Int? = null, val footer: (@Composable () -> Unit)? = null, val night: Boolean = false, val picture: @Composable (Modifier) -> Unit)

private val TileHeight = 236.dp
private val PictureHeight = 104.dp
private val NightTile = Color(0xFF05070C)

@Composable
fun DetailTile(detail: detail, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val quiet = if (detail.night) Color.White else scheme.onSurfaceVariant
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.extraLarge,
        color = if (detail.night) NightTile else scheme.surfaceContainer,
        contentColor = if (detail.night) Color.White else scheme.onSurface,
    ) {
        Box(Modifier.heightIn(min = TileHeight)) {
            detail.picture(if (detail.night) Modifier.matchParentSize() else Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(PictureHeight))
            Column(Modifier.padding(start = 20.dp, top = 20.dp, end = 20.dp, bottom = PictureHeight), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(painterResource(detail.icon), contentDescription = null, Modifier.size(20.dp), tint = quiet)
                    Text(detail.label, style = MaterialTheme.typography.labelLarge, color = quiet)
                }
                Text(detail.value, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.headlineMediumEmphasized)
                Text(detail.note, style = MaterialTheme.typography.bodySmall, color = quiet)
                detail.footer?.invoke()
            }
            detail.windFrom?.let { WindDial(it, Modifier.align(Alignment.TopEnd).padding(top = 16.dp, end = 16.dp).size(TileDial)) }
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
    val hoursOf = remember(forecast) { forecast.hourly.groupBy { it.time.atZone(forecast.zone).toLocalDate() } }
    val count = if (hourly) WeekDays.coerceAtMost(days.size) else days.size
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Later(HeaderGuess) {
            Row(verticalAlignment = Alignment.CenterVertically) {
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
        }
        if (hourly) WeekChart(forecast, settings, alerts, is24Hour, onOpenDay)
        else Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            days.forEachIndexed { index, day ->
                Later(DayRowHeight) {
                    SegmentedListItem(
                        onClick = {
                            morph?.Open(day.date)
                            onOpenDay(day.date)
                        },
                        modifier = Modifier.heightIn(min = DayRowHeight).DayOrigin(morph, day.date),
                        verticalAlignment = Alignment.CenterVertically,
                        shapes = ListShapes(index, days.size),
                        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        leadingContent = {
                            Column(Modifier.widthIn(min = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(painterResource(ConditionIcon(day.condition)), contentDescription = ConditionLabel(res, day.condition, true))
                                if (day.precipitationProbability >= LikelyRainPercent) {
                                    Text("${day.precipitationProbability}%", style = MaterialTheme.typography.labelSmallEmphasized, color = MaterialTheme.colorScheme.primary, maxLines = 1, softWrap = false)
                                }
                            }
                        },
                        supportingContent = { Text(DaySummaryText(res, DaySummary(day, hoursOf[day.date].orEmpty(), forecast.zone))) },
                        trailingContent = {
                            Column(Modifier.width(88.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(FormatTemperature(day.minC, settings.temperature), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    Text(FormatTemperature(day.maxC, settings.temperature), style = MaterialTheme.typography.titleMediumEmphasized, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                                }
                                TemperatureRangeBar(day.minC, day.maxC, weekLow, weekHigh, Modifier.fillMaxWidth(), now = forecast.current.temperatureC.takeIf { day.date == today })
                            }
                        },
                    ) {
                        Text(if (day.date == today) stringResource(R.string.today) else day.date.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, LocalConfiguration.current.locales[0]).replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleMediumEmphasized)
                    }
                }
            }
        }
    }
}

private val WeekViews = listOf(R.string.view_list to R.drawable.ic_list, R.string.view_hourly to R.drawable.ic_chart)
private val WeekToggleWidth = 112.dp

@Composable
fun PlaceDots(count: Int, index: Int, onStep: (Int) -> Unit, modifier: Modifier, on: Color, off: Color) {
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
            Box(Modifier.size(width, 6.dp).background(if (dot == index) on else off, CircleShape))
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
    Surface(modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge, color = scheme.surfaceContainer) {
        Column(
            Modifier
                .clickable(onClickLabel = stringResource(if (open) R.string.hide_details else R.string.show_details), role = Role.Button) {
                    open = !open
                    haptics.Toggle(open)
                }
                .padding(24.dp)
                .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec()),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(R.drawable.ic_leaf), contentDescription = null, Modifier.size(18.dp), tint = scheme.onSurfaceVariant)
                Text(stringResource(R.string.air_quality), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                Icon(painterResource(R.drawable.ic_chevron_down), contentDescription = null, Modifier.size(20.dp).graphicsLayer { rotationZ = turn.value }, tint = scheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${hour.europeanAqi}", style = MaterialTheme.typography.headlineMediumEmphasized)
                Text(bands[band.ordinal], style = MaterialTheme.typography.titleMediumEmphasized, color = severity)
            }
            Text(
                stringResource(R.string.main_pollutant, names[MainPollutant(hour).ordinal]),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
            Canvas(Modifier.fillMaxWidth().padding(top = 16.dp).height(16.dp).clearAndSetSemantics {}) {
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
