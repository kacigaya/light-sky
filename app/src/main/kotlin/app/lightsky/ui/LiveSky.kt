package app.lightsky.ui

import androidx.compose.ui.unit.toSize
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.background
import android.content.IntentFilter
import android.content.Intent
import android.content.BroadcastReceiver
import androidx.compose.runtime.derivedStateOf
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.conflate
import androidx.compose.runtime.State
import androidx.compose.animation.core.Animatable
import kotlinx.coroutines.delay
import app.lightsky.domain.SunBesideText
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
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.viewinterop.AndroidView
import app.lightsky.domain.SkyColorAt
import app.lightsky.domain.SkyLimit
import app.lightsky.domain.SkyLook
import app.lightsky.domain.skyLook
import app.lightsky.domain.skyScene
import app.lightsky.ui.theme.LocalDarkness
import androidx.activity.compose.LocalActivity
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.key
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInParent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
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
    var textEnd by mutableFloatStateOf(1f)

    fun PlaceText(text: LayoutCoordinates, mirror: Boolean) {
        val width = text.parentLayoutCoordinates?.size?.width ?: 0
        textBottom = text.positionInParent().y + text.size.height
        textEnd = if (mirror || width == 0) 1f else (text.positionInParent().x + text.size.width) / width + 0.02f
    }
}

fun LazyListState.ScrollPastHero(heroHeight: Int): Float = (firstVisibleItemScrollOffset - (heroHeight - layoutInfo.viewportSize.height).coerceAtLeast(0)).coerceAtLeast(0).toFloat()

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
        skyBand((above + stage.textBottom + 2.dp.toPx()) / width.toPx(), (above + line) / width.toPx(), 1f - (above + line + 6.dp.toPx()) / height.toPx(), stage.textEnd)
    }
    var failed by remember { mutableStateOf(false) }
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(PageSettleMillis)
        settled = true
    }
    val live = LocalLiveSky.current && !failed
    val flows = rememberFlow(moving) && live
    Box(
        Modifier.fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true).height(height).graphicsLayer {
            val scrolled = if (list.firstVisibleItemIndex == 0) list.firstVisibleItemScrollOffset else stage.heroHeight
            val held = if (moving && list.firstVisibleItemIndex == 0) list.ScrollPastHero(stage.heroHeight) * (1f - SkyHold) else if (moving) stage.heroHeight * (1f - SkyHold) else 0f
            translationY = held - scrolled
            alpha = if (covered()) 0f else 1f
        },
    ) {
        key(flows) {
            var size by remember { mutableStateOf(IntSize.Zero) }
            var drawn by remember { mutableStateOf(false) }
            val appear = animateFloatAsState(if (drawn) 1f else 0f, MaterialTheme.motionScheme.slowEffectsSpec(), label = "sky")
            val pictures = remember { mutableStateOf<Pair<ImageBitmap?, ImageBitmap?>>(null to null) }
            val fade = remember { Animatable(1f) }
            if (live && !flows) {
                val resources = LocalResources.current
                val pageMoving = LocalPageMoving.current
                val stages = LocalPageStages.current
                val spec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
                val read by rememberUpdatedState { if (scrubbing() && !playing() || pageMoving() || size == IntSize.Zero || stages?.open == false) null else scene() to band }
                val kept by rememberUpdatedState(keep)
                LaunchedEffect(size) {
                    var last: Pair<skyScene, skyBand>? = null
                    snapshotFlow { read() }.filterNotNull().conflate().collect { wanted ->
                        if (last == wanted) return@collect
                        val place = wanted.second
                        val shot = skyShot(wanted.first, place.horizon, textBottom = place.textBottom, hoursTop = place.hoursTop, textEnd = place.textEnd)
                        val cached = "$shot $size"
                        val ready = PagePictures[cached]
                        if (ready == null) {
                            delay(if (playing()) 0L else if (pictures.value.second == null) FirstPictureMillis else PictureSettleMillis)
                            if (read() != wanted) return@collect
                        }
                        val image = ready ?: skyEngine.Picture(resources, shot, size.width / density.density, size.height / density.density, SkyPictureScale)?.asImageBitmap() ?: return@collect
                        PagePictures.put(cached, image)
                        last = wanted
                        val before = pictures.value.second ?: KeptFor(kept)
                        kept?.let { Kept = it to image }
                        if (before === image) {
                            pictures.value = null to image
                            fade.snapTo(1f)
                            return@collect
                        }
                        pictures.value = before to image
                        fade.snapTo(0f)
                        fade.animateTo(1f, spec)
                    }
                }
            }
            val backed by remember { derivedStateOf { appear.value < 1f && (fade.value < 1f || pictures.value.second == null) } }
            val (before, new) = pictures.value
            val old = before ?: if (new == null) KeptFor(keep) else null
            val early = rememberStill(scene, band, size, live && backed && old == null)
            Spacer(Modifier.fillMaxSize().onSizeChanged { size = it }.drawWithCache {
                val still = if (backed && old == null) FirstSky(live, early, scene, band) else null
                onDrawBehind {
                    if (backed) if (old != null) DrawPicture(old) else still?.invoke(this)
                    if (new != null) DrawPicture(new, fade.value)
                }
            })
            if (flows && settled) FlowingSky(scene, band, { covered() || list.isScrollInProgress }, scrubbing, lean, keep, appear, onDrawn = { drawn = true }, onFailed = { failed = true })
        }
    }
}

