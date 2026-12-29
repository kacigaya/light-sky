package app.lightsky.ui

import java.time.Instant
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.material3.IconToggleButtonShapes
import android.content.res.Resources
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lightsky.R
import app.lightsky.domain.LikelyRainPercent
import app.lightsky.domain.NextHour
import app.lightsky.domain.appSettings
import app.lightsky.domain.forecast
import app.lightsky.domain.hourForecast
import app.lightsky.domain.nextHour
import app.lightsky.domain.nowcast
import app.lightsky.domain.weatherAlert
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val SkyGutter = 24.dp
private val StripStart = 20.dp
private val ChipWidth = 64.dp
private val ChipHeight = 128.dp
private val ChipGap = 4.dp
private val ShortWindow = 640.dp
private val HeroTextGuess = 220.dp
private val StripHeaderGuess = 48.dp
private const val HoursPerSecond = 1f
private const val HourStepMillis = 1000L
private const val Glass = 0.16f
private const val TextEndGap = 0.02f
private val PlayShapes = IconToggleButtonShapes(shape = CircleShape, pressedShape = RoundedCornerShape(percent = 25), checkedShape = RoundedCornerShape(percent = 33))

@Stable
class hourStrip(val row: LazyListState) {
    internal var gap = 0f
    var playing by mutableStateOf(false)
    var settled by mutableIntStateOf(row.firstVisibleItemIndex)

    val position: Float
        get() {
            val first = row.firstVisibleItemIndex
            val offset = row.firstVisibleItemScrollOffset
            if (offset == 0) return first.toFloat()
            val size = row.layoutInfo.visibleItemsInfo.firstOrNull { it.index == first }?.size ?: return first.toFloat()
            return first + (offset / (size + gap)).coerceIn(0f, 1f)
        }

    val index by derivedStateOf { position.roundToInt() }
    val busy by derivedStateOf { row.isScrollInProgress || playing }

    suspend fun Play(last: Int, moving: Boolean) {
        if (index >= last) row.scrollToItem(0)
        if (moving) {
            row.scroll(MutatePriority.Default) {
                var before = withFrameNanos { it }
                while (position < last - 0.001f && row.canScrollForward) withFrameNanos { now ->
                    val first = row.layoutInfo.visibleItemsInfo.firstOrNull { it.index == row.firstVisibleItemIndex }
                    val pitch = (first?.size ?: 0) + gap
                    if (scrollBy(pitch * HoursPerSecond * (now - before) / 1e9f) == 0f && now != before) return@withFrameNanos
                    before = now
                }
            }
        } else {
            while (index < last) {
                row.scrollToItem(index + 1)
                delay(HourStepMillis)
            }
        }
    }
}

@Composable
fun rememberHourStrip(forecast: forecast): hourStrip {
    val point = forecast.point
    return key(point) {
        val row = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
        val gap = with(LocalDensity.current) { ChipGap.toPx() }
        remember(row) { hourStrip(row) }.also { strip ->
            strip.gap = gap
            LaunchedEffect(strip) { snapshotFlow { strip.busy to strip.index }.collect { (busy, index) -> if (!busy) strip.settled = index } }
        }
    }
}

private fun When(res: Resources, forecast: forecast, hour: hourForecast, is24Hour: Boolean): String {
    val today = forecast.current.time.atZone(forecast.zone).toLocalDate()
    return res.getString(R.string.day_time, DayText(res, hour.time.atZone(forecast.zone).toLocalDate(), today), ClockText(hour.time, forecast.zone, is24Hour))
}

private fun RainLine(res: Resources, next: nextHour): String? = when (next) {
    is nextHour.starting -> res.getString(R.string.notification_rain_starting, RainIntensityLabel(res, next.intensity), next.minutes)
    is nextHour.stopping -> res.getString(R.string.notification_rain_stopping, next.minutes)
    else -> null
}

