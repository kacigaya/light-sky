package app.lightsky

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.lightsky.domain.appSettings
import app.lightsky.domain.themeMode
import app.lightsky.ui.LightSkyApp
import app.lightsky.ui.theme.LightSkyTheme

class mainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsFlow = (application as lightSkyApplication).graph.settings.settings
        setContent {
            val settings by settingsFlow.collectAsStateWithLifecycle(appSettings())
            val dark = when (settings.theme) {
                themeMode.System -> isSystemInDarkTheme()
                themeMode.Light -> false
                themeMode.Dark -> true
            }
            LightSkyTheme(darkTheme = dark, dynamicColor = settings.dynamicColor) { LightSkyApp() }
        }
    }
}
