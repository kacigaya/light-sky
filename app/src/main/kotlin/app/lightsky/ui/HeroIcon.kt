package app.lightsky.ui

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import app.lightsky.domain.skyCondition
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class heroPart(
    val motion: String,
    val tint: Int,
    val ink: String,
    val tone: String? = null,
    val halo: String? = null,
    val originX: Float = 0f,
    val originY: Float = 0f,
    val delay: Float = 0f,
)

data class heroMotion(
    val dx: Float = 0f,
    val dy: Float = 0f,
    val degrees: Float = 0f,
    val scale: Float = 1f,
    val alpha: Float = 1f,
    val tone: Float = HeroTone,
)

private const val HeroCanvas = 120f
private const val HeroTone = 0.35f
private const val ClockSeconds = 3600

private class heroPaths(val ink: Path, val tone: Path?, val halo: Path?)

fun HeroName(condition: skyCondition, isDay: Boolean): String = when (condition) {
    skyCondition.Clear -> if (isDay) "sun" else "moon"
    skyCondition.PartlyCloudy -> if (isDay) "sun_cloud" else "moon_cloud"
    skyCondition.Cloudy -> "cloud"
    skyCondition.Fog -> "fog"
    skyCondition.Drizzle -> "drizzle"
    skyCondition.Rain -> "rain"
    skyCondition.HeavyRain -> "heavy_rain"
    skyCondition.Snow -> "snow"
    skyCondition.Sleet -> "sleet"
    skyCondition.Storm -> "storm"
}

fun HeroMotion(motion: String, delay: Float, seconds: Float): heroMotion {
    if (seconds == 0f) return heroMotion()
    val time = seconds - delay
    val cycle = { period: Float -> (time % period + period) % period / period }
    val wave = { period: Float -> sin(2 * PI * time / period).toFloat() }
    val fade = { progress: Float -> minOf(1f, progress / 0.25f, (1f - progress) / 0.3f).coerceAtLeast(0f) }
    return when (motion) {
        "spin" -> heroMotion(degrees = 360f * cycle(40f))
        "turn" -> heroMotion(degrees = 360f * cycle(30f))
        "rock" -> heroMotion(degrees = 5f * wave(14f))
        "drift" -> heroMotion(dx = 3f * wave(12f))
        "drift2" -> heroMotion(dx = -3f * wave(16f))
        "slide" -> heroMotion(dx = 3f * wave(10f))
        "slide2" -> heroMotion(dx = -3f * wave(14f))
        "fall", "fall fast" -> cycle(if (motion == "fall") 1.4f else 0.9f).let { heroMotion(dx = 3f - 6f * it, dy = -8f + 17f * it, alpha = fade(it)) }
        "drop" -> cycle(1.8f).let { heroMotion(dy = -6f + 14f * it, alpha = fade(it)) }
        "twinkle" -> ((1f - cos(2 * PI * cycle(3f)).toFloat()) / 2f).let { heroMotion(scale = 1f - 0.4f * it, alpha = 1f - 0.75f * it) }
        "bolt" -> heroMotion(tone = if (cycle(4f) in 0.86f..0.92f) 1f else HeroTone)
        else -> heroMotion()
    }
}

private fun Parse(data: String): Path = PathParser().parsePathString(data).toPath().apply { fillType = PathFillType.EvenOdd }

@Composable
fun rememberMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }
}

@Composable
fun HeroIcon(condition: skyCondition, isDay: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val parts = HeroIcons.getValue(HeroName(condition, isDay))
    val paths = remember(parts) { parts.map { heroPaths(Parse(it.ink), it.tone?.let(::Parse), it.halo?.let(::Parse)) } }
    val moving = rememberMotion()
    val clock = if (moving) {
        rememberInfiniteTransition(label = "hero").animateFloat(
            0f,
            ClockSeconds.toFloat(),
            infiniteRepeatable(tween(ClockSeconds * 1000, easing = LinearEasing)),
            label = "clock",
        )
    } else {
        null
    }
    val tints = remember(scheme.onSurfaceVariant, scheme.tertiary, scheme.primary) { listOf(scheme.onSurfaceVariant, scheme.tertiary, scheme.primary) }
    val ground = scheme.surface
    Canvas(modifier) {
        val seconds = clock?.value ?: 0f
        scale(size.minDimension / HeroCanvas, pivot = Offset.Zero) {
            parts.forEachIndexed { index, part ->
                val motion = HeroMotion(part.motion, part.delay, seconds)
                val origin = Offset(part.originX, part.originY)
                translate(motion.dx, motion.dy) {
                    rotate(motion.degrees, origin) {
                        scale(motion.scale, origin) {
                            paths[index].halo?.let { drawPath(it, ground, alpha = motion.alpha) }
                            paths[index].tone?.let { drawPath(it, tints[part.tint], alpha = motion.tone * motion.alpha) }
                            drawPath(paths[index].ink, tints[part.tint], alpha = motion.alpha)
                        }
                    }
                }
            }
        }
    }
}
