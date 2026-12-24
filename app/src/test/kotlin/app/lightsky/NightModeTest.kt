package app.lightsky

import android.app.UiModeManager
import androidx.test.core.app.ApplicationProvider
import app.lightsky.domain.themeMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class nightModeTest {
    @Test
    fun StoredThemeSetsTheNightModeAndStopsDarkeningAtStart() {
        val app = ApplicationProvider.getApplicationContext<lightSkyApplication>()
        val manager = shadowOf(app.getSystemService(UiModeManager::class.java))
        for ((theme, night) in listOf(
            themeMode.Light to UiModeManager.MODE_NIGHT_NO,
            themeMode.Dark to UiModeManager.MODE_NIGHT_YES,
            themeMode.System to UiModeManager.MODE_NIGHT_AUTO,
        )) {
            runBlocking { app.graph.settings.SetTheme(theme) }
            val activity = Robolectric.buildActivity(mainActivity::class.java).create().get()
            assertEquals(night, manager.applicationNightMode)
            for (context in listOf(activity, activity.window.decorView.context)) {
                for (attribute in listOf(android.R.attr.isLightTheme, android.R.attr.forceDarkAllowed)) {
                    val values = context.obtainStyledAttributes(intArrayOf(attribute))
                    assertFalse(values.getBoolean(0, true))
                    values.recycle()
                }
            }
        }
    }
}
