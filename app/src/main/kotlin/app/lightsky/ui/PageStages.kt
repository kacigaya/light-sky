package app.lightsky.ui

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyListDefaults
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

private const val FrameShare = 2
private val PreparedAhead = LazyLayoutCacheWindow(aheadFraction = 1f, behindFraction = 0.5f)

internal class pageTurn(val share: Int, ready: Boolean) {
    var ready by mutableStateOf(ready)
}

@Stable
class pageStages {
    private val waiting = ArrayDeque<pageTurn>()
    var open by mutableStateOf(false)
        private set

    internal fun Join(share: Int) = pageTurn(share, open).also { if (!open) waiting += it }

    private fun Next(): Boolean {
        var used = 0
        while (waiting.isNotEmpty() && (used == 0 || used + waiting.first().share <= FrameShare)) {
            val turn = waiting.removeFirst()
            turn.ready = true
            used += turn.share
        }
        return used > 0
    }

    internal suspend fun Open() {
        while (withFrameNanos { Next() }) Unit
        open = true
    }
}

val LocalPageStages = staticCompositionLocalOf<pageStages?> { null }

@Composable
fun rememberPageStages(key: Any? = null): pageStages {
    val stages = remember(key) { pageStages() }
    LaunchedEffect(stages) { stages.Open() }
    return stages
}

@Composable
fun Later(guess: Dp, modifier: Modifier = Modifier, light: Boolean = false, content: @Composable () -> Unit) {
    val stages = LocalPageStages.current
    val turn = remember(stages) { stages?.Join(if (light) 1 else FrameShare) }
    var width by rememberSaveable { mutableIntStateOf(0) }
    var height by rememberSaveable { mutableIntStateOf(0) }
    if (turn == null || turn.ready) Box(
        modifier.onSizeChanged {
            width = it.width
            height = it.height
        },
    ) { content() }
    else if (height == 0) Spacer(modifier.fillMaxWidth().height(guess))
    else with(LocalDensity.current) { Spacer(modifier.size(width.toDp(), height.toDp())) }
}

@Composable
fun PreparedItems(list: LazyListState): LazyLayoutCacheWindow = if (LocalPageStages.current?.open == true) PreparedAhead else LazyListDefaults.cacheWindow(list)
