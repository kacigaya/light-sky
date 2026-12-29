package app.lightsky.ui

import androidx.activity.ComponentActivity
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import app.lightsky.ui.theme.DarkColors
import app.lightsky.ui.theme.LightColors
import app.lightsky.ui.theme.LightSkyTheme
import app.lightsky.ui.theme.PageTones
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class themeTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun PageFadesFromLightToDarkWithoutAJump() {
        val dark = mutableStateOf(false)
        val steps = mutableListOf<ColorScheme>()
        compose.setContent { LightSkyTheme(dark.value, dynamicColor = false) { steps += MaterialTheme.colorScheme } }
        compose.waitForIdle()
        assertEquals(LightColors.PageTones(0f).toString(), steps.last().toString())
        compose.runOnIdle { dark.value = true }
        compose.waitForIdle()
        assertEquals(DarkColors.PageTones(1f).toString(), steps.last().toString())
        val shades = steps.map { it.surface.luminance() }
        val whole = shades.first() - shades.last()
        assertTrue("$shades", shades.zipWithNext { a, b -> a - b }.all { it > -0.01f && it < whole / 3 })
    }
}
