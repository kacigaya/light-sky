package app.lightsky.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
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
import android.content.res.Resources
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
import app.lightsky.domain.RainIntensity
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
    unit: temperatureUnit = temperatureUnit.Celsius,
    layerState: MutableIntState = rememberSaveable { mutableIntStateOf(0) },
    loading: Boolean = false,
    map: @Composable (view: radarView?, layer: Int, zoomRequest: Pair<Int, Double?>, modifier: Modifier) -> Unit = { view, layer, zoom, m ->
        LiveRadarMap(view, center, zoom, m, if (layer == 2) temperatures else emptyList(), unit)
    },
) {
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val res = LocalResources.current
    var layer by layerState
    var playing by rememberSaveable { mutableStateOf(false) }
    var zoomRequest by remember { mutableStateOf(0 to null as Double?) }
    val frames = when {
        maps == null || layer == 2 -> emptyList()
        layer == 1 -> maps.satellite
        else -> maps.radar
    }
    val startIndex = remember(frames) { StartFrame(frames, now.plusSeconds((startOffset * 60).toLong())) }
    val timeline = key(frames) { rememberSliderState(startIndex.toFloat(), (frames.size - 2).coerceAtLeast(0), 0f..(frames.size - 1).coerceAtLeast(1).toFloat()) }
    val index = timeline.value.roundToInt().coerceIn(0, (frames.size - 1).coerceAtLeast(0))
    val frame = frames.getOrNull(index)

    LaunchedEffect(playing, frames) {
        while (playing && frames.size > 1) {
            delay(FrameMillis)
            timeline.value = ((timeline.value.roundToInt() + 1) % frames.size).toFloat()
        }
    }

    Box(modifier.fillMaxSize().clipToBounds()) {
        val view = if (maps != null && frames.isNotEmpty()) radarView(maps, frames, index, satellite = layer == 1) else null
        map(view, layer, zoomRequest, Modifier.fillMaxSize())
        LayerPicker(layer, onSelect = { layer = it; playing = false }, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(16.dp))
        VerticalFloatingToolbar(
            expanded = true,
            modifier = Modifier.align(Alignment.CenterEnd).padding(end = FloatingToolbarDefaults.ScreenOffset),
            colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
                toolbarContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            expandedShadowElevation = FloatingElevation,
        ) {
            IconButton(onClick = { zoomRequest = zoomRequest.first + 1 to null }) {
                Icon(painterResource(R.drawable.ic_crosshair), contentDescription = stringResource(R.string.center_on_location))
            }
            IconButton(onClick = { zoomRequest = zoomRequest.first + 1 to 1.0 }) {
                Icon(painterResource(R.drawable.ic_plus), contentDescription = stringResource(R.string.zoom_in))
            }
            IconButton(onClick = { zoomRequest = zoomRequest.first + 1 to -1.0 }) {
                Icon(painterResource(R.drawable.ic_minus), contentDescription = stringResource(R.string.zoom_out))
            }
        }
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = LocalBottomBarSpace.current).padding(16.dp).fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shadowElevation = FloatingElevation,
        ) {
            Column(Modifier.padding(start = 20.dp, top = 16.dp, end = 16.dp, bottom = 16.dp)) {
                if (frame == null && loading && layer != 2) {
                    RadarPanelSkeleton()
                    return@Column
                }
                if (frame == null) {
                    Text(
                        stringResource(if (layer == 2) R.string.temperature_now else R.string.radar_unavailable),
                        style = MaterialTheme.typography.titleLargeEmphasized,
                    )
                    Text(
                        stringResource(if (layer == 2) R.string.around_you else R.string.check_connection),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    return@Column
                }
                val offset = Math.round((frame.time.epochSecond - now.epochSecond) / 60.0).toInt()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${OffsetText(res, offset)} · ${ClockText(frame.time, zone, is24Hour)}",
                            style = MaterialTheme.typography.titleLargeEmphasized,
                        )
                        Text(
                            when {
                                layer == 1 -> stringResource(R.string.satellite_clouds)
                                frame.isForecast -> stringResource(
                                    R.string.at_your_location,
                                    RainIntensityLabel(res, RainIntensity(nowcast?.ratesMmPerHour?.getOrNull(offset) ?: 0f)),
                                )
                                else -> stringResource(R.string.observed_radar)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledIconButton(
                        onClick = { playing = !playing },
                        shapes = IconButtonDefaults.shapes(),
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
                Slider(
                    state = timeline,
                    onValueChange = { timeline.value = it },
                    modifier = Modifier.semantics {
                        contentDescription = radarTime
                        stateDescription = "${OffsetText(res, offset)}, ${ClockText(frame.time, zone, is24Hour)}"
                    },
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    val first = Math.round((frames.first().time.epochSecond - now.epochSecond) / 60.0).toInt()
                    val last = Math.round((frames.last().time.epochSecond - now.epochSecond) / 60.0).toInt()
                    listOfNotNull(EdgeText(first), if (first < 0 && last > 0) stringResource(R.string.now) else null, EdgeText(last)).forEach {
                        Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (layer == 0) IntensityLegend(Modifier.padding(top = 16.dp))
            }
        }
    }
}

private const val FrameMillis = 500L

fun StartFrame(frames: List<radarFrame>, target: Instant): Int =
    frames.indices.minByOrNull { abs(frames[it].time.epochSecond - target.epochSecond) } ?: 0

fun OffsetText(res: Resources, minutes: Int): String = when {
    abs(minutes) < 5 -> res.getString(R.string.now)
    abs(minutes) >= 120 -> if (minutes > 0) res.getString(R.string.in_hours, minutes / 60) else res.getString(R.string.hours_ago, -minutes / 60)
    minutes > 0 -> res.getString(R.string.in_minutes, minutes)
    else -> res.getString(R.string.minutes_ago, -minutes)
}

private fun EdgeText(minutes: Int) = when {
    abs(minutes) >= 55 -> (if (minutes > 0) "+" else "−") + "${Math.round(abs(minutes) / 60.0)} h"
    else -> (if (minutes > 0) "+" else "−") + "${Math.round(abs(minutes) / 10.0) * 10} min"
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
private fun IntensityLegend(modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().clearAndSetSemantics {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.intensity_light), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
        Box(
            Modifier.weight(1f).height(8.dp).background(
                Brush.horizontalGradient(RadarLegendColors),
                CircleShape,
            ),
        )
        Text(stringResource(R.string.intensity_heavy), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
    }
}

@Composable
private fun LayerPicker(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shadowElevation = FloatingElevation,
    ) {
        Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
            Layers.forEachIndexed { index, label ->
                ToggleButton(
                    checked = selected == index,
                    onCheckedChange = { onSelect(index) },
                    shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        Layers.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    },
                    modifier = Modifier.semantics { role = Role.RadioButton },
                ) {
                    Text(stringResource(label))
                }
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
