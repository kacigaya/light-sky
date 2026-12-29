package app.lightsky.ui

import kotlinx.coroutines.delay
import app.lightsky.domain.SunBesideText
import androidx.compose.ui.graphics.drawscope.clipRect
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import android.content.res.Resources
import androidx.core.view.WindowCompat
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.Stable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import android.content.ContextWrapper
import android.app.Activity
import android.content.Context
import android.graphics.SurfaceTexture
import android.os.PowerManager
import android.util.LruCache
import android.view.TextureView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.lightsky.domain.SkyColorAt
import app.lightsky.domain.SkyLimit
import app.lightsky.domain.SkyLook
import app.lightsky.domain.skyLook
import app.lightsky.domain.skyScene
import app.lightsky.ui.theme.LocalDarkness
import kotlin.math.roundToInt
import kotlin.math.sin

val LocalLiveSky = staticCompositionLocalOf { false }
val LocalPageMoving = staticCompositionLocalOf { { false } }

private const val SkyStops = 16
private const val SkyHold = 0.3f
val HeroTop = 8.dp

@Stable
class skyStage {
    var textBottom by mutableFloatStateOf(0f)
    var hoursTop by mutableFloatStateOf(0f)
    var heroHeight by mutableIntStateOf(0)
}

@Composable
fun SkyBackdrop(
    scene: () -> skyScene,
    stage: skyStage,
    list: LazyListState,
    top: Dp,
    width: Dp,
    spacing: Dp,
    moving: Boolean,
    covered: () -> Boolean,
    scrubbing: () -> Boolean = { false },
    playing: () -> Boolean = { false },
    lean: () -> Offset = { Offset.Zero },
    keep: Any? = null,
) {
    if (stage.heroHeight == 0) return
    val density = LocalDensity.current
    val height = with(density) { top + HeroTop + stage.heroHeight.toDp() + spacing - SheetLead + SheetRadius + SheetStretch }
    val band = with(density) {
        val above = (top + HeroTop).toPx()
        val line = if (stage.hoursTop > 0f) stage.hoursTop else stage.heroHeight.toFloat()
        skyBand((above + stage.textBottom + 2.dp.toPx()) / width.toPx(), (above + line) / width.toPx(), 1f - (above + line + 6.dp.toPx()) / height.toPx())
    }
    LiveSky(
        scene = scene,
        band = { band },
        moving = moving,
        modifier = Modifier.fillMaxWidth().height(height).graphicsLayer {
            translationY = -(if (list.firstVisibleItemIndex == 0) list.firstVisibleItemScrollOffset else stage.heroHeight) * if (moving) SkyHold else 1f
            alpha = if (covered()) 0f else 1f
        },
        paused = { covered() || list.isScrollInProgress },
        scrubbing = scrubbing,
        playing = playing,
        lean = lean,
        keep = keep,
    )
}

@Composable
fun LightStatusIcons(on: Boolean) {
    val view = LocalView.current
    val dark = LocalDarkness.current > 0.5f
    DisposableEffect(view, on, dark) {
        val window = view.context.FindActivity()?.window
        val bars = window?.let { WindowCompat.getInsetsController(it, view) }
        if (on) bars?.isAppearanceLightStatusBars = false
        onDispose { if (on) bars?.isAppearanceLightStatusBars = !dark }
    }
}

private tailrec fun Context.FindActivity(): Activity? = this as? Activity ?: (this as? ContextWrapper)?.baseContext?.FindActivity()

@Composable
fun rememberActive(): Boolean {
    val context = LocalContext.current
    var active by remember { mutableStateOf(false) }
    LifecycleResumeEffect(context) {
        active = context.getSystemService(PowerManager::class.java)?.isPowerSaveMode != true
        onPauseOrDispose { active = false }
    }
    return active
}

private const val PageSettleMillis = 420L

private class keptSky(val key: Any, val image: ImageBitmap)

@Volatile private var Kept: keptSky? = null

