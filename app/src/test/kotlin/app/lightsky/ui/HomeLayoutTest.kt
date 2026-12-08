package app.lightsky.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import app.lightsky.ui.theme.LightSkyTheme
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
        compose.onNodeWithText("Clouds").performClick()
        width.value = 700.dp
        compose.onNodeWithText("Clouds").assertIsOn()
        width.value = 1000.dp
        compose.onNodeWithText("Clouds").assertIsOn()
    }
}