@Composable
fun NowHero(
    forecast: forecast,
    hours: List<hourForecast>,
    strip: hourStrip,
    nowcast: nowcast?,
    settings: appSettings,
    is24Hour: Boolean,
    moving: Boolean,
    warning: weatherAlert?,
    onOpenAlert: (weatherAlert) -> Unit,
    places: Int,
    placeIndex: Int,
    onStep: (Int) -> Unit,
    height: Dp,
    onMeasured: (textBottom: Float, textEnd: Float, hoursTop: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val measured by rememberUpdatedState(onMeasured)
    var textBottom by remember { mutableIntStateOf(0) }
    var textEnd by remember { mutableFloatStateOf(1f) }
    val mirror = LocalLayoutDirection.current == LayoutDirection.Rtl
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Column(modifier.fillMaxWidth().heightIn(min = height)) {
            Column(Modifier.padding(horizontal = SkyGutter).onPlaced {
                textBottom = (it.positionInParent().y + it.size.height).roundToInt()
                val width = it.parentLayoutCoordinates?.size?.width ?: 0
                textEnd = if (mirror || width == 0) 1f else (it.positionInParent().x + it.size.width) / width + TextEndGap
            }) {
                if (places > 1) PlaceDots(places, placeIndex, onStep, Modifier.padding(start = 4.dp, bottom = 12.dp), Color.White, Color.White.copy(alpha = 0.55f))
                Later(HeroTextGuess) { Column { HeroText(forecast, hours, strip, nowcast, settings, is24Hour, short = height < ShortWindow) } }
            }
            warning?.let { WarningPill(it, forecast.current.time, forecast.zone, is24Hour, { onOpenAlert(it) }, Modifier.padding(start = SkyGutter, top = 12.dp, end = SkyGutter)) }
            Spacer(Modifier.weight(1f))
            if (hours.isNotEmpty()) {
                Column(Modifier.onPlaced { measured(textBottom.toFloat(), textEnd, it.positionInParent().y) }) {
                    HourStrip(hours, forecast, strip, settings, is24Hour, moving)
                }
            }
        }
    }
}

@Composable
private fun HeroText(forecast: forecast, hours: List<hourForecast>, strip: hourStrip, nowcast: nowcast?, settings: appSettings, is24Hour: Boolean, short: Boolean) {
    val res = LocalResources.current
    val unit = settings.temperature
    val current = forecast.current
    val today = forecast.daily.firstOrNull()
    val picked = hours.getOrNull(strip.index)?.takeIf { strip.index > 0 }
    val type = MaterialTheme.typography
    val size = with(LocalDensity.current) { ((if (short) 88.dp else 120.dp) * fontScale.coerceAtMost(1.3f)).toSp() }
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text(
            FormatTemperature(picked?.temperatureC ?: current.temperatureC, unit),
            style = type.displayLargeEmphasized.copy(fontSize = size, lineHeight = size * 0.78f, letterSpacing = (-3).sp, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)),
            maxLines = 1,
        )
        Text(ConditionLabel(res, picked?.condition ?: current.condition, picked?.isDay ?: current.isDay), style = type.headlineMediumEmphasized)
        val rain = nowcast?.let { RainLine(res, NextHour(it.ratesMmPerHour)) }
        val line = when {
            picked != null -> R.drawable.ic_clock to res.getString(R.string.moment_chance, When(res, forecast, picked, is24Hour), picked.precipitationProbability)
            rain != null -> R.drawable.ic_umbrella to rain
            else -> forecast.yesterdayC?.let { R.drawable.ic_history to YesterdayText(res, current.temperatureC, it, unit) }
        }
        line?.let { (icon, text) ->
            Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(icon), contentDescription = null, Modifier.size(20.dp))
                Text(text, style = type.titleMediumEmphasized)
            }
        }
        Text(
            when {
                picked != null -> stringResource(R.string.feels_like_wind, FormatTemperature(picked.feelsLikeC, unit), FormatSpeed(picked.windSpeedKmh, settings.wind))
                today == null -> stringResource(R.string.feels_like, FormatTemperature(current.feelsLikeC, unit))
                else -> stringResource(R.string.feels_like_high_low, FormatTemperature(current.feelsLikeC, unit), FormatTemperature(today.maxC, unit), FormatTemperature(today.minC, unit))
            },
            Modifier.padding(top = 2.dp),
            style = type.bodyLarge,
        )
    }
    val settled = hours.getOrNull(strip.settled)
    if (settled != null) {
        val spoken = listOf(
            if (strip.settled == 0) stringResource(R.string.now) else When(res, forecast, settled, is24Hour),
            ConditionLabel(res, settled.condition, settled.isDay),
            FormatTemperature(settled.temperatureC, unit),
        ).joinToString(", ")
        Box(Modifier.size(1.dp).semantics {
            liveRegion = LiveRegionMode.Polite
            contentDescription = spoken
        })
    }
}

