package app.lightsky.ui

import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.produceState
import androidx.compose.runtime.State
import android.os.Build
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import app.lightsky.domain.SkyAir
import app.lightsky.domain.skyCondition
import app.lightsky.domain.skyScene
import app.lightsky.ui.theme.LocalDarkness
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.delay

private const val TileFrameMillis = 33L
private const val BladeSteps = 4
private const val BladeLayers = 3
private const val Fade = 0.46f

fun HumidityShot(scene: skyScene, percent: Int) = skyShot(
    scene.copy(air = SkyAir(skyCondition.Cloudy)),
    horizon = 0.25f,
    glass = (((percent / 5f).roundToInt() * 5 - 30) / 60f).coerceIn(0.15f, 1f),
)

fun UvShot(scene: skyScene) = skyShot(scene, horizon = 0.34f, sunX = if (scene.dayShare >= 0f) 0.2f else null, sunY = if (scene.dayShare >= 0f) 0.17f else null)

fun VisibilityShot(scene: skyScene, meters: Double) = skyShot(
    scene.copy(air = SkyAir(skyCondition.PartlyCloudy), relief = 1f),
    horizon = 0.62f,
    fog = (1.05f - (meters / 1000).roundToInt() / 18f).coerceIn(0f, 0.9f),
    trees = true,
)

@Composable
fun TilePicture(shot: skyShot, modifier: Modifier) = SkyPicture(shot, modifier, fadeTop = Fade, container = MaterialTheme.colorScheme.surfaceContainer, dims = true)

private fun Chance(seed: Float): Float {
    val x = sin(seed * 127.1f) * 43758.547f
    return x - kotlin.math.floor(x)
}

private fun Color.Lit(light: Float) = Color((red * light).coerceIn(0f, 1f), (green * light).coerceIn(0f, 1f), (blue * light).coerceIn(0f, 1f), alpha)

@Composable
private fun Modifier.WhileSeen(moving: Boolean, onSecond: (Float) -> Unit): Modifier {
    var seen by remember { mutableStateOf(false) }
    val pageMoving = LocalPageMoving.current
    if (moving && seen && !skyPace.weak) LaunchedEffect(Unit) {
        while (true) {
            delay(TileFrameMillis)
            if (!pageMoving()) onSecond(TileFrameMillis / 1000f)
        }
    }
    return onGloballyPositioned { seen = it.boundsInWindow().height > 0f }
}

private class meadow(private val area: Size, unit: Float, private val light: Float) {
    private class blade(val x: Float, val tall: Float, val width: Float, val sway: Float, val lean: Float, val layer: Int, val tone: Int)

