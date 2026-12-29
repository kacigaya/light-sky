package app.lightsky.ui

import androidx.compose.ui.platform.LocalInspectionMode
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

private val PreparedAhead = LazyLayoutCacheWindow(aheadFraction = 1f)

internal class pageTurn(ready: Boolean) {
    var ready by mutableStateOf(ready)
}

@Stable
class pageStages(complete: Boolean = false) {
    private val waiting = ArrayDeque<pageTurn>()
    var started by mutableStateOf(complete)
        private set
    var open by mutableStateOf(complete)
        private set

    internal fun Join() = pageTurn(open).also { if (!open) waiting += it }

    internal suspend fun Open() {
        if (open) return
        withFrameNanos { started = true }
        while (!open) withFrameNanos { waiting.removeFirstOrNull()?.let { it.ready = true } ?: run { open = true } }
    }
}

val LocalPageStages = staticCompositionLocalOf<pageStages?> { null }

@Composable
fun rememberPageStages(key: Any? = null): pageStages {
    val still = LocalInspectionMode.current
    val stages = remember(key) { pageStages(complete = still) }
    LaunchedEffect(stages) { stages.Open() }
    return stages
}

@Composable
fun Later(guess: Dp, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val stages = LocalPageStages.current
    val turn = remember(stages) { stages?.Join() }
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
