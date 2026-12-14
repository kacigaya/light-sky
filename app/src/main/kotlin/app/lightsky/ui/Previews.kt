package app.lightsky.ui

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.lightsky.ui.theme.LightSkyTheme

val SampleState = appState(
    now = nowState(SamplePlace.copy(name = "Kreuzberg", region = "Berlin"), SampleForecast, SampleNowcast, SampleSettings, air = SampleAir),
    alerts = SampleAlerts,
    recent = SampleRecent,
    radar = SampleMaps,
)

@Composable
fun SampleHome(tab: Int, radarOffset: Float = 0f, state: appState = SampleState, notificationsBlocked: Boolean = false) {
    HomeScreen(
        state,
        onSearch = {},
        onSettings = {},
        onRefresh = {},
        onOpenDay = {},
        onAllowLocation = {},
        notificationsBlocked = notificationsBlocked,
        startTab = tab,
        radarOffset = radarOffset,
        clock = { SampleNow },
        radarMap = { view, layer, _, modifier ->
            val frame = view?.frames?.getOrNull(view.current)
            SampleRadarMap(frame?.let { (it.time.epochSecond - SampleNow.epochSecond) / 60f } ?: 0f, layer, modifier, showData = view != null || layer == 2)
        },
    )
}

@Preview(name = "Light", widthDp = 412, heightDp = 915)
@Preview(name = "Dark", widthDp = 412, heightDp = 915, uiMode = UI_MODE_NIGHT_YES)
private annotation class phonePreviews

@Composable
private fun Mockup(tab: Int, radarOffset: Float = 0f) {
    LightSkyTheme(darkTheme = isSystemInDarkTheme(), dynamicColor = false) { SampleHome(tab, radarOffset) }
}

@phonePreviews
@Composable
private fun NowPreview() = Mockup(NowTab)

@phonePreviews
@Composable
private fun RadarPreview() = Mockup(RadarTab, radarOffset = 20f)

@phonePreviews
@Composable
private fun AlertsPreview() = Mockup(AlertsTab)
