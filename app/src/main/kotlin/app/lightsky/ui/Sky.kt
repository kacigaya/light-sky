package app.lightsky.ui

import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

val SheetRadius = 28.dp
private val SheetFlattens = 60.dp
val SheetStretch = 40.dp
val SheetLead = 24.dp
val ForecastSpacing = 12.dp
private val ShadeStep = 0.8.dp
private const val ShadeSteps = 8
private const val ShadeAlpha = 0.016f
private const val EdgeOverlapPx = 2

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

private data class edgeSize(val width: Float, val radius: Float, val shadow: Float)

private var SheetImage: Pair<edgeSize, ImageBitmap>? = null

fun Modifier.ForecastSheet(list: LazyListState, color: () -> Color): Modifier = drawWithCache {
    val lead = SheetLead.toPx()
    val radius = SheetRadius.toPx()
    val shadow = ceil(ShadeSteps * ShadeStep.toPx())
    val wanted = edgeSize(size.width, radius, shadow)
    val edge = SheetImage?.takeIf { it.first == wanted }?.second ?: EdgeImage(size.width, shadow + radius) {
        translate(top = shadow) { SheetEdge(Color.White, radius) }
    }.also { SheetImage = wanted to it }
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
