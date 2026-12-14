package app.lightsky.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import app.lightsky.ui.theme.LightSkyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rGB-w412dp-h915dp-xxhdpi")
class alertsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private fun Show(rates: List<Float>, alerts: List<app.lightsky.domain.weatherAlert> = emptyList()) = compose.setContent {
        LightSkyTheme(darkTheme = false, dynamicColor = false) {
            AlertsScreen(
                placeTitle = "Kreuzberg, Berlin",
                nowcast = SampleNowcast.copy(ratesMmPerHour = rates),
                alerts = alerts,
                settings = SampleSettings.alerts,
                recent = emptyList(),
                onSettingsChange = {},
                onSnooze = {},
                onOpenRadar = {},
                now = SampleNow,
            )
        }
    }

    @Test
    fun DryHourWithoutWarningsIsAllClear() {
        Show(List(61) { 0f })
        compose.onNodeWithText("No alerts right now").assertExists()
    }

    @Test
    fun MissingRainDataIsNotAllClear() {
        Show(emptyList())
        compose.onNodeWithText("No rain data for the next hour.").assertExists()
        compose.onAllNodesWithText("No alerts right now").assertCountEquals(0)
    }

    @Test
    fun DryHourWithWarningKeepsTheRainCard() {
        Show(List(61) { 0f }, SampleAlerts)
        compose.onNodeWithText("No rain for the next hour.").assertExists()
        compose.onAllNodesWithText("No alerts right now").assertCountEquals(0)
    }
}
