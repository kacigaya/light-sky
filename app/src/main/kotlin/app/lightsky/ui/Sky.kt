package app.lightsky.ui

import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import app.lightsky.ui.theme.LocalDarkness
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.lightsky.domain.skyCondition
import kotlin.math.ceil
import kotlinx.coroutines.flow.collectLatest

private val SkyMargin = 80.dp
private val SheetRadius = 36.dp
private val SheetFlattens = 60.dp
private val SheetStretch = 40.dp
val SheetLead = 16.dp
val ForecastSpacing = 24.dp
private val ShadeStep = 0.8.dp
private const val ShadeSteps = 8
private const val ShadeAlpha = 0.016f
private const val BankPeriod = 480
private const val EdgeOverlapPx = 2
private const val StreakTile = 240f
private const val StreakSlant = 0.25f

data class skyTones(val top: Color, val low: Color, val far: Color, val middle: Color, val near: Color, val glow: Color, val halo: Color, val star: Color, val rain: Color) {
    val behindText get() = listOf(top, low, far, middle, near)
}

private val WetSky = setOf(skyCondition.Drizzle, skyCondition.Rain, skyCondition.HeavyRain, skyCondition.Sleet, skyCondition.Storm)
private val OpenSky = setOf(skyCondition.Clear, skyCondition.PartlyCloudy)

private const val PageContrast = 2.1f

private fun Color.NearPage(page: Color): Color = (0..10).asSequence().map { lerp(this, page, it / 10f) }.firstOrNull {
    val tone = it.luminance() + 0.05f
    val back = page.luminance() + 0.05f
    maxOf(tone, back) / minOf(tone, back) <= PageContrast
} ?: page

fun SkyTones(scheme: ColorScheme, condition: skyCondition, isDay: Boolean, darkness: Float = if (scheme.surface.luminance() < 0.5f) 1f else 0f): skyTones = when (darkness) {
    0f -> TonesOf(scheme, condition, isDay, dark = false)
    1f -> TonesOf(scheme, condition, isDay, dark = true)
    else -> Mix(TonesOf(scheme, condition, isDay, dark = false), TonesOf(scheme, condition, isDay, dark = true), darkness)
}

private fun Mix(light: skyTones, dark: skyTones, darkness: Float) = skyTones(
    top = lerp(light.top, dark.top, darkness),
    low = lerp(light.low, dark.low, darkness),
    far = lerp(light.far, dark.far, darkness),
    middle = lerp(light.middle, dark.middle, darkness),
    near = lerp(light.near, dark.near, darkness),
    glow = lerp(light.glow, dark.glow, darkness),
    halo = lerp(light.halo, dark.halo, darkness),
    star = lerp(light.star, dark.star, darkness),
    rain = lerp(light.rain, dark.rain, darkness),
)

private fun TonesOf(scheme: ColorScheme, condition: skyCondition, isDay: Boolean, dark: Boolean): skyTones {
    val page = scheme.surface
    val cool = scheme.secondaryContainer
    val clear = scheme.primaryContainer
    val lit = isDay && condition in OpenSky
    val base = if (lit || (dark && !isDay)) clear else cool
    val over = { color: Color, share: Float -> lerp(page, color, share) }
    val deep = { share: Float -> if (dark) over(cool, share) else lerp(scheme.onSecondaryContainer, cool, share) }
    return skyTones(
        top = when {
            !isDay -> if (dark) page else deep(0.78f)
            condition in WetSky -> deep(0.8f)
            lit -> if (dark) over(clear, 0.7f) else clear
            else -> deep(if (dark) 0.62f else 0.88f)
        }.NearPage(page),
        low = when {
            lit -> if (dark) clear else over(clear, 0.7f)
            !dark -> cool
            else -> over(base, if (isDay) 0.8f else 0.45f)
        }.NearPage(page),
        far = when {
            lit -> over(clear, if (dark) 0.72f else 0.75f)
            !dark -> deep(0.9f)
            else -> over(base, if (isDay) 0.88f else 0.34f)
        }.NearPage(page),
        middle = over(base, if (lit) 0.42f else if (!dark) 0.55f else if (isDay) 0.48f else 0.22f).NearPage(page),
        near = over(base, if (lit) 0.16f else 0.18f).NearPage(page),
        glow = (if (isDay) scheme.tertiaryContainer else if (dark) cool else scheme.surfaceContainerLowest).NearPage(page),
        halo = (if (!dark) scheme.surfaceContainerLowest else if (isDay) scheme.tertiaryContainer else cool).NearPage(page),
        star = if (dark) scheme.onSurfaceVariant else scheme.surfaceContainerLowest,
        rain = scheme.primary,
    )
}

private class cloudBank(val rise: Float, val clearDrop: Float, val depth: Float, val hold: Float, val bumps: List<Triple<Int, Int, Int>>)

