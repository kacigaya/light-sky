@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.lightsky.ui

import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.Stable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.IconToggleButtonShapes
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextAlign
import kotlin.math.roundToInt
import app.lightsky.domain.temperatureUnit
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.layout.layout
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.lightsky.R
import app.lightsky.domain.skyCondition

fun ConditionIcon(condition: skyCondition, isDay: Boolean = true) = when (condition) {
    skyCondition.Clear -> if (isDay) R.drawable.ic_sun else R.drawable.ic_moon
    skyCondition.PartlyCloudy -> if (isDay) R.drawable.ic_sun_cloud else R.drawable.ic_moon_cloud
    skyCondition.Cloudy -> R.drawable.ic_cloud
    skyCondition.Fog -> R.drawable.ic_fog
    skyCondition.Drizzle -> R.drawable.ic_drizzle
    skyCondition.Rain -> R.drawable.ic_rain
    skyCondition.HeavyRain -> R.drawable.ic_heavy_rain
    skyCondition.Snow -> R.drawable.ic_snow
    skyCondition.Sleet -> R.drawable.ic_sleet
    skyCondition.Storm -> R.drawable.ic_storm
}

@Composable
internal fun ExpandAndFade(visible: Boolean, content: @Composable () -> Unit) {
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    AnimatedVisibility(
        visible,
        enter = expandHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
        exit = shrinkHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
    ) {
        val opacity = transition.animateFloat(transitionSpec = { effects }, label = "content fade") {
            if (it == EnterExitState.Visible) 1f else 0f
        }
        Box(Modifier.graphicsLayer {
            compositingStrategy = CompositingStrategy.ModulateAlpha
            alpha = opacity.value
        }) { content() }
    }
}

@Composable
fun PageTitle(text: String, modifier: Modifier = Modifier, style: TextStyle = LocalTextStyle.current) {
    Text(text, modifier, style = style, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.headlineSmallEmphasized, color: Color = MaterialTheme.colorScheme.onSurface) {
    Text(
        text,
        modifier = modifier.semantics { heading() },
        style = style,
        color = color,
    )
}

@Composable
fun TemperatureRangeBar(low: Double, high: Double, weekLow: Double, weekHigh: Double, modifier: Modifier = Modifier, plain: Boolean = false, now: Double? = null) {
    val dot = MaterialTheme.colorScheme.onSurface
    val ring = MaterialTheme.colorScheme.surfaceContainer
    val track = MaterialTheme.colorScheme.outlineVariant
    val cool = if (plain) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary
    val warm = if (plain) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.tertiary
    Canvas(modifier.height(8.dp)) {
        val corner = CornerRadius(size.height / 2)
        val span = (weekHigh - weekLow).coerceAtLeast(1.0).toFloat()
        val start = size.width * (low - weekLow).toFloat() / span
        val end = size.width * (high - weekLow).toFloat() / span
        drawRoundRect(track, cornerRadius = corner)
        drawRoundRect(
            Brush.horizontalGradient(listOf(cool, warm), 0f, size.width),
            topLeft = Offset(start, 0f),
            size = Size(end - start, size.height),
            cornerRadius = corner,
        )
        now?.let {
            val x = size.width * ((it - weekLow).toFloat() / span).coerceIn(0f, 1f)
            drawCircle(ring, size.height * 0.75f, Offset(x, size.height / 2))
            drawCircle(dot, size.height * 0.45f, Offset(x, size.height / 2))
        }
    }
}

@Composable
fun OnOffSwitch(on: Boolean) = Switch(
    checked = on,
    onCheckedChange = null,
    thumbContent = { Icon(painterResource(if (on) R.drawable.ic_check else R.drawable.ic_close), contentDescription = null, Modifier.size(SwitchDefaults.IconSize)) },
)

fun HapticFeedback.Tick() = performHapticFeedback(HapticFeedbackType.SegmentTick)

fun HapticFeedback.Toggle(on: Boolean) = performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)

fun StepAt(x: Float, width: Float, steps: Int, bars: Boolean = false): Int {
    val share = x / width.coerceAtLeast(1f)
    return (if (bars) (share * (steps + 1)).toInt() else (share * steps).roundToInt()).coerceIn(0, steps)
}

fun Modifier.Scrub(steps: Int, gutter: Dp = 0.dp, bars: Boolean = false, onPick: (Int) -> Unit): Modifier = this
    .pointerInput(steps, gutter, bars, onPick) { detectTapGestures { onPick(StepAt(it.x, size.width - gutter.toPx(), steps, bars)) } }
    .pointerInput(steps, gutter, bars, onPick) {
        detectHorizontalDragGestures(onDragStart = { onPick(StepAt(it.x, size.width - gutter.toPx(), steps, bars)) }) { change, _ ->
            onPick(StepAt(change.position.x, size.width - gutter.toPx(), steps, bars))
        }
    }