@Composable
fun rememberSkyBar(covered: Boolean, present: Boolean): Pair<Modifier, TopAppBarColors> {
    val scheme = MaterialTheme.colorScheme
    val header = animateFloatAsState(if (covered || !present) 1f else 0f, MaterialTheme.motionScheme.fastEffectsSpec(), label = "header")
    val overSky by remember(present) { derivedStateOf { present && header.value < 0.5f } }
    val ink = if (overSky) Color.White else scheme.onSurface
    val quiet = if (overSky) Color.White else scheme.onSurfaceVariant
    val view = LocalView.current
    val window = LocalActivity.current?.window
    val dark = LocalDarkness.current > 0.5f
    val shown = overSky && LocalBottomBarSpace.current > 0.dp
    DisposableEffect(view, shown, dark) {
        val bars = window?.let { WindowCompat.getInsetsController(it, view) }
        if (shown) {
            SkiesShown++
            bars?.isAppearanceLightStatusBars = false
        }
        onDispose {
            if (shown && --SkiesShown == 0) bars?.isAppearanceLightStatusBars = !dark
        }
    }
    return Modifier.drawBehind { drawRect(scheme.surface, alpha = header.value) } to
        TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, navigationIconContentColor = ink, titleContentColor = ink, subtitleContentColor = quiet, actionIconContentColor = quiet)
}

private var SkiesShown = 0

@Composable
fun StatusStrip() {
    if (LocalBottomBarSpace.current > 0.dp) return
    Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(MaterialTheme.colorScheme.surface))
}

@Composable
fun rememberActive() = LocalLifecycleOwner.current.lifecycle.currentStateAsState().value == Lifecycle.State.RESUMED && !LocalPowerSave.current

@Composable
fun rememberFlow(moving: Boolean): Boolean {
    val context = LocalContext.current
    val live = LocalLiveSky.current
    remember(context) { live && skyPace.Load(context) }
    LaunchedEffect(skyPace.weak) { if (live && skyPace.weak) skyPace.Save(context) }
    return moving && !skyPace.weak && !LocalPowerSave.current
}

val LocalPowerSave = staticCompositionLocalOf { false }

@Composable
fun rememberPowerSave(): Boolean {
    val context = LocalContext.current
    var saving by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        val power = context.getSystemService(PowerManager::class.java)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                saving = power?.isPowerSaveMode == true
            }
        }
        saving = power?.isPowerSaveMode == true
        ContextCompat.registerReceiver(context, receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(receiver) }
    }
    return saving
}

private const val PageSettleMillis = 420L
private const val PictureSettleMillis = 350L
private const val FirstPictureMillis = 700L
private const val SkyPictureScale = 0.9f
private const val PagePictureCount = 3

private var Kept by mutableStateOf<Pair<Any, ImageBitmap>?>(null)

private fun KeptFor(keep: Any?) = Kept?.takeIf { it.first == keep }?.second

private val PagePictures = LruCache<String, ImageBitmap>(PagePictureCount)

private fun DrawScope.DrawPicture(image: ImageBitmap, alpha: Float = 1f) =
    drawImage(image, dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), alpha = alpha, filterQuality = FilterQuality.Medium)

@Composable
private fun rememberStill(scene: () -> skyScene, band: skyBand, size: IntSize, needed: Boolean): ImageBitmap? {
    val read by rememberUpdatedState(scene)
    return produceState<ImageBitmap?>(null, size, needed, band) {
        if (!needed || size == IntSize.Zero) value = null
        else snapshotFlow { read() }.conflate().collect { value = withContext(Dispatchers.Default) { StillImage(SkyLook(it), band, size.toSize()) } }
    }.value
}

private fun CacheDrawScope.FirstSky(live: Boolean, image: ImageBitmap?, scene: () -> skyScene, band: skyBand): DrawScope.() -> Unit = when {
    image != null -> ({ DrawPicture(image) })
    live -> SkyGradient(SkyLook(scene()), band, size, limited = true).let { sky -> { drawRect(sky) } }
    else -> StillSky(SkyLook(scene()), band)
}

