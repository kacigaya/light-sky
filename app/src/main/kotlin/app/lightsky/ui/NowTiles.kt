@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package app.lightsky.ui

import android.content.res.Resources
import app.lightsky.domain.skyCondition
import app.lightsky.domain.SkyAir
import app.lightsky.domain.SkySceneAt
import app.lightsky.domain.outsideReason
import androidx.compose.material3.IconButton
import androidx.compose.material3.SheetValue
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import app.lightsky.R
import app.lightsky.domain.BestWindow
import app.lightsky.domain.MoonAt
import app.lightsky.domain.MoveTile
import app.lightsky.domain.PollenAt
import app.lightsky.domain.RateHour
import app.lightsky.domain.airQualityHour
import app.lightsky.domain.appSettings
import app.lightsky.domain.forecast
import app.lightsky.domain.hourForecast
import app.lightsky.domain.outsideActivity
import app.lightsky.domain.outsideLevel
import app.lightsky.domain.pollenLevel
import app.lightsky.domain.tileKind
import app.lightsky.domain.tileSetting
import kotlin.math.roundToInt

class tileCell(val wide: Boolean, val content: @Composable (Modifier) -> Unit)

class tileRows(val rows: List<List<tileCell>>, val shots: List<skyShot>)

@Composable
fun rememberTileRows(
    forecast: forecast,
    hour: hourForecast?,
    hours: List<hourForecast>,
    settings: appSettings,
    air: airQualityHour?,
    onActivity: (outsideActivity) -> Unit,
    is24Hour: Boolean,
): tileRows {
    val res = LocalResources.current
    val moving = rememberMotion()
    val choose by rememberUpdatedState(onActivity)
    return remember(forecast, hour, hours, settings, air, is24Hour, res, moving) { TileRows(res, forecast, hour, hours, settings, air, { choose(it) }, is24Hour, moving) }
}

