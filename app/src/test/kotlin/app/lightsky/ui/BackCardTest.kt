package app.lightsky.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.width
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import app.lightsky.ui.theme.LightSkyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rGB-w412dp-h915dp-xhdpi")
class backCardTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val input = DirectNavigationEventInput()
    private lateinit var backStack: NavBackStack<NavKey>

    @Before
    fun SetUp() {
        compose.runOnUiThread { compose.activity.navigationEventDispatcher.addInput(input) }
        compose.setContent {
            LightSkyTheme(darkTheme = false, dynamicColor = false) {
                backStack = rememberNavBackStack(homeKey, settingsKey)
                val backCard = rememberBackCard { backStack.size }
                val pageCard = remember(backCard) { NavEntryDecorator<NavKey> { entry -> BackCardPage(backCard) { entry.Content() } } }
                NavDisplay(
                    backStack = backStack,
                    onBack = { backStack.removeLastOrNull() },
                    entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), pageCard),
                    predictivePopTransitionSpec = { BackCardTransform },
                    entryProvider = entryProvider {
                        entry<homeKey> { Box(Modifier.fillMaxSize().testTag("home")) { Text("Home") } }
                        entry<settingsKey> { Box(Modifier.fillMaxSize().testTag("settings")) { Text("Settings") } }
                    },
                )
            }
        }
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { input.backStarted(NavigationEvent(touchY = 400f, swipeEdge = NavigationEvent.EDGE_LEFT)) }
        compose.runOnUiThread { input.backProgressed(NavigationEvent(touchY = 500f, progress = 0.5f, swipeEdge = NavigationEvent.EDGE_LEFT)) }
        compose.mainClock.advanceTimeBy(100)
        assertTrue(Width("settings") < RootWidth() * 0.95f)
        assertTrue(Width("home") < RootWidth() * 0.95f)
    }

    @Test
    fun CommitPopsAndKeepsOldPageDuringSettle() {
        compose.runOnUiThread { input.backCompleted() }
        compose.mainClock.advanceTimeBy(200)
        assertEquals(listOf<NavKey>(homeKey), backStack.toList())
        compose.onNodeWithTag("settings").assertExists()
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithTag("settings").assertDoesNotExist()
        assertEquals(RootWidth(), Width("home"), 0.5f)
    }

    @Test
    fun CancelReturnsBothPages() {
        compose.runOnUiThread { input.backCancelled() }
        compose.mainClock.advanceTimeBy(1000)
        assertEquals(listOf(homeKey, settingsKey), backStack.toList())
        assertEquals(RootWidth(), Width("settings"), 0.5f)
        compose.onNodeWithTag("home").assertDoesNotExist()
    }

    private fun Width(tag: String) = compose.onNodeWithTag(tag).getBoundsInRoot().width.value

    private fun RootWidth() = compose.onRoot().getBoundsInRoot().width.value
}