@Composable
private fun FlowingSky(
    scene: () -> skyScene,
    band: skyBand,
    paused: () -> Boolean,
    scrubbing: () -> Boolean,
    lean: () -> Offset,
    keep: Any?,
    appear: State<Float>,
    onDrawn: () -> Unit,
    onFailed: () -> Unit,
) {
    val resources = LocalResources.current
    val density = LocalDensity.current.density
    val active = rememberActive()
    val place by rememberUpdatedState(keep)
    val painter = remember { skyEngine.skyPainter(resources, onKeep = { image -> place?.let { Kept = it to image.asImageBitmap() } }, onFailed) }
    val input by rememberUpdatedState {
        val pose = lean()
        skyInput(scene(), band, paused() || !active, scrubbing(), pose.x, pose.y)
    }
    LaunchedEffect(painter) { snapshotFlow { input() }.collect { painter.Set(it) } }
    AndroidView(
        factory = { context -> SkyTexture(context, painter, density, onDrawn) },
        modifier = Modifier.fillMaxSize().graphicsLayer { alpha = appear.value },
    )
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

fun StillSkyColor(look: skyLook, band: skyBand, y: Float, ratio: Float, limited: Boolean = true): Color {
    val horizon = 1f - band.horizon
    val height = (horizon * ratio - y).coerceAtLeast(0f)
    val limit = if (limited) SkyLimit(y, band.textBottom, band.hoursTop) else 1f
    return SkyColorAt(look, height, limit).let { Color(it[0], it[1], it[2], 1f, ColorSpaces.LinearSrgb).convert(ColorSpaces.Srgb) }
}

private const val StillSkyScale = 0.33f

private fun CacheDrawScope.StillSky(look: skyLook, band: skyBand, limited: Boolean = true): DrawScope.() -> Unit {
    val image = StillImage(look, band, size, limited)
    return { DrawPicture(image) }
}

private fun StillImage(look: skyLook, band: skyBand, size: Size, limited: Boolean = true): ImageBitmap {
    val width = (size.width * StillSkyScale).roundToInt().coerceAtLeast(1)
    val height = (size.height * StillSkyScale).roundToInt().coerceAtLeast(1)
    return Picture(Size(width.toFloat(), height.toFloat())) { DrawStillSky(look, band, limited) }.also { it.prepareToDraw() }
}

private fun SkyGradient(look: skyLook, band: skyBand, size: Size, limited: Boolean): Brush {
    val ratio = size.height / size.width.coerceAtLeast(1f)
    val stops = Array(SkyStops + 1) { index ->
        val share = index / SkyStops.toFloat()
        share to StillSkyColor(look, band, share * ratio, ratio, limited)
    }
    return Brush.verticalGradient(*stops)
}

private fun DrawScope.DrawStillSky(look: skyLook, band: skyBand, limited: Boolean) {
    val ratio = size.height / size.width.coerceAtLeast(1f)
    val horizon = (1f - band.horizon) * size.height
    val ground = StillSkyColor(look, band, ratio, ratio, limited)
    val glow = Brush.radialGradient(
        listOf(Color.White.copy(alpha = 0.5f * (1f - look.air.cover)), Color.Transparent),
        Offset(size.width * (0.5f + if (limited) SunBesideText(look, horizon / size.width, band.textBottom) else look.sunX), horizon - look.sunY * size.width),
        size.width * 0.16f,
    )
    drawRect(SkyGradient(look, band, size, limited))
    if (look.moon == 0f && look.night < 1f && look.air.cover < 0.8f && (!limited || horizon / size.width - look.sunY > band.textBottom)) drawRect(glow)
    repeat(4) { layer ->
        val lift = size.width * 0.05f * look.relief
        val hill = Path().apply {
            moveTo(0f, size.height)
            for (step in 0..HillSteps) {
                val x = step / HillSteps.toFloat()
                val wave = sin(x * (4f + layer * 1.7f) + look.seed + layer * 2.1f) * 0.6f + sin(x * (9f + layer * 2.3f) + look.seed * 1.7f) * 0.4f
                lineTo(x * size.width, horizon + (layer - 0.5f) * size.width * 0.06f + wave * lift)
            }
            lineTo(size.width, size.height)
            close()
        }
        drawPath(hill, ground, alpha = 0.35f)
        drawPath(hill, Color.Black.copy(alpha = 0.16f))
    }
}

private const val HillSteps = 48

private val Pictures = object : LruCache<String, ImageBitmap>(24 * 1024 * 1024) {
    override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
}

private const val SizeStep = 4

private fun PictureSize(widthDp: Float, heightDp: Float) = IntSize((widthDp / SizeStep).roundToInt() * SizeStep, (heightDp / SizeStep).roundToInt() * SizeStep)

private fun PictureKey(shot: skyShot, size: IntSize) = "$shot ${size.width}x${size.height}"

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
            val ready = image ?: Pictures[PictureKey(shot, PictureSize(this.size.width / density, this.size.height / density))]
            val look = if (known || image == null && ready != null) null else SkyLook(shot.scene)
            val still = if (look == null) null else if (shot.moonRadius > 0f) PlainMoon(shot.scene.moonAge) else StillSky(look, skyBand(shot.textBottom ?: 3f, 4f, shot.horizon), limited = shot.textBottom != null)
            val fade = if (fadeTop > 0f) Brush.verticalGradient(listOf(container, container.copy(alpha = 0f)), 0f, this.size.height * fadeTop) else null
            onDrawBehind {
                val share = if (look == null) 1f else appear.value
                if (ready == null || share < 1f) still?.invoke(this)
                ready?.let { DrawPicture(it, share) }
                if (dims && darkness > 0f) drawRect(Color.Black, alpha = 0.26f * darkness)
                fade?.let { drawRect(it, size = Size(this.size.width, this.size.height * fadeTop)) }
            }
        },
    )
}