private fun TileRows(
    res: Resources,
    forecast: forecast,
    hour: hourForecast?,
    hours: List<hourForecast>,
    settings: appSettings,
    air: airQualityHour?,
    onActivity: (outsideActivity) -> Unit,
    is24Hour: Boolean,
    moving: Boolean,
): tileRows {
    val c = forecast.current
    val windDirection = hour?.windDirectionDegrees ?: c.windDirectionDegrees
    val humidity = hour?.humidityPercent ?: c.humidityPercent
    val uv = hour?.uvIndex ?: c.uvIndex
    val visibility = hour?.visibilityMeters ?: c.visibilityMeters
    val isDay = hour?.isDay ?: c.isDay
    val time = hour?.time ?: c.time
    val calm = SkySceneAt(forecast, time, skyCondition.PartlyCloudy, 0.0)
    val clear = calm.copy(air = SkyAir(skyCondition.Clear))
    val cells = settings.tiles.filter { it.shown }.mapNotNull { tile ->
        when (tile.kind) {
            tileKind.Outside -> if (hours.size < 2) null else tileCell(true) { OutsideTile(hours, forecast, settings, onActivity, is24Hour, it) }
            tileKind.Wind -> Small(
                detail(
                    R.drawable.ic_wind,
                    res.getString(R.string.wind),
                    FormatSpeed(hour?.windSpeedKmh ?: c.windSpeedKmh, settings.wind),
                    res.getString(R.string.wind_note, CompassLabel(res, windDirection), SpeedNumber(hour?.windGustKmh ?: c.windGustKmh, settings.wind)),
                    windFrom = windDirection,
                ) { GrassPicture(hour?.windSpeedKmh ?: c.windSpeedKmh, windDirection, isDay, moving, it) },
            )
            tileKind.Humidity -> Small(detail(R.drawable.ic_droplet, res.getString(R.string.humidity), "$humidity%", res.getString(R.string.dew_point, FormatTemperature(hour?.dewPointC ?: c.dewPointC, settings.temperature))) { TilePicture(HumidityShot(calm, humidity), it) })
            tileKind.Uv -> Small(detail(R.drawable.ic_sun, res.getString(R.string.uv_index), "${uv.roundToInt()}", UvLabel(res, uv)) { TilePicture(UvShot(clear), it) })
            tileKind.Visibility -> Small(detail(R.drawable.ic_eye, res.getString(R.string.visibility), FormatDistance(visibility, settings), VisibilityLabel(res, visibility)) { TilePicture(VisibilityShot(calm, visibility), it) })
            tileKind.Moon -> {
                val moon = MoonAt(hour?.time ?: c.time)
                val south = forecast.point.latitude < 0
                Small(
                    detail(
                        R.drawable.ic_moon,
                        res.getString(R.string.moon),
                        res.getString(R.string.moon_lit, moon.litPercent),
                        res.getStringArray(R.array.moon_phases)[moon.phase.ordinal] + ". " + MoonNextText(res, moon) + ".",
                        night = true,
                    ) { MoonPicture(moon.age, south, it) },
                )
            }
            tileKind.Pollen -> air?.let(::PollenAt)?.let { pollen ->
                Small(
                    detail(
                        R.drawable.ic_flower,
                        res.getString(R.string.pollen),
                        res.getStringArray(R.array.pollen_levels)[pollen.level.ordinal],
                        if (pollen.level == pollenLevel.None) res.getString(R.string.pollen_none)
                        else res.getString(R.string.pollen_mostly, res.getStringArray(R.array.pollen_kinds)[pollen.main.ordinal]),
                        footer = { LevelMeter(pollen.level.ordinal, pollenLevel.entries.size - 1, Modifier.padding(top = 8.dp)) },
                    ) { PollenPicture(pollen.level.ordinal, isDay, moving, it) },
                )
            }
            tileKind.Air -> air?.let { tileCell(true) { modifier -> AirQualityTile(it, modifier) } }
        }
    }
    val rows = mutableListOf<List<tileCell>>()
    var pending: tileCell? = null
    cells.forEach { cell ->
        when {
            cell.wide -> {
                pending?.let { rows += listOf(it) }
                pending = null
                rows += listOf(cell)
            }
            pending == null -> pending = cell
            else -> {
                rows += listOf(pending!!, cell)
                pending = null
            }
        }
    }
    pending?.let { rows += listOf(it) }
    val shown = settings.tiles.filter { it.shown }.map { it.kind }
    val shots = listOfNotNull(
        HumidityShot(calm, humidity).takeIf { tileKind.Humidity in shown },
        UvShot(clear).takeIf { tileKind.Uv in shown },
        VisibilityShot(calm, visibility).takeIf { tileKind.Visibility in shown },
        MoonShot(MoonAt(time).age, forecast.point.latitude < 0).takeIf { tileKind.Moon in shown },
    )
    return tileRows(rows, shots)
}

@Composable
fun TileRow(row: List<tileCell>, modifier: Modifier = Modifier) {
    if (row.size == 1) row.first().content(modifier.fillMaxWidth())
    else if (LocalDensity.current.fontScale > StackTilesAbove) Column(modifier, verticalArrangement = Arrangement.spacedBy(TileGap)) { row.forEach { it.content(Modifier.fillMaxWidth()) } }
    else Row(modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(TileGap)) {
        row.forEach { it.content(Modifier.weight(1f).fillMaxHeight()) }
    }
}

val TileGap = 12.dp
private const val StackTilesAbove = 1.6f

private fun Small(detail: detail) = tileCell(false) { DetailTile(detail, it) }

@Composable
private fun LevelMeter(level: Int, steps: Int, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Canvas(modifier.width(72.dp).height(8.dp).clearAndSetSemantics {}) {
        val gap = 3.dp.toPx()
        val segment = (size.width - gap * (steps - 1)) / steps
        repeat(steps) { index ->
            drawRoundRect(
                if (index < level) scheme.primary else scheme.outlineVariant,
                topLeft = Offset(index * (segment + gap), 0f),
                size = Size(segment, size.height),
                cornerRadius = CornerRadius(size.height / 2),
            )
        }
    }
}

