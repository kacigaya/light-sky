package app.lightsky.ui

import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.runtime.DisposableEffect
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.navigation3.ui.LocalNavAnimatedContentScope

const val RecedeScale = 0.92f
val RecedeCorner = 28.dp
private val RowCorner = 20.dp
private const val RowFade = 0.25f

@Stable
class dayMorph {
    internal var page: LayoutCoordinates? = null
    internal val rows = mutableMapOf<Any, LayoutCoordinates>()
    private var places = emptyMap<Any, Rect>()
    internal var bounds by mutableStateOf<Rect?>(null)

    fun Open(row: Any) {
        val page = page?.takeIf { it.isAttached } ?: return
        rows.values.removeAll { !it.isAttached }
        places = rows.mapValues { page.localBoundingBoxOf(it.value, clipBounds = false) }
        bounds = places[row]
    }

    fun Close(row: Any) {
        bounds = places[row]
    }
}

val LocalDayMorph = staticCompositionLocalOf<dayMorph?> { null }

fun Modifier.DayOrigin(morph: dayMorph?, row: Any): Modifier =
    if (morph == null) this else onGloballyPositioned { morph.rows[row] = it }

private class cardShape(val height: Float, val corner: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(RoundRect(0f, 0f, size.width, height, CornerRadius(corner)))
}

@Composable
fun DayMorphPage(morph: dayMorph, day: Boolean, content: @Composable () -> Unit) {
    val transition = LocalNavAnimatedContentScope.current.transition
    val moving = transition.currentState != transition.targetState
    LaunchedEffect(moving) { if (!moving) morph.bounds = null }
    DisposableEffect(moving) {
        if (moving) skyPace.pagesMoving.incrementAndGet()
        onDispose { if (moving) skyPace.pagesMoving.decrementAndGet() }
    }
    val from = morph.bounds
    val shown = if (from == null) null else {
        transition.animateFloat({ tween(SETTLE_MILLIS, easing = SettleEasing) }, label = "day") { if (it == EnterExitState.Visible) 1f else 0f }
    }
    val background = MaterialTheme.colorScheme.background
    val scrim = MaterialTheme.colorScheme.scrim
    Box(
        Modifier.fillMaxSize()
            .drawWithContent {
                drawContent()
                if (shown != null && !day) drawRect(scrim, alpha = SCRIM_ALPHA * (1f - shown.value))
            }
            .graphicsLayer {
                if (from == null || shown == null) return@graphicsLayer
                val open = shown.value
                clip = true
                compositingStrategy = CompositingStrategy.Offscreen
                if (day) {
                    val start = from.width / size.width
                    val scale = lerp(start, 1f, open)
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = scale
                    scaleY = scale
                    translationX = lerp(from.left, 0f, open)
                    translationY = lerp(from.top, 0f, open)
                    alpha = (open / RowFade).coerceAtMost(1f)
                    shape = cardShape(lerp(from.height / start, size.height, open), lerp(RowCorner.toPx() / start, 0f, open))
                } else {
                    scaleX = lerp(RecedeScale, 1f, open)
                    scaleY = scaleX
                    shape = RoundedCornerShape(RecedeCorner.toPx() * (1f - open))
                }
            }
            .drawBehind { if (shown != null) drawRect(background) },
    ) { content() }
}
