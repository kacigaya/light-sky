package app.lightsky.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import app.lightsky.ui.theme.LightSkyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rGB-w412dp-h915dp-xxhdpi")
class aboutScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun WhatsNewOpensTheReleaseOfTheInstalledVersion() {
        val opened = mutableListOf<String>()
        val handler = object : UriHandler {
            override fun openUri(uri: String) {
                opened += uri
            }
        }
        compose.setContent {
            LightSkyTheme {
                CompositionLocalProvider(LocalUriHandler provides handler) { AboutPage("1.0.1", onBack = {}, onLicenses = {}, onLicense = { _, _ -> }) }
            }
        }
        compose.onNodeWithText("What's new").performClick()
        assertEquals(listOf("https://github.com/kacigaya/light-sky/releases/tag/v1.0.1"), opened)
    }

    @Test
    fun ReadLicenseOpensTheTextOfTheFoundComponent() {
        val opened = mutableListOf<Pair<String, String>>()
        compose.setContent { LightSkyTheme { LicensesPage(onBack = {}, onLicense = { title, license -> opened += title to license }) } }
        compose.onNode(hasSetTextAction()).performTextInput("mit")
        compose.onNodeWithText("Spatial K").performClick()
        compose.onNodeWithText("Read license").performClick()
        assertEquals(listOf("Spatial K" to "MIT License"), opened)
    }
}
