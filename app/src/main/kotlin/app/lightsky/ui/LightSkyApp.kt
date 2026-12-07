package app.lightsky.ui

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.lightsky.R
import app.lightsky.data.SampleWeather
import app.lightsky.data.weatherReport

const val NowTab = 0
const val RadarTab = 1
const val AlertsTab = 2

private const val ActiveAlerts = 2

@Composable
fun LightSkyApp(report: weatherReport = SampleWeather, startTab: Int = NowTab, radarOffset: Float = 0f) {
    var tab by rememberSaveable { mutableIntStateOf(startTab) }
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            ShortNavigationBar {
                ShortNavigationBarItem(
                    selected = tab == NowTab,
                    onClick = { tab = NowTab },
                    icon = { Icon(painterResource(R.drawable.ic_partly_cloudy_day), contentDescription = null) },
                    label = { Text("Now") },
                )
                ShortNavigationBarItem(
                    selected = tab == RadarTab,
                    onClick = { tab = RadarTab },
                    icon = { Icon(painterResource(R.drawable.ic_radar), contentDescription = null) },
                    label = { Text("Radar") },
                )
                ShortNavigationBarItem(
                    selected = tab == AlertsTab,
                    onClick = { tab = AlertsTab },
                    icon = {
                        BadgedBox(
                            badge = { Badge { Text("$ActiveAlerts") } },
                            modifier = Modifier.semantics { contentDescription = "$ActiveAlerts active alerts" },
                        ) {
                            Icon(painterResource(R.drawable.ic_notifications), contentDescription = null)
                        }
                    },
                    label = { Text("Alerts") },
                )
            }
        },
    ) { padding ->
        Crossfade(tab, Modifier.padding(padding).consumeWindowInsets(padding), MaterialTheme.motionScheme.defaultEffectsSpec()) { shown ->
            when (shown) {
                NowTab -> NowScreen(report)
                RadarTab -> RadarScreen(report, startOffset = radarOffset)
                else -> AlertsScreen(report, onOpenRadar = { tab = RadarTab })
            }
        }
    }
}