    private val blades = buildList {
        for (layer in 0 until BladeLayers) {
            val step = (3.6f - layer * 0.5f) * unit * 1.15f
            var index = 0
            while (index * step < area.width + 8 * unit) {
                val a = Chance(index * 3.1f + layer * 91f)
                val b = Chance(index * 7.7f + layer * 13f)
                val red = listOf(118, 92, 58)[layer] + (b * 40).toInt()
                val green = listOf(146, 124, 92)[layer] + (b * 34).toInt()
                val blue = listOf(70, 48, 30)[layer] + (a * 16).toInt()
                add(
                    blade(
                        (index + a) * step - 4 * unit, area.height * (0.42f + 0.36f * b) * (1.12f - layer * 0.14f), (1.3f + layer * 0.7f) * unit,
                        b * 5f, (a - 0.5f) * 9f * unit, layer, Color(red, green, blue).Lit(light).toArgb(),
                    ),
                )
                index++
            }
        }
    }
    private val rows = BladeSteps + 1
    private val points = FloatArray(blades.size * rows * 4)
    private val colors = IntArray(points.size / 2 * if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) 2 else 1)
    private val order = ShortArray(blades.size * BladeSteps * 6)
    private val pixel = unit

    init {
        blades.forEachIndexed { index, blade ->
            for (row in 0 until rows) {
                val at = (index * rows + row) * 2
                val tip = row / BladeSteps.toFloat()
                val tone = Color(blade.tone).Lit(0.72f + 0.42f * tip).toArgb()
                colors[at] = tone
                colors[at + 1] = tone
                if (row < BladeSteps) {
                    val slot = (index * BladeSteps + row) * 6
                    intArrayOf(at, at + 1, at + 2, at + 1, at + 3, at + 2).forEachIndexed { k, v -> order[slot + k] = v.toShort() }
                }
            }
        }
    }

    fun Draw(scope: DrawScope, time: Float, wind: Float, toLeft: Boolean) {
        var at = 0
        blades.forEach { blade ->
            val along = blade.x / pixel
            val gust = 0.5f + 0.32f * sin(time * (1 + wind * 0.05f) - along * 0.032f + blade.layer) + 0.18f * sin(time * (2.3f + wind * 0.08f) - along * 0.09f + blade.sway)
            val bend = blade.tall * minOf(1.05f, 0.05f + wind / 34f * gust) + blade.lean
            val rise = sqrt(maxOf(blade.tall * blade.tall - bend * bend * 0.8f, blade.tall * blade.tall * 0.12f))
            for (row in 0 until rows) {
                val share = row / BladeSteps.toFloat()
                val x = blade.x + bend * share * share
                val x2 = if (toLeft) area.width - x else x
                val y = area.height + pixel - rise * (share * (1.35f - 0.35f * share))
                val half = blade.width * (1f - share)
                points[at++] = x2 - half
                points[at++] = y
                points[at++] = x2 + half
                points[at++] = y
            }
        }
        scope.drawIntoCanvas {
            it.nativeCanvas.drawVertices(android.graphics.Canvas.VertexMode.TRIANGLES, points.size, points, 0, null, 0, colors, 0, order, 0, order.size, Paint)
        }
    }

    private companion object {
        val Paint = android.graphics.Paint()
    }
}

private fun FadeInto(container: Color, height: Float) = Brush.verticalGradient(listOf(container, container.copy(alpha = 0f)), 0f, height * Fade)

@Composable
private fun <T> Prepared(vararg keys: Any, make: (Size, Float) -> T): Pair<State<T?>, Modifier> {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val unit = LocalDensity.current.density
    val measure = Modifier.onSizeChanged { size = it }
    if (!LocalLiveSky.current) return remember(size, *keys) { mutableStateOf(if (size == IntSize.Zero) null else make(size.toSize(), unit)) } to measure
    val made = produceState<T?>(null, size, *keys) {
        if (size != IntSize.Zero) value = withContext(Dispatchers.Default) { make(size.toSize(), unit) }
    }
    return made to measure
}

@Composable
fun GrassPicture(windKmh: Double, windFrom: Int, isDay: Boolean, moving: Boolean, modifier: Modifier) {
    var time by remember { mutableFloatStateOf(20f) }
    val container = MaterialTheme.colorScheme.surfaceContainer
    val darkness = LocalDarkness.current
    val toLeft = (windFrom + 180) % 360 in 181..359
    val direct = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    val light = (if (isDay) 1f else 0.34f) * (1f - 0.26f * darkness)
    val (grass, measure) = Prepared(light) { size, unit -> meadow(size, unit, light) }
    Spacer(
        modifier.then(measure).WhileSeen(moving && direct) { time += it }.drawWithCache {
            val back = Brush.verticalGradient(0f to Color(196, 210, 160).Lit(light), 0.55f to Color(134, 160, 92).Lit(light), 1f to Color(52, 78, 34).Lit(light))
            val still = if (direct) null else grass.value?.let { made -> Picture(size) { made.Draw(this, 20f, windKmh.toFloat(), toLeft) } }
            val fade = FadeInto(container, size.height)
            onDrawBehind {
                drawRect(back)
                if (still != null) drawImage(still) else if (direct) grass.value?.Draw(this, time, windKmh.toFloat(), toLeft)
                drawRect(fade, size = Size(size.width, size.height * Fade))
            }
        },
    )
}

private fun Picture(area: Size, draw: DrawScope.() -> Unit): ImageBitmap {
    val image = ImageBitmap(ceil(area.width).toInt().coerceAtLeast(1), ceil(area.height).toInt().coerceAtLeast(1))
    CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), area, draw)
    return image
}

