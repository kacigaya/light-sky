package app.lightsky.ui

import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import app.lightsky.ui.theme.LightSkyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rGB-w412dp-h915dp-xxhdpi")
class placesScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun TappingSearchOpensKeyboard() {
        compose.setContent {
            LightSkyTheme(darkTheme = false, dynamicColor = false) {
                PlacesScreen(SampleSettings, emptyList(), onSearch = {}, onChoose = {}, onRemove = {}, onBack = {})
            }
        }

        val searchField = compose.onNode(hasSetTextAction())
        searchField.performTouchInput { click() }
        searchField.assertIsFocused()
        val keyboard = shadowOf(compose.activity.getSystemService(InputMethodManager::class.java))
        compose.waitUntil(2_000) { keyboard.isSoftInputVisible }
    }

    @Test
    fun ClearSearchBringsTheSavedPlacesBack() {
        compose.setContent {
            LightSkyTheme(darkTheme = false, dynamicColor = false) {
                PlacesScreen(SampleSettings, emptyList(), onSearch = {}, onChoose = {}, onRemove = {}, onBack = {})
            }
        }

        compose.onNode(hasSetTextAction()).performTextInput("Pots")
        compose.onNodeWithText("Your places").assertDoesNotExist()
        compose.onNodeWithContentDescription("Clear search").performClick()
        compose.onNodeWithText("Your places").assertExists()
    }

    @Test
    fun TypingNeverShowsNoMatchesBeforeTheSearch() {
        var searches = 0
        compose.setContent {
            LightSkyTheme(darkTheme = false, dynamicColor = false) {
                PlacesScreen(SampleSettings, emptyList(), onSearch = { if (it.isNotBlank()) searches++ }, onChoose = {}, onRemove = {}, onBack = {})
            }
        }
        compose.waitForIdle()

        compose.mainClock.autoAdvance = false
        compose.onNode(hasSetTextAction()).performTextInput("P")
        repeat(10) {
            compose.onNodeWithText("No matches yet").assertDoesNotExist()
            compose.mainClock.advanceTimeByFrame()
        }
        compose.onNodeWithText("Results").assertExists()
        compose.mainClock.autoAdvance = true
        compose.mainClock.advanceTimeBy(400)
        compose.waitForIdle()
        assertEquals(1, searches)
        compose.onNodeWithText("No matches yet").assertExists()
    }
}