@Composable
private fun WarningPill(alert: weatherAlert, now: Instant, zone: ZoneId, is24Hour: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val res = LocalResources.current
    val locale = LocalConfiguration.current.locales[0]
    val time = when {
        alert.start != null && alert.start.isAfter(now) -> "${alert.start.atZone(zone).dayOfWeek.getDisplayName(TextStyle.SHORT, locale)} ${ClockText(alert.start, zone, is24Hour)}"
        alert.end != null -> stringResource(R.string.until, "${alert.end.atZone(zone).dayOfWeek.getDisplayName(TextStyle.SHORT, locale)} ${ClockText(alert.end, zone, is24Hour)}")
        else -> null
    }
    val label = listOfNotNull(stringResource(R.string.warning), SeverityLabel(res, alert.severity)).joinToString(", ")
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.largeIncreased,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    ) {
        Row(Modifier.heightIn(min = 40.dp).padding(start = 14.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(painterResource(R.drawable.ic_warning), contentDescription = label, Modifier.size(20.dp))
            Text(alert.title, Modifier.weight(1f, fill = false).padding(vertical = 8.dp), style = MaterialTheme.typography.labelLargeEmphasized, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (time != null) Text(time, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, Modifier.size(18.dp))
        }
    }
}

internal data class hourCell(val index: Int, val marks: List<stripItem>)

internal fun Cells(items: List<stripItem>): List<hourCell> {
    val cells = mutableListOf<Pair<Int, MutableList<stripItem>>>()
    items.forEach { item -> if (item is stripItem.hour) cells += item.index to mutableListOf() else cells.lastOrNull()?.second?.add(item) }
    return cells.map { (index, marks) -> hourCell(index, marks) }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HourStrip(hours: List<hourForecast>, forecast: forecast, strip: hourStrip, settings: appSettings, is24Hour: Boolean, moving: Boolean) {
    val zone = forecast.zone
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val cells = remember(hours, forecast) { Cells(StripItems(hours, forecast.daily, forecast.current.time, zone)) }
    val today = remember(forecast) { forecast.current.time.atZone(zone).toLocalDate() }
    val seek = { index: Int ->
        strip.playing = false
        if (index != strip.index) haptics.Tick()
        scope.launch {
            if (!moving) return@launch strip.row.scrollToItem(index)
            val target = strip.row.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
            if (target != null) strip.row.animateScrollBy(target.offset.toFloat()) else strip.row.animateScrollToItem(index)
        }
        Unit
    }
    val flows = rememberFlow(moving)
    if (strip.playing) LaunchedEffect(strip) {
        try {
            strip.Play(hours.lastIndex, flows)
        } finally {
            strip.playing = false
        }
    }
    val dragged by strip.row.interactionSource.collectIsDraggedAsState()
    if (dragged) LaunchedEffect(strip) {
        var last = strip.index
        snapshotFlow { strip.index }.collect {
            if (it != last) haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
            last = it
        }
    }
    Later(StripHeaderGuess) {
        Row(Modifier.padding(start = SkyGutter, end = 12.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            SectionTitle(stringResource(R.string.next_24_hours), Modifier.weight(1f), style = MaterialTheme.typography.titleMediumEmphasized, color = Color.White)
            if (strip.settled > 0) Surface(onClick = { seek(0) }, shape = CircleShape, color = Color.White.copy(alpha = Glass), contentColor = Color.White) {
                val description = stringResource(R.string.back_to_now)
                Row(
                    Modifier.heightIn(min = 40.dp).padding(start = 12.dp, end = 16.dp).clearAndSetSemantics { contentDescription = description },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_undo), contentDescription = null, Modifier.size(18.dp))
                    Text(stringResource(R.string.now), style = MaterialTheme.typography.labelLargeEmphasized)
                }
            }
            FilledIconToggleButton(
                checked = strip.playing,
                onCheckedChange = {
                    haptics.Toggle(it)
                    if (it) strip.playing = true else seek(strip.index)
                },
                shapes = PlayShapes,
                colors = IconButtonDefaults.filledIconToggleButtonColors(
                    containerColor = Color.White.copy(alpha = Glass),
                    contentColor = Color.White,
                    checkedContainerColor = Color.White,
                    checkedContentColor = Color.Black,
                ),
            ) {
                Icon(painterResource(if (strip.playing) R.drawable.ic_pause else R.drawable.ic_play), contentDescription = stringResource(if (strip.playing) R.string.pause_hours else R.string.play_hours))
            }
        }
    }
    val now = stringResource(R.string.now)
    val chip = ChipWidth * (LocalDensity.current.fontScale * 0.8f).coerceAtLeast(1f)
    Later(ChipHeight, Modifier.padding(top = 4.dp)) {
        BoxWithConstraints {
            LazyRow(
                state = strip.row,
                overscrollEffect = null,
                flingBehavior = rememberSnapFlingBehavior(strip.row, SnapPosition.Start),
                contentPadding = PaddingValues(start = StripStart, end = (maxWidth - StripStart - chip).coerceAtLeast(StripStart)),
                horizontalArrangement = Arrangement.spacedBy(ChipGap),
            ) {
                itemsIndexed(cells) { index, cell ->
                    Row(
                        Modifier.graphicsLayer {
                            val left = strip.row.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }?.offset ?: 0
                            alpha = (1f + left / StripStart.toPx()).coerceIn(0f, 1f)
                        },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val hour = hours[cell.index]
                        HourChip(hour, if (index == 0) now else HourText(hour.time, zone, is24Hour), settings, index == strip.settled, Modifier.width(chip)) { seek(index) }
                        cell.marks.forEach { mark ->
                            when (mark) {
                                is stripItem.day -> DayMark(mark.date, today)
                                is stripItem.sun -> SunMark(mark.rise, ClockText(mark.time, zone, is24Hour))
                                is stripItem.hour -> Unit
                            }
                        }
                    }
                }
            }
            Lens(strip, chip, Modifier.matchParentSize())
        }
    }
}