@Composable
fun LiveSky(
    scene: () -> skyScene,
    band: () -> skyBand,
    moving: Boolean,
    modifier: Modifier = Modifier,
    paused: () -> Boolean = { false },
    scrubbing: () -> Boolean = { false },
    playing: () -> Boolean = { false },
    lean: () -> Offset = { Offset.Zero },
    keep: Any? = null,
) {
    var failed by remember { mutableStateOf(false) }
    var drawn by remember { mutableStateOf(false) }
    val active = rememberActive()
    val live = LocalLiveSky.current && !failed
    Box(modifier) {
        val appear = animateFloatAsState(if (drawn && live) 1f else 0f, MaterialTheme.motionScheme.slowEffectsSpec(), label = "sky")
        Spacer(Modifier.fillMaxSize().drawWithCache {
            val kept = Kept?.takeIf { keep != null && it.key == keep }?.image
            val still = if (appear.value < 1f && kept == null) StillSky(SkyLook(scene()), band()) else null
            onDrawBehind {
                if (appear.value >= 1f) return@onDrawBehind
                if (kept != null) drawImage(kept, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.Medium)
                else still?.invoke(this)
            }
        })
        var settled by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            delay(PageSettleMillis)
            settled = true
        }
        if (live && settled) {
            val resources = LocalResources.current
            val painter = remember { skyEngine.skyPainter(resources, onKeep = { image -> if (keep != null) Kept = keptSky(keep, image.asImageBitmap()) }) { failed = true } }
            val density = LocalDensity.current.density
            val input by rememberUpdatedState {
                val pose = if (moving) lean() else Offset.Zero
                skyInput(scene(), band(), moving && active, paused(), scrubbing(), playing(), pose.x, pose.y)
            }
            LaunchedEffect(painter) { snapshotFlow { input() }.collect { painter.Set(it) } }
            AndroidView(
                factory = { context -> SkyTexture(context, painter, density) { drawn = true } },
                modifier = Modifier.fillMaxSize().graphicsLayer { alpha = appear.value },
            )
        }
    }
}

private fun SkyTexture(context: Context, painter: skyEngine.skyPainter, density: Float, onDrawn: () -> Unit) = TextureView(context).apply {
    isOpaque = false
    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
        private var told = false

        override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) = painter.Attach(surface, width / density, height / density)

        override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = painter.Resize(width / density, height / density)

        override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
            painter.Detach(surface)
            return false
        }

        override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {
            if (told) return
            told = true
            onDrawn()
        }
    }
}

private fun FloatArray.ToColor() = Color(this[0], this[1], this[2], 1f, ColorSpaces.LinearSrgb).convert(ColorSpaces.Srgb)

fun StillSkyColor(look: skyLook, band: skyBand, y: Float, ratio: Float, limited: Boolean = true): Color {
    val horizon = 1f - band.horizon
    val height = (horizon * ratio - y).coerceAtLeast(0f)
    val limit = if (limited) SkyLimit(y, band.textBottom, band.hoursTop) else 1f
    return SkyColorAt(look, height, limit).ToColor()
}

private fun CacheDrawScope.StillSky(look: skyLook, band: skyBand, limited: Boolean = true): DrawScope.() -> Unit {
    val ratio = size.height / size.width.coerceAtLeast(1f)
    val stops = Array(SkyStops + 1) { index ->
        val share = index / SkyStops.toFloat()
        share to StillSkyColor(look, band, share * ratio, ratio, limited)
    }
    val sky = Brush.verticalGradient(*stops)
    val horizon = (1f - band.horizon) * size.height
    val ground = StillSkyColor(look, band, ratio, ratio, limited)
    val hills = List(4) { layer ->
        val lift = size.width * 0.05f * look.relief
        Path().apply {
            moveTo(0f, size.height)
            for (step in 0..HillSteps) {
                val x = step / HillSteps.toFloat()
                val wave = sin(x * (4f + layer * 1.7f) + look.seed + layer * 2.1f) * 0.6f + sin(x * (9f + layer * 2.3f) + look.seed * 1.7f) * 0.4f
                lineTo(x * size.width, horizon + (layer - 0.5f) * size.width * 0.06f + wave * lift)
            }
            lineTo(size.width, size.height)
            close()
        } to Color.Black.copy(alpha = 0.16f)
    }
    val glow = if (look.moon == 0f && look.night < 1f && look.air.cover < 0.8f) Brush.radialGradient(
        listOf(Color.White.copy(alpha = 0.5f * (1f - look.air.cover)), Color.Transparent),
        Offset(size.width * (0.5f + if (limited) SunBesideText(look, horizon / size.width, band.textBottom) else look.sunX), horizon - look.sunY * size.width),
        size.width * 0.16f,
    ) else null
    val showGlow = glow != null && (!limited || horizon / size.width - look.sunY > band.textBottom)
    return {
        drawRect(sky)
        if (showGlow) drawRect(glow!!)
        clipRect {
            hills.forEach { (path, shade) ->
                drawPath(path, ground, alpha = 0.35f)
                drawPath(path, shade)
            }
        }
    }
}