private val Banks = listOf(
    cloudBank(-29f, 34f, 3f, 0.06f, listOf(Triple(20, 40, 0), Triple(84, 58, 6), Triple(160, 46, 4), Triple(238, 66, 0), Triple(322, 92, 4), Triple(414, 72, 2))),
    cloudBank(9f, 24f, 7f, 0.15f, listOf(Triple(-6, 46, 0), Triple(62, 38, 6), Triple(128, 54, 8), Triple(212, 40, 6), Triple(286, 52, 4), Triple(362, 70, 8), Triple(440, 54, 2))),
    cloudBank(26f, 14f, 12f, 0.26f, listOf(Triple(36, 48, 16), Triple(100, 40, 14), Triple(168, 54, 22), Triple(236, 42, 14), Triple(306, 52, 18), Triple(378, 44, 12), Triple(446, 54, 18))),
)

private class rainLayer(val count: Int, val length: Float, val width: Float, val alpha: Float, val seconds: Float, val depth: Float)

private val RainLayers = listOf(rainLayer(26, 14f, 1.6f, 0.3f, 1.5f, 4f), rainLayer(16, 24f, 2.6f, 0.42f, 0.95f, 9f))

private val Stars = listOf(70 to 118, 150 to 82, 262 to 176, 286 to 70, 330 to 128, 440 to 92, 210 to 116, 52 to 60)

private fun CacheDrawScope.BankEdge(bank: cloudBank): ImageBitmap {
    val unit = 1.dp.toPx()
    val margin = SkyMargin.toPx()
    val width = size.width
    val height = ceil(bank.bumps.maxOf { (_, radius, drop) -> radius - drop } * unit + ShadeSteps * ShadeStep.toPx())
    val path = Path().apply {
        addRect(Rect(-margin, 0f, width + margin, ShadeSteps * ShadeStep.toPx() + EdgeOverlapPx))
        var tile = 0f
        while (tile < width + 2 * margin) {
            bank.bumps.forEach { (x, radius, drop) -> addOval(Rect(Offset(tile - margin + x * unit, drop * unit), radius * unit)) }
            tile += BankPeriod * unit
        }
    }
    return EdgeImage(width + 2 * margin, height) {
        translate(margin, height) {
            DrawShade { drawPath(path, it) }
            drawPath(path, Color.White)
        }
    }
}

private fun CacheDrawScope.EdgeImage(width: Float, height: Float, draw: DrawScope.() -> Unit): ImageBitmap {
    val image = ImageBitmap(ceil(width).toInt().coerceAtLeast(1), ceil(height).toInt() + EdgeOverlapPx)
    CanvasDrawScope().draw(this, layoutDirection, Canvas(image), Size(image.width.toFloat(), image.height.toFloat()), draw)
    return image
}

fun LazyListState.SheetTop(lead: Float): Float {
    val info = layoutInfo
    val sheet = info.visibleItemsInfo.firstOrNull { it.index == 1 }
    return when {
        sheet != null -> (sheet.offset - info.viewportStartOffset - lead).coerceAtLeast(0f)
        firstVisibleItemIndex > 1 -> 0f
        else -> Float.MAX_VALUE
    }
}

private fun DrawScope.DrawShade(draw: DrawScope.(Color) -> Unit) {
    for (index in ShadeSteps downTo 1) translate(top = -index * ShadeStep.toPx()) { draw(Color.Black.copy(alpha = ShadeAlpha)) }
}

private fun EdgeTint(color: Color) = ColorFilter.tint(color, BlendMode.Modulate)

private fun DrawScope.SheetEdge(color: Color, radius: Float) {
    val corner = CornerRadius(radius)
    val area = Size(size.width, 2 * radius + ShadeSteps * ShadeStep.toPx() + EdgeOverlapPx)
    DrawShade { drawRoundRect(it, Offset.Zero, area, corner) }
    drawRoundRect(color, Offset.Zero, area, corner)
}

fun Modifier.ForecastSheet(list: LazyListState, color: () -> Color): Modifier = drawWithCache {
    val lead = SheetLead.toPx()
    val radius = SheetRadius.toPx()
    val shadow = ceil(ShadeSteps * ShadeStep.toPx())
    val edge = EdgeImage(size.width, shadow + radius) {
        translate(top = shadow) { SheetEdge(Color.White, radius) }
    }
    onDrawBehind {
        val top = list.SheetTop(lead)
        if (top <= 0f) return@onDrawBehind
        val corner = minOf(1f, top / SheetFlattens.toPx()) * radius
        val tone = color()
        if (corner == radius) {
            drawImage(edge, Offset(0f, -lead - shadow), colorFilter = EdgeTint(tone))
        } else {
            translate(top = -lead) { SheetEdge(tone, corner) }
        }
        drawRect(tone, Offset(0f, corner - lead), Size(size.width, size.height + list.layoutInfo.viewportSize.height))
    }
}