private fun ActivityIcon(activity: outsideActivity) = when (activity) {
    outsideActivity.Walk -> R.drawable.ic_walk
    outsideActivity.Run -> R.drawable.ic_run
    outsideActivity.Ride -> R.drawable.ic_ride
}


@Composable
private fun OutsideTile(hours: List<hourForecast>, forecast: forecast, settings: appSettings, onActivity: (outsideActivity) -> Unit, is24Hour: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val res = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val ratings = remember(hours, settings.activity) { hours.map { RateHour(it, settings.activity) } }
    val window = remember(ratings) { BestWindow(ratings.map { it.level }) }
    var picked by rememberSaveable(forecast.point.latitude, forecast.point.longitude) { mutableIntStateOf(-1) }
    val today = forecast.current.time.atZone(forecast.zone).toLocalDate()
    val dateAt = { index: Int -> (hours.getOrNull(index)?.time ?: hours.last().time.plusSeconds(3600)).atZone(forecast.zone).toLocalDate() }
    fun ClockAt(index: Int) = ClockText(hours.getOrNull(index)?.time ?: hours.last().time.plusSeconds(3600), forecast.zone, is24Hour)
    val timeAt = { index: Int, dayFrom: Int ->
        val text = ClockAt(index)
        if (dateAt(index) == today || dateAt(index) == dateAt(dayFrom)) text else res.getString(R.string.tomorrow_time, text)
    }
    val at = picked.coerceIn(0, hours.lastIndex)
    val readout = (if (picked < 0) stringResource(R.string.now) else ClockText(hours[at].time, forecast.zone, is24Hour)) + " · " + OutsideReadout(res, ratings[at], settings)
    val pick = { index: Int ->
        if (index != picked) haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.SegmentFrequentTick)
        picked = index
    }
    Surface(modifier = modifier, shape = MaterialTheme.shapes.extraLarge, color = scheme.surfaceContainer) {
        Column(Modifier.padding(start = 24.dp, top = 16.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val activityLabel = stringResource(R.string.activity)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(R.drawable.ic_clock), contentDescription = null, Modifier.size(18.dp), tint = scheme.onSurfaceVariant)
                Text(stringResource(R.string.outside_title), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                Row(Modifier.offset(x = 4.dp).semantics { contentDescription = activityLabel }) {
                    outsideActivity.entries.forEach { activity ->
                        FilledIconToggleButton(
                            checked = settings.activity == activity,
                            onCheckedChange = {
                                if (settings.activity != activity) haptics.Tick()
                                onActivity(activity)
                            },
                            shapes = PickShapes,
                            colors = IconButtonDefaults.filledIconToggleButtonColors(
                                containerColor = scheme.surfaceContainer,
                                contentColor = scheme.onSurfaceVariant,
                                checkedContainerColor = scheme.primary,
                                checkedContentColor = scheme.onPrimary,
                            ),
                            modifier = Modifier.semantics { role = Role.RadioButton },
                        ) {
                            Icon(painterResource(ActivityIcon(activity)), contentDescription = stringResource(ActivityLabel(activity)))
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (picked < 0) {
                    val full = OutsideTitle(res, window, hours.size, timeAt)
                    val short = OutsideShortTitle(res, window, hours.size, { ClockAt(it) }, { dateAt(it) != today })
                    Text(short, Modifier.semantics { contentDescription = full }, style = MaterialTheme.typography.headlineSmallEmphasized)
                } else {
                    Row(Modifier.weight(1f).clearAndSetSemantics { contentDescription = readout }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(ClockAt(at), style = MaterialTheme.typography.titleLargeEmphasized)
                        Icon(painterResource(ReasonIcon(ratings[at].reason)), contentDescription = null, Modifier.size(20.dp), tint = scheme.onSurfaceVariant)
                        Text(ReasonValue(ratings[at].reason, settings), style = MaterialTheme.typography.titleLargeEmphasized)
                    }
                    IconButton(onClick = {
                        haptics.Tick()
                        picked = -1
                    }) { Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.clear_reading), Modifier.size(20.dp)) }
                }
            }
            val steps = hours.lastIndex
            val description = stringResource(R.string.outside_chart)
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 12.dp)
                    .height(72.dp)
                    .Scrub(steps, bars = true, onPick = pick)
                    .ScrubSemantics(description, readout, at, steps, pick),
            ) {
                val gap = BarGap.toPx()
                val bar = (size.width - gap * steps) / hours.size
                val heightOf = { index: Int ->
                    size.height * when (ratings[index].level) {
                        outsideLevel.Poor -> 0.25f
                        outsideLevel.Fair -> 0.6f
                        outsideLevel.Good -> 1f
                    }
                }
                ratings.forEachIndexed { index, rating ->
                    val height = heightOf(index)
                    val color = when (rating.level) {
                        outsideLevel.Poor -> scheme.outline.copy(alpha = 0.9f)
                        outsideLevel.Fair -> scheme.primary.copy(alpha = 0.7f)
                        outsideLevel.Good -> scheme.primary
                    }
                    drawRoundRect(color, Offset(index * (bar + gap), size.height - height), Size(bar, height), CornerRadius(3.dp.toPx()))
                }
                if (picked >= 0) {
                    val height = heightOf(at)
                    drawRoundRect(scheme.onSurface, Offset(at * (bar + gap) - gap, size.height - height - gap), Size(bar + 2 * gap, height + 2 * gap), CornerRadius(5.dp.toPx()), style = Stroke(2.dp.toPx()))
                }
                window?.let {
                    val line = 3.dp.toPx()
                    drawRoundRect(scheme.primary, Offset(it.start * (bar + gap), size.height + 5.dp.toPx()), Size((it.end - it.start) * (bar + gap) - gap, line), CornerRadius(line / 2))
                }
            }
            val marks = (0 until (hours.size - 3).coerceAtLeast(1) step 6) + hours.size
            BarLabels(marks, hours.size, Modifier.fillMaxWidth().clearAndSetSemantics {}) {
                marks.forEach { index ->
                    Text(
                        if (index == 0) stringResource(R.string.now) else HourText(hours.getOrNull(index)?.time ?: hours.last().time.plusSeconds(3600), forecast.zone, is24Hour),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun ReasonIcon(reason: outsideReason?) = when (reason) {
    null -> R.drawable.ic_check
    is outsideReason.rain -> R.drawable.ic_umbrella
    is outsideReason.wind -> R.drawable.ic_wind
    is outsideReason.feels -> R.drawable.ic_thermometer
    outsideReason.dark -> R.drawable.ic_moon
}

private fun ReasonValue(reason: outsideReason?, settings: appSettings) = when (reason) {
    is outsideReason.rain -> "${reason.percent}%"
    is outsideReason.wind -> FormatSpeed(reason.kmh, settings.wind)
    is outsideReason.feels -> FormatTemperature(reason.celsius, settings.temperature)
    else -> ""
}

private val BarGap = 2.dp

@Composable
private fun BarLabels(marks: List<Int>, count: Int, modifier: Modifier, content: @Composable () -> Unit) = Layout(content, modifier) { measurables, constraints ->
    val labels = measurables.map { it.measure(constraints.copy(minWidth = 0)) }
    val width = constraints.maxWidth
    layout(width, labels.maxOf { it.height }) {
        var free = 0
        labels.forEachIndexed { index, label ->
            val x = (marks[index] * (width + BarGap.roundToPx()) / count).coerceAtMost(width - label.width)
            if (x >= free) {
                label.place(x, 0)
                free = x + label.width + 4.dp.roundToPx()
            }
        }
    }
}

private fun TileLabel(kind: tileKind) = when (kind) {
    tileKind.Outside -> R.string.outside_title
    tileKind.Wind -> R.string.wind
    tileKind.Humidity -> R.string.humidity
    tileKind.Uv -> R.string.uv_index
    tileKind.Visibility -> R.string.visibility
    tileKind.Moon -> R.string.moon
    tileKind.Pollen -> R.string.pollen
    tileKind.Air -> R.string.air_quality
}

private fun TileIcon(kind: tileKind) = when (kind) {
    tileKind.Outside -> R.drawable.ic_clock
    tileKind.Wind -> R.drawable.ic_wind
    tileKind.Humidity -> R.drawable.ic_droplet
    tileKind.Uv -> R.drawable.ic_sun
    tileKind.Visibility -> R.drawable.ic_eye
    tileKind.Moon -> R.drawable.ic_moon
    tileKind.Pollen -> R.drawable.ic_flower
    tileKind.Air -> R.drawable.ic_leaf
}

@Composable
fun TileEditor(tiles: List<tileSetting>, onChange: (List<tileSetting>) -> Unit, onDismiss: () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = LocalHapticFeedback.current
    val res = LocalResources.current
    val current by rememberUpdatedState(tiles)
    val rowHeight = with(LocalDensity.current) { 64.dp.toPx() }
    var dragging by remember { mutableStateOf<tileKind?>(null) }
    var offset by remember { mutableFloatStateOf(0f) }
    val move = { from: Int, to: Int ->
        if (to in current.indices && from != to) {
            haptics.Tick()
            onChange(MoveTile(current, from, to))
        }
    }
    if (sheet.targetValue != SheetValue.Hidden) RecedePage()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(Modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PageTitle(stringResource(R.string.tiles), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(R.string.tiles_help), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                tiles.forEachIndexed { index, tile -> key(tile.kind) {
                    val label = res.getString(TileLabel(tile.kind))
                    val lifted = dragging == tile.kind
                    val scale by animateFloatAsState(if (lifted) 1.02f else 1f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "lift")
                    SegmentedListItem(
                        checked = tile.shown,
                        onCheckedChange = { on ->
                            haptics.Toggle(on)
                            onChange(current.map { if (it.kind == tile.kind) it.copy(shown = on) else it })
                        },
                        shapes = ListShapes(index, tiles.size).let { it.copy(selectedShape = it.shape) },
                        colors = ListItemDefaults.segmentedColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            selectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            selectedContentColor = MaterialTheme.colorScheme.onSurface,
                            selectedLeadingContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        modifier = Modifier
                            .heightIn(min = 64.dp)
                            .zIndex(if (lifted) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (lifted) offset else 0f
                                scaleX = scale
                                scaleY = scale
                            }
                            .semantics {
                                customActions = listOfNotNull(
                                    CustomAccessibilityAction(res.getString(R.string.move_up)) { move(index, index - 1); true }.takeIf { index > 0 },
                                    CustomAccessibilityAction(res.getString(R.string.move_down)) { move(index, index + 1); true }.takeIf { index < tiles.lastIndex },
                                )
                            },
                        leadingContent = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .size(48.dp)
                                        .clearAndSetSemantics {}
                                        .pointerInput(tile.kind) {
                                            detectDragGestures(
                                                onDragStart = {
                                                    dragging = tile.kind
                                                    offset = 0f
                                                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.GestureThresholdActivate)
                                                },
                                                onDragEnd = { dragging = null; offset = 0f },
                                                onDragCancel = { dragging = null; offset = 0f },
                                            ) { change, amount ->
                                                change.consume()
                                                offset += amount.y
                                                val from = current.indexOfFirst { it.kind == tile.kind }
                                                val step = (offset / rowHeight).roundToInt().coerceIn(-from, current.lastIndex - from)
                                                if (step != 0) {
                                                    move(from, from + step)
                                                    offset -= step * rowHeight
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(painterResource(R.drawable.ic_grip), contentDescription = null)
                                }
                                Icon(painterResource(TileIcon(tile.kind)), contentDescription = null)
                            }
                        },
                        trailingContent = { OnOffSwitch(tile.shown) },
                    ) { Text(label) }
                } }
            }
            Row {
                Spacer(Modifier.weight(1f))
                Button(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.done)) }
            }
        }
    }
}

@Composable
fun EditTilesButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    androidx.compose.material3.OutlinedButton(onClick = onClick, shapes = ButtonDefaults.shapes(), modifier = modifier.fillMaxWidth()) {
        Icon(painterResource(R.drawable.ic_layers), contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
        Text(stringResource(R.string.edit_tiles))
    }
}
