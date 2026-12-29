package app.lightsky

import app.kit.theme.SystemBarIcons
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.kit.theme.ThemeMode
import app.kit.theme.setAppNightMode
import app.lightsky.domain.themeMode
import app.lightsky.ui.LightSkyApp
import app.lightsky.ui.LocalLiveSky
import app.lightsky.ui.LocalPowerSave
import app.lightsky.ui.rememberPowerSave
import app.lightsky.ui.theme.LightSkyTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class mainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsFlow = (application as lightSkyApplication).graph.settings.settings
        val storedSettings = runBlocking { settingsFlow.first() }
        setAppNightMode(this, storedSettings.theme.ToKit())
        setContent {
            val settings by settingsFlow.collectAsStateWithLifecycle(storedSettings)
            val theme = settings.theme.ToKit()
            val dark = if (theme == ThemeMode.System) isSystemInDarkTheme() else theme == ThemeMode.Dark
            LaunchedEffect(theme) { setAppNightMode(this@mainActivity, theme) }
            SystemBarIcons(theme)
            CompositionLocalProvider(LocalLiveSky provides true, LocalPowerSave provides rememberPowerSave()) {
                LightSkyTheme(darkTheme = dark, dynamicColor = settings.dynamicColor) { LightSkyApp() }
            }
        }
    }
}

fun themeMode.ToKit() = when (this) {
    themeMode.System -> ThemeMode.System
    themeMode.Light -> ThemeMode.Light
    themeMode.Dark -> ThemeMode.Dark
}