@Composable
fun Sky(condition: skyCondition, isDay: Boolean, list: LazyListState, listTop: Dp, moving: Boolean, drift: () -> Offset, swiping: () -> Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val darkness = LocalDarkness.current
    val shown = rememberUpdatedState(remember(scheme, condition, isDay, darkness) { SkyTones(scheme, condition, isDay, darkness) })
    val wet = condition in WetSky
    var fall by remember { mutableFloatStateOf(0f) }
    if (wet && moving) LaunchedEffect(list) {
        snapshotFlow { list.isScrollInProgress || list.SheetTop(0f) <= 0f }.collectLatest { paused ->
            var last = 0L
            while (!paused) withInfiniteAnimationFrameNanos { now ->
                if (last != 0L) fall += (now - last) / 1e9f
                last = now
            }
        }
    }
    Spacer(
        modifier.fillMaxSize().drawWithCache {
            val unit = 1.dp.toPx()
            val margin = SkyMargin.toPx()
            val banks = Banks.map { BankEdge(it) }
            onDrawBehind {
                val tones = shown.value
                val colors = listOf(tones.far, tones.middle, tones.near)
                val info = list.layoutInfo
                val hero = info.visibleItemsInfo.firstOrNull { it.index == 0 } ?: return@onDrawBehind
                val lead = SheetLead.toPx()
                val top = list.SheetTop(lead)
                if (top <= 0f) return@onDrawBehind
                val horizon = listTop.toPx() - info.viewportStartOffset + hero.size + ForecastSpacing.toPx() - lead
                val scroll = if (moving) -hero.offset.toFloat() else 0f
                val lean = drift()
                val mirror = layoutDirection == LayoutDirection.Rtl
                val across = { x: Float -> if (mirror) size.width - x else x }
                val bottom = if (swiping()) size.height else minOf(size.height, listTop.toPx() + top + (SheetRadius + SheetStretch).toPx())
                clipRect(bottom = bottom) {
                    drawRect(Brush.verticalGradient(listOf(tones.top, tones.low), 0f, horizon), size = Size(size.width, horizon + SheetRadius.toPx()))
                    if (condition in OpenSky) {
                        val center = Offset(across(size.width - 76 * unit), horizon - 90 * unit)
                        listOf(Triple(190f, 0.3f, 1f), Triple(136f, 0.45f, 3f), Triple(88f, if (isDay) 0.85f else 0.6f, 5f)).forEachIndexed { index, (radius, alpha, depth) ->
                            drawCircle(if (index == 0) tones.halo else tones.glow, radius * unit, center - lean * (depth * unit), alpha)
                        }
                    }
                    if (!isDay) Stars.forEachIndexed { index, (x, y) ->
                        drawCircle(tones.star, (if (index % 3 == 0) 2.2f else 1.4f) * unit, Offset(across(x * unit), y * unit) - lean * (2 * unit))
                    }
                    Banks.forEachIndexed { index, bank ->
                        val y = horizon + (bank.rise + if (condition == skyCondition.Clear) bank.clearDrop else 0f) * unit - scroll * bank.hold
                        translate(-lean.x * bank.depth * unit, y - lean.y * bank.depth * unit / 2) {
                            val edge = banks[index]
                            drawRect(colors[index], Offset(-margin, 0f), Size(size.width + 2 * margin, size.height))
                            drawImage(edge, Offset(-margin, EdgeOverlapPx - edge.height.toFloat()), colorFilter = EdgeTint(colors[index]))
                        }
                        if (wet) RainLayers.getOrNull(index)?.let { DrawRain(it, tones.rain, fall, horizon, unit, lean, across) }
                    }
                }
            }
        },
    )
}

private fun DrawScope.DrawRain(layer: rainLayer, color: Color, fall: Float, horizon: Float, unit: Float, lean: Offset, across: (Float) -> Float) {
    val phase = fall / layer.seconds % 1f
    val width = size.width / unit + 160
    val tiles = (horizon / unit / StreakTile).toInt() + 1
    for (index in 0 until layer.count) for (tile in -1..tiles) {
        val y = index * 83 % StreakTile + (tile + phase) * StreakTile
        val x = index * 137.5f % width - y * StreakSlant
        val clear = ((x * unit / size.width - 0.54f) / 0.18f).coerceIn(0f, 1f)
        if (clear == 0f) continue
        val from = Offset(across(x * unit), y * unit) - lean * (layer.depth * unit)
        val run = layer.length * StreakSlant * unit * if (layoutDirection == LayoutDirection.Rtl) 1 else -1
        drawLine(color, from, from + Offset(run, layer.length * unit), layer.width * unit, StrokeCap.Round, alpha = layer.alpha * clear)
    }
}
