package app.lightsky.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import app.lightsky.ui.theme.LightSkyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rGB-w1280dp-h915dp-xhdpi")
class homeLayoutTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun RadarLayerSurvivesBreakpoints() {
        val width = mutableStateOf(412.dp)
        compose.setContent {
            LightSkyTheme(darkTheme = false, dynamicColor = false) {
                Box(Modifier.width(width.value).fillMaxHeight()) { SampleHome(RadarTab) }
            }
        }
        compose.onNodeWithContentDescription("Clouds").performClick()
        width.value = 700.dp
        compose.onNodeWithContentDescription("Clouds").assertIsOn()
        width.value = 1000.dp
        compose.onNodeWithContentDescription("Clouds").assertIsOn()
    }

    @Test
    fun RadarLayerCarriesFromSidePaneToRadarTab() {
        val width = mutableStateOf(1000.dp)
        compose.setContent {
            LightSkyTheme(darkTheme = false, dynamicColor = false) {
                Box(Modifier.width(width.value).fillMaxHeight()) { SampleHome(NowTab) }
            }
        }
        compose.onNodeWithContentDescription("Clouds").performClick()
        compose.onNode(hasText("Radar") and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).performClick()
        compose.onNodeWithContentDescription("Clouds").assertIsOn()
        compose.onNode(hasText("Now") and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)).performClick()
        width.value = 700.dp
        compose.waitForIdle()
        width.value = 1000.dp
        compose.onNodeWithContentDescription("Clouds").assertIsOn()
    }

    @Test
    fun TwoPaneLoadsRadarAgainWhenLocationArrives() {
        val state = mutableStateOf(SampleState.copy(now = SampleState.now.copy(forecast = null, place = null)))
        var loads = 0
        compose.setContent {
            LightSkyTheme(darkTheme = false, dynamicColor = false) {
                HomeScreen(state.value, onSearch = {}, onSettings = {}, onRefresh = {}, onOpenDay = {}, onAllowLocation = {}, onRadarShown = { loads++ }, radarMap = { _, _, _, _ -> })
            }
        }
        compose.runOnIdle { assertEquals(1, loads) }
        state.value = SampleState
        compose.runOnIdle { assertEquals(2, loads) }
    }
}
