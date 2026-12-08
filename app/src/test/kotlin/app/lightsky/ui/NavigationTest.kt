package app.lightsky.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.Role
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
                HomeScreen(SampleState, onSearch = {}, onSettings = {}, onRefresh = {}, onOpenDay = {}, onAllowLocation = {}, radarMap = { _, _, _, _ -> }, backStack = backStack) {
                    entry<settingsKey> { SettingsScreen(SampleSettings, onChange = {}, onBack = {}) }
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
    fun EveryTabHasNameAndRole() {
        Show()
        val nodes = compose.onAllNodes(isTab).fetchSemanticsNodes()
        assertEquals(3, nodes.size)
        assertTrue(nodes.all { !it.config.getOrNull(SemanticsProperties.ContentDescription).isNullOrEmpty() })
    }
}
