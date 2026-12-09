package app.lightsky.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.lightsky.domain.place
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
class placeSheetTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val paris = place("Paris", "Île-de-France", SamplePlace.point.copy(latitude = 48.857, longitude = 2.352))
    private val chosen = mutableListOf<place?>()
    private var searched = 0

    private fun Show() {
        val state = SampleState.copy(now = SampleState.now.copy(settings = SampleSettings.copy(savedPlaces = listOf(paris))))
        compose.setContent {
            LightSkyTheme(darkTheme = false, dynamicColor = false) {
                HomeScreen(
                    state,
                    onSearch = { searched++ },
                    onSettings = {},
                    onRefresh = {},
                    onOpenDay = {},
                    onAllowLocation = {},
                    onChoose = { chosen += it },
                    radarMap = { _, _, _, _ -> },
                )
            }
        }
        compose.onNode(hasText("Kreuzberg") and hasClickAction()).performClick()
        compose.onNodeWithText("Your places").assertIsDisplayed()
    }

    @Test
    fun PlaceNameOpensSheetAndChoosesPlace() {
        Show()
        compose.onNodeWithText("Paris").performClick()
        compose.waitForIdle()
        assertEquals(listOf(paris), chosen)
        assertTrue(compose.onAllNodes(hasText("Your places")).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun SearchButtonOpensPlaceSearch() {
        Show()
        compose.onNodeWithText("Search for a city").performClick()
        compose.waitForIdle()
        assertEquals(1, searched)
        assertTrue(chosen.isEmpty())
    }
}
