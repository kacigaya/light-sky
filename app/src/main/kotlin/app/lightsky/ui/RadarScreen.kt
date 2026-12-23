package app.lightsky.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalFloatingToolbar
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import android.content.res.Resources
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import app.lightsky.R
import android.text.format.DateFormat
import androidx.compose.ui.platform.LocalContext
import app.lightsky.domain.IsRaining
import app.lightsky.domain.RainIntensity
import app.lightsky.domain.RainLevel
import app.lightsky.domain.HeavyRainLimit
import app.lightsky.domain.LightRainLimit
import app.lightsky.domain.precipitationUnit
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import app.lightsky.data.openmeteo.gridTemperature
import app.lightsky.domain.geoPoint
import app.lightsky.domain.temperatureUnit
import app.lightsky.domain.nowcast
import app.lightsky.domain.radarFrame
import app.lightsky.domain.radarMaps
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private data class rainCell(val x: Float, val y: Float, val radius: Float, val strength: Float)

private data class mapColors(
    val land: Color,
    val park: Color,
    val water: Color,
    val road: Color,
    val label: Color,
    val rain: Color,
    val heavyRain: Color,
    val cloud: Color,
    val marker: Color,
    val markerRing: Color,
)

private val RainCells = listOf(
    rainCell(0.20f, 0.66f, 0.34f, 1.0f),
    rainCell(0.02f, 0.74f, 0.30f, 0.9f),
    rainCell(0.30f, 0.80f, 0.26f, 0.8f),
    rainCell(-0.12f, 0.60f, 0.28f, 0.7f),
    rainCell(0.10f, 0.90f, 0.30f, 0.9f),
    rainCell(-0.25f, 0.85f, 0.34f, 1.0f),
    rainCell(0.42f, 0.93f, 0.20f, 0.5f),
    rainCell(-0.05f, 0.50f, 0.18f, 0.4f),
    rainCell(-0.45f, 0.98f, 0.30f, 0.8f),
    rainCell(0.78f, 0.18f, 0.14f, 0.35f),
)

private val Districts = listOf(
    "Mitte" to Offset(0.36f, 0.13f),
    "Friedrichshain" to Offset(0.60f, 0.25f),
    "Kreuzberg" to Offset(0.55f, 0.50f),
    "Schöneberg" to Offset(0.08f, 0.58f),
    "Tempelhof" to Offset(0.26f, 0.88f),
    "Neukölln" to Offset(0.66f, 0.80f),
)

private val Layers = listOf(R.string.layer_rain, R.string.layer_clouds, R.string.layer_temperature)
private val LayerIcons = listOf(R.drawable.ic_umbrella, R.drawable.ic_cloud, R.drawable.ic_thermometer)
private val ThumbInset = 2.dp
private val TrackCorner = 8.dp
private val RainBarsHeight = 20.dp
private val TemperatureBarHeight = 44.dp
private const val NowMinutes = 5
private val CompactMapHeight = 560.dp
private val Home = Offset(0.5f, 0.46f)
private const val StormDriftX = 0.006f
private const val StormDriftY = -0.0035f
private val FloatingElevation = 3.dp

