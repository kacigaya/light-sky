package app.lightsky.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import app.kit.update.AppUpdate
import app.kit.update.LastCheck
import app.kit.update.UpdateState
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
@Config(sdk = [35], qualifiers = "en-rGB-w412dp-h915dp-xhdpi")
class updatesTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun PicksTheReleaseApkOfTheFirstSupportedAbi() {
        assertEquals("light-sky-1.2.0-arm64-v8a.apk", ApkName("1.2.0", listOf("arm64-v8a", "armeabi-v7a", "armeabi")))
        assertEquals("light-sky-1.2.0-armeabi-v7a.apk", ApkName("1.2.0", listOf("armeabi-v7a", "armeabi")))
        assertEquals("light-sky-1.2.0-universal.apk", ApkName("1.2.0", listOf("riscv64")))
    }

    @Test
    fun SettingsChecksForUpdatesAndShowsTheOffer() {
        var state by mutableStateOf<UpdateState>(UpdateState.None)
        var checks = 0
        var shown = 0
        compose.setContent {
            LightSkyTheme(darkTheme = false, dynamicColor = false) {
                SettingsScreen(SampleSettings, onChange = {}, onBack = {}, onAbout = {}) { count ->
                    UpdateRow(state, LastCheck.Never, onCheck = { checks++ }, onShow = { shown++ }, count = count)
                }
            }
        }
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasContentDescription("Check for updates"))
        compose.onNodeWithText("Not checked yet").assertIsDisplayed()
        compose.onNodeWithContentDescription("Check for updates").performClick()
        assertEquals(1, checks)
        state = UpdateState.Available(AppUpdate("9.0.0", "", "", ""))
        compose.onNodeWithText("Version 9.0.0 is available").assertExists()
        compose.onNode(hasText("Update")).performClick()
        assertEquals(1, shown)
    }
}
