package app.lightsky

import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class systemBarsTest {
    private fun CheckIconsFollowApp() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val bars = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
        for (dark in listOf(false, true, false)) {
            activity.StyleSystemBars(dark)
            assertEquals(!dark, bars.isAppearanceLightStatusBars)
            assertEquals(!dark, bars.isAppearanceLightNavigationBars)
        }
    }

    @Test
    @Config(qualifiers = "night")
    fun IconsFollowAppOnDarkPhone() = CheckIconsFollowApp()

    @Test
    @Config(qualifiers = "notnight")
    fun IconsFollowAppOnLightPhone() = CheckIconsFollowApp()
}
