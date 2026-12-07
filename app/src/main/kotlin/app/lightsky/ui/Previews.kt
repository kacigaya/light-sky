package app.lightsky.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.lightsky.ui.theme.LightSkyTheme

@Preview(name = "Light", widthDp = 412, heightDp = 915)
@Preview(name = "Dark", widthDp = 412, heightDp = 915, uiMode = UI_MODE_NIGHT_YES)
private annotation class phonePreviews

@Composable
private fun Mockup(tab: Int, radarOffset: Float = 0f) {
    LightSkyTheme(darkTheme = isSystemInDarkTheme(), dynamicColor = false) {
        LightSkyApp(startTab = tab, radarOffset = radarOffset)
    }
}

@phonePreviews
@Composable
private fun NowPreview() = Mockup(NowTab)

@Preview(name = "Full page", widthDp = 412, heightDp = 1680)
@Composable
private fun NowFullPagePreview() = Mockup(NowTab)

@phonePreviews
@Composable
private fun RadarPreview() = Mockup(RadarTab, radarOffset = 20f)

@phonePreviews
@Composable
private fun AlertsPreview() = Mockup(AlertsTab)

@Preview(name = "Font scale 200%", widthDp = 412, heightDp = 1680, fontScale = 2f)
@Composable
private fun NowLargeFontPreview() = Mockup(NowTab)