fun Modifier.ScrubSemantics(description: String, value: String, at: Int, steps: Int, onPick: (Int) -> Unit): Modifier = semantics {
    contentDescription = description
    stateDescription = value
    progressBarRangeInfo = ProgressBarRangeInfo(at.toFloat(), 0f..steps.coerceAtLeast(1).toFloat(), (steps - 1).coerceAtLeast(0))
    setProgress {
        onPick(it.roundToInt().coerceIn(0, steps))
        true
    }
}

fun DrawScope.DrawCursor(x: Float, y: Float, top: Float, bottom: Float, color: Color, ring: Color, active: Boolean) {
    drawLine(color.copy(alpha = if (active) 1f else 0.45f), Offset(x, top), Offset(x, bottom), 2.dp.toPx())
    drawCircle(ring, 7.dp.toPx(), Offset(x, y))
    drawCircle(color, 5.5.dp.toPx(), Offset(x, y), style = Stroke(3.dp.toPx()))
}

fun Modifier.Bleed(side: Dp): Modifier = layout { measurable, constraints ->
    val extra = side.roundToPx() * 2
    val width = constraints.maxWidth + extra
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra / 2, 0) }
}

@Composable
fun Readout(text: String, picked: Boolean, onReset: () -> Unit, modifier: Modifier = Modifier, elevation: Dp = 0.dp) {
    val reset = stringResource(R.string.clear_reading)
    val haptics = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptics.Tick()
            onReset()
        },
        enabled = picked,
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = elevation,
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            if (picked) Icon(painterResource(R.drawable.ic_close), contentDescription = reset, Modifier.size(16.dp))
        }
    }
}

fun Modifier.CenterOn(share: () -> Float): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0))
    layout(constraints.maxWidth, placeable.height) {
        val room = (constraints.maxWidth - placeable.width).coerceAtLeast(0)
        placeable.place((constraints.maxWidth * share() - placeable.width / 2f).roundToInt().coerceIn(0, room), 0)
    }
}

@Stable
class recede {
    var sheets by mutableIntStateOf(0)
}

val LocalRecede = staticCompositionLocalOf { recede() }

@Composable
fun RecedePage() {
    val recede = LocalRecede.current
    DisposableEffect(recede) {
        recede.sheets++
        onDispose { recede.sheets-- }
    }
}

@Composable
fun RangeCompare(low: Double, high: Double, usualLow: Double, usualHigh: Double, unit: temperatureUnit, modifier: Modifier = Modifier) {
    val floor = minOf(low, usualLow) - 2
    val ceiling = maxOf(high, usualHigh) + 2
    Column(modifier.clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(Triple(R.string.this_day, low, high), Triple(R.string.usual, usualLow, usualHigh)).forEachIndexed { index, (label, from, to) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(label), Modifier.width(72.dp), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Text(FormatTemperature(from, unit), Modifier.width(36.dp), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.End)
                TemperatureRangeBar(from, to, floor, ceiling, Modifier.weight(1f), plain = index == 1)
                Text(FormatTemperature(to, unit), Modifier.width(36.dp), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
fun ChoiceGroup(
    choices: List<Pair<Int, Int>>,
    selected: Int,
    onSelect: (Int) -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    iconsWidth: Dp = 304.dp,
    labelSelectedOnly: Boolean = false,
    iconsOnly: Boolean = false,
) {
    val haptics = LocalHapticFeedback.current
    BoxWithConstraints(modifier.semantics { contentDescription = description }) {
        val wide = maxWidth >= iconsWidth * LocalDensity.current.fontScale
        val showIcons = wide || labelSelectedOnly || iconsOnly
        val collapse = labelSelectedOnly && !wide
        Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
            choices.forEachIndexed { index, (label, icon) ->
                val checked = selected == index
                val weight by animateFloatAsState(if (collapse && checked) SelectedWeight else 1f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "choice")
                ToggleButton(
                    checked = checked,
                    onCheckedChange = {
                        if (selected != index) haptics.Tick()
                        onSelect(index)
                    },
                    shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        choices.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    },
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    colors = ToggleButtonDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
                    modifier = Modifier.weight(weight).semantics { role = Role.RadioButton },
                ) {
                    val text = stringResource(label)
                    if (showIcons) Icon(painterResource(icon), contentDescription = if (iconsOnly || collapse && !checked) text else null, Modifier.size(ButtonDefaults.IconSize))
                    AnimatedVisibility(!iconsOnly && (!collapse || checked)) {
                        Row {
                            if (showIcons) Spacer(Modifier.size(6.dp))
                            Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

private const val SelectedWeight = 4f

val PickShapes = IconToggleButtonShapes(
    shape = RoundedCornerShape(percent = 33),
    pressedShape = RoundedCornerShape(percent = 25),
    checkedShape = CircleShape,
)

private val ListCorner = 28.dp
private val ListInnerCorner = 8.dp

fun ListShape(index: Int, count: Int): RoundedCornerShape {
    val top = if (index == 0) ListCorner else ListInnerCorner
    val bottom = if (index == count - 1) ListCorner else ListInnerCorner
    return RoundedCornerShape(top, top, bottom, bottom)
}

@Composable
fun ListShapes(index: Int, count: Int): ListItemShapes = ListItemDefaults.segmentedShapes(index = index, count = count).copy(shape = ListShape(index, count))