@Composable
fun RadarScreen(
    nowcast: nowcast?,
    now: Instant,
    zone: ZoneId,
    maps: radarMaps?,
    center: geoPoint?,
    modifier: Modifier = Modifier,
    startOffset: Float = 0f,
    temperatures: List<gridTemperature> = emptyList(),
    temperaturesLoading: Boolean = false,
    unit: temperatureUnit = temperatureUnit.Celsius,
    layerState: MutableIntState = rememberSaveable { mutableIntStateOf(0) },
    loading: Boolean = false,
    precipitation: precipitationUnit = precipitationUnit.Millimeters,
    fullMap: Boolean = false,
    onFullMap: (Boolean) -> Unit = {},
    map: @Composable (view: radarView?, layer: Int, camera: radarCamera, modifier: Modifier) -> Unit = { view, layer, camera, m ->
        LiveRadarMap(view, center, camera, m, if (layer == 2) temperatures else emptyList(), unit)
    },
) {
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val res = LocalResources.current
    val density = LocalDensity.current
    var layer by layerState
    var playing by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val camera = remember { radarCamera() }
    val toggleFull by rememberUpdatedState { onFullMap(!fullMap) }
    SideEffect {
        camera.onTap = {
            haptics.Toggle(!fullMap)
            toggleFull()
        }
    }
    LaunchedEffect(fullMap) { if (fullMap) camera.endInset = 0.dp }
    val bottomSpace by animateDpAsState(if (fullMap) 0.dp else LocalBottomBarSpace.current, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "bottom space")
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val frames = when {
        maps == null || layer == 2 -> emptyList()
        layer == 1 -> maps.satellite
        else -> maps.radar
    }
    var picked by rememberSaveable(layer) { mutableStateOf<Long?>(null) }
    val startIndex = remember(frames) { StartFrame(frames, picked?.let(Instant::ofEpochSecond) ?: now.plusSeconds((startOffset * 60).toLong())) }
    val timeline = key(frames) { rememberSliderState(startIndex.toFloat(), (frames.size - 2).coerceAtLeast(0), 0f..(frames.size - 1).coerceAtLeast(1).toFloat()) }
    fun FrameAt(value: Float) = value.roundToInt().coerceIn(0, (frames.size - 1).coerceAtLeast(0))
    val index = FrameAt(timeline.value)
    val frame = frames.getOrNull(index)

    LaunchedEffect(frame) {
        if (frame != null) picked = frame.time.epochSecond
    }
    LaunchedEffect(playing, frames) {
        while (playing && frames.size > 1) {
            delay(FrameMillis)
            timeline.value = ((timeline.value.roundToInt() + 1) % frames.size).toFloat()
        }
    }

    var mapBounds by remember { mutableStateOf<LayoutCoordinates?>(null) }
    BoxWithConstraints(modifier.fillMaxSize().clipToBounds().onGloballyPositioned { mapBounds = it }) {
        val view = if (maps != null && frames.isNotEmpty()) radarView(maps, frames, index, satellite = layer == 1) else null
        val toolbarsInRow = maxHeight < CompactMapHeight
        val fullLabel = stringResource(if (fullMap) R.string.full_map_hide else R.string.full_map_show)
        map(view, layer, camera, Modifier.fillMaxSize().semantics { customActions = listOf(CustomAccessibilityAction(fullLabel) { toggleFull(); true }) })
        AnimatedVisibility(
            layer == 0 && !fullMap,
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(16.dp),
            enter = fadeIn(effects) + slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { -it },
            exit = fadeOut(effects) + slideOutVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { -it },
        ) { IntensityLegend(precipitation) }
        Column(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = bottomSpace.coerceAtLeast(0.dp)).padding(16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val zoom = @Composable {
                MapToolbar {
                    IconButton(onClick = {
                        haptics.Tick()
                        camera.Center()
                    }, enabled = center != null) {
                        Icon(painterResource(R.drawable.ic_crosshair), contentDescription = stringResource(R.string.center_on_location))
                    }
                    IconButton(onClick = {
                        haptics.Tick()
                        camera.ZoomBy(1.0)
                    }, enabled = camera.canZoomIn) {
                        Icon(painterResource(R.drawable.ic_plus), contentDescription = stringResource(R.string.zoom_in))
                    }
                    IconButton(onClick = {
                        haptics.Tick()
                        camera.ZoomBy(-1.0)
                    }, enabled = camera.canZoomOut) {
                        Icon(painterResource(R.drawable.ic_minus), contentDescription = stringResource(R.string.zoom_out))
                    }
                }
            }
            val layers = @Composable { LayerToolbar(layer, onSelect = {
                if (playing || it != layer) haptics.Tick()
                layer = it
                playing = false
            }) }
            val toolbars = Modifier.onGloballyPositioned { bar ->
                val bounds = mapBounds?.takeIf { it.isAttached } ?: return@onGloballyPositioned
                camera.endInset = with(density) { (bounds.size.width - bounds.localPositionOf(bar, Offset.Zero).x).toDp() }
            }
            AnimatedVisibility(
                !fullMap,
                enter = fadeIn(effects) + slideInHorizontally(MaterialTheme.motionScheme.defaultSpatialSpec()) { it },
                exit = fadeOut(effects) + slideOutHorizontally(MaterialTheme.motionScheme.defaultSpatialSpec()) { it },
            ) {
                if (toolbarsInRow) {
                    Row(toolbars, horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
                        zoom()
                        layers()
                    }
                } else {
                    Column(toolbars, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        zoom()
                        layers()
                    }
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth().onGloballyPositioned { card ->
                    val bounds = mapBounds?.takeIf { it.isAttached } ?: return@onGloballyPositioned
                    camera.bottomInset = with(density) { (bounds.size.height - bounds.localPositionOf(card, Offset.Zero).y).toDp() }
                },
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shadowElevation = FloatingElevation,
            ) {
                Box(Modifier.padding(start = 20.dp, top = 16.dp, end = 16.dp, bottom = 16.dp)) {
                    if (frame == null) TimelineSizer(fullMap)
                    when {
                        frame != null -> {}
                        layer == 2 && temperatures.isNotEmpty() -> TemperaturePanel(temperatures, NearestTemperature(temperatures, center), unit, Modifier.matchParentSize())
                        layer == 2 && temperaturesLoading || layer != 2 && loading -> RadarPanelSkeleton()
                        else -> PanelHeader(
                            stringResource(if (layer == 2) R.string.temperature_unavailable else R.string.radar_unavailable),
                            stringResource(R.string.check_connection),
                        )
                    }
                    if (frame == null) return@Box
                    val offset = MinutesBetween(now, frame.time)
                    val nowIndex = remember(frames, now) { StartFrame(frames, now) }
                    val arrival = if (layer == 0 && index == nowIndex) RainArrival(nowcast, now, frames) else null
                    Column {
                        PanelHeader(
                            "${OffsetText(res, offset)} · ${ClockText(frame.time, zone, is24Hour)}",
                            when {
                                arrival != null -> stringResource(R.string.rain_reaches_you, arrival.minutes)
                                layer == 1 -> stringResource(R.string.satellite_clouds)
                                frame.isForecast -> stringResource(R.string.at_your_location, RainIntensityLabel(res, RainIntensity(RateAt(nowcast, frame.time))))
                                else -> stringResource(R.string.observed_radar)
                            },
                            badge = if (frame.isForecast) stringResource(R.string.forecast_tag) else null,
                            onClick = arrival?.let {
                                {
                                    if (playing || it.frame != index) haptics.Tick()
                                    playing = false
                                    timeline.value = it.frame.toFloat()
                                }
                            },
                        ) {
                            FilledIconButton(
                                onClick = {
                                    playing = !playing
                                    haptics.Toggle(playing)
                                },
                                shapes = IconButtonDefaults.shapes(pressedShape = IconButtonDefaults.mediumPressedShape),
                                modifier = Modifier.size(IconButtonDefaults.mediumContainerSize()),
                            ) {
                                Icon(
                                    painterResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play),
                                    contentDescription = stringResource(if (playing) R.string.pause_radar else R.string.play_radar),
                                    modifier = Modifier.size(IconButtonDefaults.mediumIconSize),
                                )
                            }
                        }
                        val radarTime = stringResource(R.string.radar_time)
                        val showBars = layer == 0 && frames.any { IsRaining(RateAt(nowcast, it.time)) }
                        val forecastFrom = frames.indexOfFirst { it.isForecast }
                        val stripe = MaterialTheme.colorScheme.surfaceContainerLow
                        AnimatedVisibility(!fullMap, enter = fadeIn(effects) + expandVertically(spatial), exit = fadeOut(effects) + shrinkVertically(spatial)) {
                            Column {
                                Box(Modifier.fillMaxWidth().padding(top = 8.dp).height(RainBarsHeight), contentAlignment = Alignment.BottomStart) {
                                    if (showBars) {
                                        RainBars(frames, nowcast, index, Modifier.fillMaxSize())
                                    } else if (layer == 0) {
                                        Text(stringResource(R.string.rain_none), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Slider(
                                    state = timeline,
                                    onValueChange = {
                                        if (FrameAt(it) != FrameAt(timeline.value)) haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                        timeline.value = it
                                    },
                                    track = { state ->
                                        val marked = Modifier.drawWithContent {
                                            drawContent()
                                            if (forecastFrom > 0) DrawForecastStripes(StepX(forecastFrom - 1, frames.size, size.width, ThumbInset.toPx(), TrackCorner.toPx()), stripe)
                                        }
                                        if (showBars) SliderDefaults.Track(sliderState = state, modifier = marked, drawTick = { _, _ -> }) else SliderDefaults.Track(sliderState = state, modifier = marked)
                                    },
                                    modifier = Modifier.semantics {
                                        contentDescription = radarTime
                                        stateDescription = "${OffsetText(res, offset)}, ${ClockText(frame.time, zone, is24Hour)}"
                                    },
                                )
                                Box(Modifier.fillMaxWidth()) {
                                    val first = MinutesBetween(now, frames.first().time)
                                    val last = MinutesBetween(now, frames.last().time)
                                    val edge = MaterialTheme.typography.labelMedium
                                    if (nowIndex > 0) {
                                        Text(EdgeText(res, first), Modifier.align(Alignment.CenterStart), style = edge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (nowIndex < frames.lastIndex) {
                                        Text(EdgeText(res, last), Modifier.align(Alignment.CenterEnd), style = edge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    val current = now in frames.first().time..frames.last().time || abs(MinutesBetween(now, frames[nowIndex].time)) < NowMinutes
                                    FilterChip(
                                        selected = index == nowIndex,
                                        onClick = {
                                            if (playing || index != nowIndex) haptics.Tick()
                                            playing = false
                                            timeline.value = nowIndex.toFloat()
                                        },
                                        label = { Text(stringResource(if (current) R.string.now else R.string.latest_frame)) },
                                        modifier = Modifier.AtStep(nowIndex, frames.size),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

data class rainArrival(val minutes: Int, val frame: Int)

fun RainArrival(nowcast: nowcast?, now: Instant, frames: List<radarFrame>): rainArrival? {
    if (nowcast == null || IsRaining(RateAt(nowcast, now))) return null
    val skip = MinutesBetween(nowcast.start, now).coerceAtLeast(0)
    val wet = nowcast.ratesMmPerHour.drop(skip).indexOfFirst(::IsRaining).takeIf { it > 0 } ?: return null
    val frame = frames.indexOfFirst { it.time.isAfter(now) && IsRaining(RateAt(nowcast, it.time)) }.takeIf { it >= 0 } ?: return null
    return rainArrival(wet, frame)
}

private fun DrawScope.DrawForecastStripes(from: Float, color: Color) {
    val gap = 7.dp.toPx()
    val width = 2.dp.toPx()
    val corner = CornerRadius(size.height / 2)
    clipPath(Path().apply { addRoundRect(RoundRect(from, 0f, size.width, size.height, corner)) }) {
        var x = from - size.height
        while (x < size.width) {
            drawLine(color.copy(alpha = 0.7f), Offset(x, size.height), Offset(x + size.height, 0f), width)
            x += gap
        }
    }
}

@Composable
private fun PanelHeader(
    title: String,
    subtitle: String,
    badge: String? = null,
    onClick: (() -> Unit)? = null,
    action: @Composable () -> Unit = {},
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().heightIn(min = IconButtonDefaults.mediumContainerSize().height),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            Modifier.weight(1f).then(
                if (onClick != null) Modifier.clip(MaterialTheme.shapes.medium).clickable(role = Role.Button, onClick = onClick) else Modifier,
            ),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleLargeEmphasized, maxLines = 1)
                if (badge != null) {
                    Surface(shape = MaterialTheme.shapes.small, color = scheme.tertiaryContainer, contentColor = scheme.onTertiaryContainer) {
                        Text(badge, Modifier.padding(horizontal = 8.dp, vertical = 2.dp), style = MaterialTheme.typography.labelMediumEmphasized, maxLines = 1)
                    }
                }
            }
            if (onClick != null) {
                Surface(shape = CircleShape, color = scheme.secondaryContainer, contentColor = scheme.onSecondaryContainer) {
                    Row(
                        Modifier.padding(start = 8.dp, top = 2.dp, end = 10.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(painterResource(R.drawable.ic_umbrella), contentDescription = null, Modifier.size(16.dp))
                        Text(subtitle, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            } else {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            }
        }
        action()
    }
}

@Composable
private fun TimelineSizer(full: Boolean) {
    Column(Modifier.fillMaxWidth().alpha(0f).clearAndSetSemantics {}) {
        PanelHeader("", "")
        if (full) return@Column
        Spacer(Modifier.padding(top = 8.dp).height(RainBarsHeight))
        Slider(state = remember { SliderState() }, onValueChange = {}, enabled = false)
        FilterChip(selected = false, onClick = {}, label = { Text("") }, enabled = false)
    }
}

@Composable
private fun TemperaturePanel(temperatures: List<gridTemperature>, here: gridTemperature?, unit: temperatureUnit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val scale = TemperatureScale()
    val range = TemperatureRange(temperatures)
    val low = temperatures.minOf { it.temperatureC }
    val high = temperatures.maxOf { it.temperatureC }
    val edge = MaterialTheme.typography.labelMedium
    Column(modifier) {
        PanelHeader(stringResource(R.string.temperature_now), stringResource(R.string.around_you)) {
            if (here != null) {
                val value = FormatTemperature(here.temperatureC, unit)
                val description = stringResource(R.string.at_your_location, value)
                Surface(
                    modifier = Modifier.size(IconButtonDefaults.mediumContainerSize()).clearAndSetSemantics { contentDescription = description },
                    shape = CircleShape,
                    color = scheme.primaryContainer,
                    contentColor = scheme.onPrimaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(value, style = MaterialTheme.typography.titleLargeEmphasized)
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Canvas(Modifier.fillMaxWidth().height(TemperatureBarHeight).clearAndSetSemantics {}) {
            val track = 16.dp.toPx()
            val top = (size.height - track) / 2
            val colors = listOf(TemperatureColor(low, range, scale), TemperatureColor(high, range, scale))
            drawRoundRect(Brush.horizontalGradient(colors), Offset(0f, top), Size(size.width, track), CornerRadius(track / 2))
            if (here != null) {
                val handle = 4.dp.toPx()
                val gap = 6.dp.toPx()
                val share = if (high > low) ((here.temperatureC - low) / (high - low)).toFloat() else 0.5f
                val x = handle / 2 + (size.width - handle) * share
                drawRect(scheme.surfaceContainerLow, Offset(x - handle / 2 - gap, top), Size(handle + 2 * gap, track))
                drawRoundRect(scheme.onSurface, Offset(x - handle / 2, 0f), Size(handle, size.height), CornerRadius(handle / 2))
            }
        }
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.area_low, FormatTemperature(low, unit)), style = edge, color = scheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            Text(stringResource(R.string.area_high, FormatTemperature(high, unit)), style = edge, color = scheme.onSurfaceVariant)
        }
    }
}

private fun Modifier.AtStep(index: Int, count: Int) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0))
    val x = StepX(index, count, constraints.maxWidth.toFloat(), ThumbInset.toPx(), TrackCorner.toPx()).roundToInt()
    layout(constraints.maxWidth, placeable.height) {
        placeable.place((x - placeable.width / 2).coerceIn(0, (constraints.maxWidth - placeable.width).coerceAtLeast(0)), 0)
    }
}

@Composable
private fun MapToolbar(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    VerticalFloatingToolbar(
        expanded = true,
        modifier = modifier,
        colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
            toolbarContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        expandedShadowElevation = FloatingElevation,
        content = content,
    )
}

@Composable
private fun LayerToolbar(selected: Int, onSelect: (Int) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    MapToolbar(Modifier.selectableGroup()) {
        Layers.forEachIndexed { index, label ->
            FilledIconToggleButton(
                checked = selected == index,
                onCheckedChange = { onSelect(index) },
                shapes = PickShapes,
                colors = IconButtonDefaults.filledIconToggleButtonColors(
                    containerColor = scheme.surfaceContainerLow,
                    contentColor = scheme.onSurfaceVariant,
                    checkedContainerColor = scheme.primary,
                    checkedContentColor = scheme.onPrimary,
                ),
                modifier = Modifier.size(48.dp).semantics { role = Role.RadioButton },
            ) {
                Icon(painterResource(LayerIcons[index]), contentDescription = stringResource(label))
            }
        }
    }
}

@Composable
private fun RainBars(frames: List<radarFrame>, nowcast: nowcast?, selected: Int, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Canvas(modifier.clearAndSetSemantics {}) {
        val barWidth = 6.dp.toPx()
        val corner = CornerRadius(2.dp.toPx())
        frames.forEachIndexed { step, frame ->
            val rate = RateAt(nowcast, frame.time)
            val wet = IsRaining(rate)
            val height = (size.height * RainLevel(rate) * 1.5f).coerceIn(3.dp.toPx(), size.height)
            val x = StepX(step, frames.size, size.width, ThumbInset.toPx(), TrackCorner.toPx())
            val color = when {
                step == selected && wet -> scheme.primary
                step == selected -> scheme.onSurface
                wet -> scheme.primary.copy(alpha = 0.45f)
                else -> scheme.outlineVariant
            }
            drawRoundRect(color, Offset(x - barWidth / 2, size.height - height), Size(barWidth, height), corner)
        }
    }
}

fun StepX(step: Int, count: Int, width: Float, inset: Float, corner: Float): Float {
    val track = width - 2 * inset
    val fraction = step.toFloat() / (count - 1).coerceAtLeast(1)
    return if (step == 0 || step >= count - 1) inset + track * fraction else inset + corner + (track - 2 * corner) * fraction
}

fun MinutesBetween(from: Instant, to: Instant): Int = Math.round((to.epochSecond - from.epochSecond) / 60.0).toInt()

fun RateAt(nowcast: nowcast?, time: Instant): Float =
    nowcast?.let { it.ratesMmPerHour.getOrNull(MinutesBetween(it.start, time)) } ?: 0f

private const val FrameMillis = 500L

fun StartFrame(frames: List<radarFrame>, target: Instant): Int =
    frames.indices.minByOrNull { abs(frames[it].time.epochSecond - target.epochSecond) } ?: 0

fun OffsetText(res: Resources, minutes: Int): String = when {
    abs(minutes) < NowMinutes -> res.getString(R.string.now)
    abs(minutes) >= 60 -> if (minutes > 0) res.getString(R.string.in_hours, Hours(minutes)) else res.getString(R.string.hours_ago, Hours(minutes))
    minutes > 0 -> res.getString(R.string.in_minutes, minutes)
    else -> res.getString(R.string.minutes_ago, -minutes)
}

private fun Hours(minutes: Int) = Math.round(abs(minutes) / 60.0).toInt()

fun EdgeText(res: Resources, minutes: Int): String {
    val sign = if (minutes > 0) "+" else "−"
    return if (abs(minutes) >= 55) {
        res.getString(R.string.timeline_hours, sign, Hours(minutes))
    } else {
        res.getString(R.string.timeline_minutes, sign, Math.round(abs(minutes) / 10.0).toInt() * 10)
    }
}

private val RadarLegendColors = listOf(
    Color(0xFF88DDEE),
    Color(0xFF0099CC),
    Color(0xFF005588),
    Color(0xFFFFEE00),
    Color(0xFFFF7700),
    Color(0xFFEE0000),
)

@Composable
private fun IntensityLegend(unit: precipitationUnit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    var open by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    Surface(
        onClick = {
            open = !open
            haptics.Toggle(open)
        },
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = scheme.surfaceContainerLow,
        shadowElevation = FloatingElevation,
    ) {
        Column(
            Modifier.width(240.dp).padding(horizontal = 16.dp, vertical = 10.dp).animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.intensity_light), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                Box(Modifier.weight(1f).height(8.dp).background(Brush.horizontalGradient(RadarLegendColors), CircleShape))
                Text(stringResource(R.string.intensity_heavy), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
            }
            if (open) {
                Text(
                    stringResource(R.string.legend_values, FormatRate(LightRainLimit, unit), FormatRate(HeavyRainLimit, unit)),
                    Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun SampleRadarMap(minuteOffset: Float, layer: Int, modifier: Modifier = Modifier, showData: Boolean = true) {
    val scheme = MaterialTheme.colorScheme
    val colors = mapColors(
        land = scheme.surfaceContainer,
        park = scheme.surfaceContainerHighest,
        water = scheme.secondaryContainer,
        road = scheme.surfaceBright,
        label = scheme.onSurfaceVariant,
        rain = scheme.primary,
        heavyRain = scheme.tertiaryFixedDim,
        cloud = scheme.outline,
        marker = scheme.primary,
        markerRing = scheme.surfaceContainerLowest,
    )
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = colors.label)
    val description = stringResource(R.string.sample_map_description, stringResource(Layers[layer]))
    Canvas(modifier.semantics { contentDescription = description }) {
        DrawBaseMap(colors, measurer, labelStyle)
        if (showData) when (layer) {
            0 -> DrawCells(minuteOffset, colors.rain, colors.heavyRain, spread = 1f)
            1 -> DrawCells(minuteOffset, colors.cloud, null, spread = 1.7f)
            else -> drawRect(
                Brush.linearGradient(
                    listOf(colors.rain.copy(alpha = 0.42f), colors.heavyRain.copy(alpha = 0.42f)),
                    start = Offset(0f, size.height),
                    end = Offset(size.width, 0f),
                ),
            )
        }
        val home = Offset(size.width * Home.x, size.height * Home.y)
        drawCircle(colors.marker.copy(alpha = 0.18f), 24.dp.toPx(), home)
        drawCircle(colors.markerRing, 10.dp.toPx(), home)
        drawCircle(colors.marker, 7.dp.toPx(), home)
    }
}

private fun DrawScope.DrawBaseMap(colors: mapColors, measurer: TextMeasurer, labelStyle: TextStyle) {
    val w = size.width
    val h = size.height
    drawRect(colors.land)
    val block = w * 0.17f
    for (index in -3..(h / block).toInt() + 3) {
        val line = index * block
        drawLine(colors.road, Offset(line, 0f), Offset(line + w * 0.14f, h), w * 0.008f)
        drawLine(colors.road, Offset(0f, line), Offset(w, line - w * 0.14f), w * 0.008f)
    }
    val parkCorner = CornerRadius(w * 0.05f)
    drawRoundRect(colors.park, Offset(w * 0.05f, h * 0.29f), Size(w * 0.28f, h * 0.07f), parkCorner)
    drawRoundRect(colors.park, Offset(w * 0.50f, h * 0.64f), Size(w * 0.17f, h * 0.10f), parkCorner)
    drawOval(colors.park, Offset(w * 0.18f, h * 0.70f), Size(w * 0.24f, h * 0.10f))
    val river = Path().apply {
        moveTo(-w * 0.05f, h * 0.24f)
        cubicTo(w * 0.30f, h * 0.16f, w * 0.45f, h * 0.36f, w * 0.72f, h * 0.31f)
        cubicTo(w * 0.86f, h * 0.28f, w * 0.95f, h * 0.36f, w * 1.05f, h * 0.38f)
    }
    drawPath(river, colors.water, style = Stroke(w * 0.055f, cap = StrokeCap.Round))
    val canal = Path().apply {
        moveTo(-w * 0.05f, h * 0.52f)
        cubicTo(w * 0.25f, h * 0.60f, w * 0.60f, h * 0.52f, w * 1.05f, h * 0.60f)
    }
    drawPath(canal, colors.water, style = Stroke(w * 0.02f, cap = StrokeCap.Round))
    val main = Stroke(w * 0.022f, cap = StrokeCap.Round)
    listOf(
        Offset(-0.05f, 0.44f) to Offset(1.05f, 0.40f),
        Offset(0.38f, -0.05f) to Offset(0.46f, 1.05f),
        Offset(-0.05f, 0.08f) to Offset(1.05f, 0.18f),
        Offset(-0.05f, 0.82f) to Offset(1.05f, 0.66f),
        Offset(0.80f, -0.05f) to Offset(0.70f, 1.05f),
    ).forEach { (from, to) ->
        drawLine(colors.road, Offset(w * from.x, h * from.y), Offset(w * to.x, h * to.y), main.width, StrokeCap.Round)
    }
    Districts.forEach { (name, at) ->
        drawText(measurer.measure(name, labelStyle), topLeft = Offset(w * at.x, h * at.y))
    }
}

private fun DrawScope.DrawCells(minuteOffset: Float, color: Color, coreColor: Color?, spread: Float) {
    val drift = Offset(size.width * StormDriftX * minuteOffset, size.height * StormDriftY * minuteOffset)
    RainCells.forEach { cell ->
        val center = Offset(size.width * cell.x, size.height * cell.y) + drift
        val radius = size.width * cell.radius * spread
        drawCircle(
            Brush.radialGradient(
                0f to color.copy(alpha = 0.66f * cell.strength),
                0.55f to color.copy(alpha = 0.40f * cell.strength),
                1f to color.copy(alpha = 0f),
                center = center,
                radius = radius,
            ),
            radius,
            center,
        )
        if (coreColor != null && cell.strength >= 0.9f) {
            val core = radius * 0.42f
            drawCircle(
                Brush.radialGradient(
                    0f to coreColor.copy(alpha = 0.78f),
                    1f to coreColor.copy(alpha = 0f),
                    center = center,
                    radius = core,
                ),
                core,
                center,
            )
        }
    }
}
