package app.lightsky

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.lightsky.domain.themeMode
import app.lightsky.ui.LightSkyApp
import app.lightsky.ui.theme.LightSkyTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

private val LightScrim = Color.argb(0xe6, 0xff, 0xff, 0xff)
private val DarkScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)

class mainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsFlow = (application as lightSkyApplication).graph.settings.settings
        val storedSettings = runBlocking { settingsFlow.first() }
        setContent {
            val settings by settingsFlow.collectAsStateWithLifecycle(storedSettings)
            val dark = when (settings.theme) {
                themeMode.System -> isSystemInDarkTheme()
                themeMode.Light -> false
                themeMode.Dark -> true
            }
            DisposableEffect(dark) {
                StyleSystemBars(dark)
                onDispose {}
            }
            LightSkyTheme(darkTheme = dark, dynamicColor = settings.dynamicColor) { LightSkyApp() }
        }
    }
}

internal fun ComponentActivity.StyleSystemBars(dark: Boolean) = enableEdgeToEdge(
    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
    navigationBarStyle = SystemBarStyle.auto(LightScrim, DarkScrim) { dark },
)