private const val HillSteps = 48

private val Pictures = object : LruCache<String, ImageBitmap>(24 * 1024 * 1024) {
    override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
}

private const val SizeStep = 4

private class pictureSize(val width: Int, val height: Int)

private fun PictureSize(widthDp: Float, heightDp: Float) = pictureSize((widthDp / SizeStep).roundToInt() * SizeStep, (heightDp / SizeStep).roundToInt() * SizeStep)

private fun PictureKey(shot: skyShot, size: pictureSize) = "$shot ${size.width}x${size.height}"

suspend fun LoadPicture(resources: Resources, shot: skyShot, widthDp: Float, heightDp: Float): ImageBitmap? {
    val size = PictureSize(widthDp, heightDp)
    if (size.width <= 0 || size.height <= 0) return null
    val key = PictureKey(shot, size)
    Pictures[key]?.let { return it }
    val image = skyEngine.Picture(resources, shot, size.width.toFloat(), size.height.toFloat())?.asImageBitmap() ?: return null
    withContext(Dispatchers.Default) { image.prepareToDraw() }
    Pictures.put(key, image)
    return image
}

@Composable
fun SkyPicture(shot: skyShot, modifier: Modifier = Modifier, fadeTop: Float = 0f, container: Color = Color.Transparent, dims: Boolean = false) {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val resources = LocalResources.current
    val density = LocalDensity.current.density
    val live = LocalLiveSky.current
    val pageMoving = LocalPageMoving.current
    val key = PictureKey(shot, PictureSize(size.width / density, size.height / density))
    val known = remember(key) { Pictures[key] != null }
    val image by produceState(Pictures[key], key, live) {
        value = Pictures[key]
        if (value == null && live && size != IntSize.Zero) {
            snapshotFlow { pageMoving() }.first { !it }
            value = LoadPicture(resources, shot, size.width / density, size.height / density)
        }
    }
    val darkness = LocalDarkness.current
    val appear = animateFloatAsState(if (image != null) 1f else 0f, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "picture")
    Spacer(
        modifier.onSizeChanged { size = it }.drawWithCache {
            val look = if (known) null else SkyLook(shot.scene)
            val still = if (look == null || shot.moonRadius > 0f) null else StillSky(look, skyBand(shot.textBottom ?: 3f, 4f, shot.horizon), limited = shot.textBottom != null)
            val fade = if (fadeTop > 0f) Brush.verticalGradient(listOf(container, container.copy(alpha = 0f)), 0f, this.size.height * fadeTop) else null
            onDrawBehind {
                val share = if (known) 1f else appear.value
                if (image == null || share < 1f) still?.invoke(this)
                image?.let { drawImage(it, dstOffset = IntOffset.Zero, dstSize = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt()), alpha = share, filterQuality = FilterQuality.Medium) }
                if (dims && darkness > 0f) drawRect(Color.Black, alpha = 0.26f * darkness)
                fade?.let { drawRect(it, size = Size(this.size.width, this.size.height * fadeTop)) }
            }
        },
    )
}
