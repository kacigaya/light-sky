package app.lightsky.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import app.lightsky.ui.theme.LightSkyTheme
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
class accessibilityTest {
    @get:Rule
    val compose = createComposeRule()

    private fun AssertLabelled(screen: @Composable () -> Unit) {
        compose.setContent { LightSkyTheme(darkTheme = false, dynamicColor = false) { screen() } }
        val unnamed = compose.onAllNodes(hasClickAction(), useUnmergedTree = false).fetchSemanticsNodes().filter { node ->
            val c = node.config
            c.getOrNull(SemanticsProperties.ContentDescription).isNullOrEmpty() &&
                c.getOrNull(SemanticsProperties.Text).isNullOrEmpty() &&
                c.getOrNull(SemanticsProperties.EditableText) == null
        }
        assertTrue("Clickable elements without a label: ${unnamed.map { it.boundsInRoot }}", unnamed.isEmpty())
    }

    @Test
    fun NowIsLabelled() = AssertLabelled { SampleHome(NowTab) }

    @Test
    fun RadarIsLabelled() = AssertLabelled { SampleHome(RadarTab) }

    @Test
    fun AlertsIsLabelled() = AssertLabelled { SampleHome(AlertsTab) }

    @Test
    @Config(qualifiers = "en-rGB-w1280dp-h800dp-land-xhdpi")
    fun TabletIsLabelled() = AssertLabelled { SampleHome(NowTab) }

    @Test
    fun DayIsLabelled() = AssertLabelled { DayScreen(SampleState.now, SampleForecast.daily.first().date, onBack = {}, uncertainty = SampleUncertainty, normal = SampleNormal) }

    @Test
    fun SettingsIsLabelled() = AssertLabelled { SettingsScreen(SampleSettings, onChange = {}, onBack = {}, onAbout = {}) }

    @Test
    fun PlacesIsLabelled() = AssertLabelled {
        PlacesScreen(SampleSettings.copy(savedPlaces = listOf(SamplePlace)), emptyList(), onSearch = {}, onChoose = {}, onRemove = {}, onBack = {})
    }
}
