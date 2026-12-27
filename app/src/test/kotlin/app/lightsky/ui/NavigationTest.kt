package app.lightsky.ui

import org.junit.Assert.assertFalse
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.geometry.Offset
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import app.lightsky.ui.theme.LightSkyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rGB-w412dp-h915dp-xxhdpi")
class navigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val tabs = listOf("Now" to homeKey, "Radar" to radarKey, "Alerts" to alertsKey)
    private val isTab = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    private fun Show(): NavBackStack<NavKey> {
        lateinit var backStack: NavBackStack<NavKey>
        compose.setContent {
            LightSkyTheme(darkTheme = false, dynamicColor = false) {
                backStack = rememberNavBackStack(homeKey)
                HomeScreen(SampleState, onSearch = {}, onSettings = {}, onRefresh = {}, onOpenDay = {}, onAllowLocation = {}, radarMap = { _, _, _, modifier -> Box(modifier) }, backStack = backStack) {
                    entry<settingsKey> { SettingsScreen(SampleSettings, onChange = {}, onBack = {}, onAbout = {}) }
                }
            }
        }
        return backStack
    }

    private fun Tab(label: String) = compose.onNode(isTab and hasContentDescription(label))

    @Test
    fun SelectingEachTabKeepsHomeBelowIt() {
        val backStack = Show()
        for ((label, key) in tabs + tabs.reversed()) {
            Tab(label).performClick()
            compose.waitForIdle()
            Tab(label).assertIsSelected()
            tabs.filter { it.first != label }.forEach { Tab(it.first).assertIsNotSelected() }
            assertEquals(listOfNotNull(homeKey, key.takeIf { it != homeKey }), backStack.toList())
        }
    }

    @Test
    fun BackFromTabReturnsHome() {
        val backStack = Show()
        for (label in listOf("Radar", "Alerts")) {
            Tab(label).performClick()
            compose.waitForIdle()
            compose.activity.onBackPressedDispatcher.onBackPressed()
            compose.waitForIdle()
            assertEquals(listOf<NavKey>(homeKey), backStack.toList())
            Tab("Now").assertIsSelected()
        }
    }

    @Test
    fun DetailPageKeepsItsTabSelected() {
        val backStack = Show()
        compose.runOnIdle { backStack.add(settingsKey) }
        Tab("Now").assertIsSelected()
    }

    @Test
    fun WarningOnNowOpensItOnAlerts() {
        val backStack = Show()
        compose.onNode(hasText("Thunderstorm warning") and hasClickAction()).performClick()
        compose.waitForIdle()
        assertEquals(listOf<NavKey>(homeKey, alertsKey), backStack.toList())
        val labels = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().mapNotNull { it.config.getOrNull(SemanticsActions.OnClick)?.label }
        assertTrue(labels.toString(), "Hide details" in labels)
    }

    @Test
    fun FullMapHidesTheTabsUntilTappedAgain() {
        Show()
        Tab("Radar").performClick()
        compose.waitForIdle()
        val map = compose.onNode(SemanticsMatcher("full map toggle") { node -> node.config.getOrNull(SemanticsActions.CustomActions).orEmpty().any { it.label.startsWith("Show the") } })
        map.performCustomAction("Show the full map")
        compose.waitForIdle()
        assertEquals(0, compose.onAllNodes(isTab).fetchSemanticsNodes().size)
        map.performCustomAction("Show the map controls")
        compose.waitForIdle()
        assertEquals(3, compose.onAllNodes(isTab).fetchSemanticsNodes().size)
        map.performCustomAction("Show the full map")
        compose.activity.onBackPressedDispatcher.onBackPressed()
        compose.waitForIdle()
        Tab("Radar").performClick()
        compose.waitForIdle()
        assertEquals(3, compose.onAllNodes(isTab).fetchSemanticsNodes().size)
    }

    private fun SemanticsNodeInteraction.performCustomAction(label: String) {
        val action = fetchSemanticsNode().config[SemanticsActions.CustomActions].first { it.label == label }
        compose.runOnIdle { action.action() }
    }

    @Test
    fun ScrollingDownLeavesTheCurrentTabAndATapBringsTheOthersBack() {
        val backStack = Show()
        compose.onRoot().performTouchInput { swipe(Offset(centerX, height * 0.7f), Offset(centerX, height * 0.3f), durationMillis = 400) }
        compose.waitForIdle()
        assertEquals(1, compose.onAllNodes(isTab).fetchSemanticsNodes().size)
        Tab("Now. Show all tabs").performClick()
        compose.waitForIdle()
        assertEquals(3, compose.onAllNodes(isTab).fetchSemanticsNodes().size)
        assertEquals(listOf<NavKey>(homeKey), backStack.toList())
    }

    @Test
    fun BarFollowsTheScrollDirection() {
        assertTrue(DockAfterScroll(docked = false, consumed = -20f, available = 0f))
        assertTrue(DockAfterScroll(docked = true, consumed = -2f, available = 0f))
        assertFalse(DockAfterScroll(docked = true, consumed = 20f, available = 0f))
        assertFalse(DockAfterScroll(docked = true, consumed = 0f, available = 20f))
    }

    @Test
    fun EveryTabHasNameAndRole() {
        Show()
        val nodes = compose.onAllNodes(isTab).fetchSemanticsNodes()
        assertEquals(3, nodes.size)
        assertTrue(nodes.all { !it.config.getOrNull(SemanticsProperties.ContentDescription).isNullOrEmpty() })
    }
}