private class pollenField(size: Size, unit: Float, light: Float) {
    val back = Picture(size) {
        drawRect(Brush.linearGradient(listOf(Color(226, 208, 138).Lit(light), Color(84, 98, 44).Lit(light)), Offset.Zero, Offset(size.width * 0.4f, size.height)))
        for (index in 0 until 13) {
            val color = if (index % 3 == 0) Color(255, 232, 160) else Color(196, 204, 112)
            Bokeh(Offset(Chance(index + 3f) * size.width, Chance(index * 5f + 1) * size.height), (12 + 22 * Chance(index * 9f)) * unit, color.Lit(light).copy(alpha = 0.32f), 0.82f)
        }
    }
    val grain = Picture(Size(12 * unit, 12 * unit)) { Bokeh(center, 6 * unit, Color(255, 238, 150).Lit(light).copy(alpha = 0.95f), 0.3f) }

    init {
        back.prepareToDraw()
        grain.prepareToDraw()
    }
}

private fun DrawScope.Bokeh(at: Offset, radius: Float, color: Color, firm: Float) =
    drawCircle(Brush.radialGradient(0f to color, firm to color, 1f to color.copy(alpha = 0f), center = at, radius = radius), radius, at)

@Composable
fun PollenPicture(level: Int, isDay: Boolean, moving: Boolean, modifier: Modifier) {
    var time by remember { mutableFloatStateOf(20f) }
    val container = MaterialTheme.colorScheme.surfaceContainer
    val darkness = LocalDarkness.current
    val light = (if (isDay) 1f else 0.36f) * (1f - 0.26f * darkness)
    val (field, measure) = Prepared(light) { size, unit -> pollenField(size, unit, light) }
    Spacer(
        modifier.then(measure).WhileSeen(moving && level > 0) { time += it }.drawWithCache {
            val unit = 1.dp.toPx()
            val fade = FadeInto(container, size.height)
            val wrapWidth = size.width + 20 * unit
            val wrapHeight = size.height + 8 * unit
            onDrawBehind {
                val made = field.value ?: return@onDrawBehind
                drawImage(made.back)
                for (index in 0 until level * 16) {
                    val near = 0.4f + Chance(index * 11.3f)
                    val x = (Chance(index * 2.7f) * size.width + time * 9 * unit * near) % wrapWidth - 10 * unit
                    val y = (Chance(index * 4.9f) * size.height + sin(time * 0.7f + index) * 7 * unit + time * 1.6f * unit * near).mod(wrapHeight) - 4 * unit
                    drawImage(made.grain, Offset(x - 6 * unit, y - 6 * unit), alpha = (0.45f + near * 0.4f).coerceAtMost(1f))
                }
                drawRect(fade, size = Size(size.width, size.height * Fade))
            }
        },
    )
}

private fun MoonShare(age: Double, south: Boolean) = ((if (south) 1 - age else age) * 100).roundToInt() / 100f

fun MoonShot(age: Double, south: Boolean) = skyShot(skyScene(-40f, -1f, true, MoonShare(age, south), 600f, SkyAir(skyCondition.Clear), 0f), horizon = 0.5f, moonRadius = MoonSize)

@Composable
fun MoonPicture(age: Double, south: Boolean, modifier: Modifier) {
    if (LocalLiveSky.current) return SkyPicture(MoonShot(age, south), modifier)
    val phase = MoonShare(age, south)
    Spacer(modifier.drawWithCache {
        val radius = MoonSize.dp.toPx()
        val center = Offset(size.width - MoonFromEnd.dp.toPx(), size.height - MoonFromBottom.dp.toPx())
        val c = cos(2 * PI * phase).toFloat()
        val right = phase < 0.5f
        val half = abs(c) * radius
        val lit = Path().apply {
            moveTo(center.x, center.y - radius)
            arcTo(Rect(center, radius), -90f, if (right) 180f else -180f, false)
            arcTo(Rect(center.x - half, center.y - radius, center.x + half, center.y + radius), 90f, if (right == (c > 0)) -180f else 180f, false)
            close()
        }
        onDrawBehind {
            drawCircle(Color(0xFF24262C), radius, center)
            drawPath(lit, Color(0xFFE9E4D8))
        }
    })
}