@Composable
private fun Lens(strip: hourStrip, chip: Dp, modifier: Modifier) {
    val round = animateFloatAsState(if (strip.busy) 20f else 32f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "lens")
    val mirror = LocalLayoutDirection.current == LayoutDirection.Rtl
    Spacer(modifier.drawBehind {
        val left = StripStart.toPx()
        val area = Size(chip.toPx(), size.height)
        val at = Offset(if (mirror) size.width - left - area.width else left, 0f)
        val corner = CornerRadius(round.value.dp.toPx())
        val line = 2.dp.toPx()
        drawRoundRect(Color.White, at, area, corner, alpha = 0.12f)
        drawRoundRect(Color.White, at + Offset(line / 2, line / 2), Size(area.width - line, area.height - line), corner, style = Stroke(line))
    })
}

@Composable
private fun DayMark(date: LocalDate, today: LocalDate) {
    Text(DayText(LocalResources.current, date, today), Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.labelMediumEmphasized)
}

@Composable
private fun SunMark(rise: Boolean, time: String) {
    val label = stringResource(if (rise) R.string.sunrise else R.string.sunset)
    Column(
        Modifier.widthIn(min = 48.dp).clearAndSetSemantics { contentDescription = "$label $time" },
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(painterResource(if (rise) R.drawable.ic_sunrise else R.drawable.ic_sunset), contentDescription = null, Modifier.size(24.dp))
        Text(time, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun HourChip(hour: hourForecast, label: String, settings: appSettings, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .heightIn(min = ChipHeight)
            .clip(RoundedCornerShape(32.dp))
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        Icon(painterResource(ConditionIcon(hour.condition, hour.isDay)), contentDescription = ConditionLabel(LocalResources.current, hour.condition, hour.isDay), Modifier.size(24.dp))
        Text(FormatTemperature(hour.temperatureC, settings.temperature), style = MaterialTheme.typography.titleMediumEmphasized, maxLines = 1)
        Text(
            "${hour.precipitationProbability}%",
            style = if (hour.precipitationProbability >= LikelyRainPercent) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
            maxLines = 1,
        )
    }
}
