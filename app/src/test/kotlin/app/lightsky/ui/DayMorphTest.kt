package app.lightsky.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import app.lightsky.ui.theme.LightSkyTheme
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rGB-w412dp-h3000dp-xhdpi")
class dayMorphTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun Settle() = repeat(8) {
        compose.mainClock.advanceTimeBy(250)
        compose.waitForIdle()
    }

    @Test
    fun DayOpensFromItsRowAndReturnsToIt() {
        val morph = dayMorph()
        lateinit var backStack: NavBackStack<NavKey>
        compose.setContent {
            LightSkyTheme(darkTheme = false, dynamicColor = false) {
                backStack = rememberNavBackStack(homeKey)
                HomeScreen(
                    SampleState,
                    onSearch = {},
                    onSettings = {},
                    onRefresh = {},
                    onOpenDay = { backStack.add(dayKey(it.toEpochDay())) },
                    onAllowLocation = {},
                    radarMap = { _, _, _, _ -> },
                    backStack = backStack,
                    morph = morph,
                ) {
                    entry<dayKey> { key ->
                        val date = LocalDate.ofEpochDay(key.epochDay)
                        DayScreen(SampleState.now, date, onBack = {
                            morph.Close(date)
                            backStack.removeLastOrNull()
                        })
                    }
                }
            }
        }
        compose.mainClock.autoAdvance = false
        compose.onNode(hasText("Tuesday") and hasClickAction()).performClick()
        compose.mainClock.advanceTimeBy(100)
        assertNotNull(morph.bounds)
        compose.onNodeWithText("8 December 2026").assertExists()
        Settle()
        assertNull(morph.bounds)
        assertEquals(2, backStack.size)
        compose.runOnUiThread {
            morph.Close(LocalDate.ofEpochDay((backStack.last() as dayKey).epochDay))
            backStack.removeLastOrNull()
        }
        compose.mainClock.advanceTimeBy(100)
        assertNotNull(morph.bounds)
        Settle()
        assertNull(morph.bounds)
        compose.onNodeWithText("8 December 2026").assertDoesNotExist()
    }
}
