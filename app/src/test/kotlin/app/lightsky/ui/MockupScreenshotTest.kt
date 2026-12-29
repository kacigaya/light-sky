package app.lightsky.ui

import app.lightsky.domain.SkyLook
import app.lightsky.domain.SkySceneAt
import app.lightsky.domain.currentWeather
import app.lightsky.domain.skyCondition
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.performTouchInput
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import app.lightsky.ui.theme.LightSkyTheme
import com.dropbox.differ.SimpleImageComparator
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en-rGB-w412dp-h915dp-xxhdpi")
class mockupScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    private val LoadingState = appState(SampleState.now.copy(forecast = null, nowcast = null), recent = SampleRecent, radarLoading = true)

    private fun Capture(name: String, tab: Int, dark: Boolean = false, radarOffset: Float = 0f, fontScale: Float = 1f, state: appState = SampleState, notificationsBlocked: Boolean = false, sky: Boolean = tab == NowTab, before: () -> Unit = {}) =
        CaptureScreen(name, dark, fontScale, sky = state.now.forecast?.current?.takeIf { sky }, before = before) { SampleHome(tab, radarOffset, state, notificationsBlocked) }

    private val WeekState = SampleState.copy(
        now = SampleState.now.copy(
            settings = SampleSettings.copy(
                weekHourly = true,
                activity = app.lightsky.domain.outsideActivity.Ride,
                savedPlaces = listOf(SamplePlace.copy(name = "Paris", region = "France", isDeviceLocation = false), SamplePlace.copy(name = "Copenhagen", region = "Denmark", isDeviceLocation = false)),
            ),
        ),
    )

    private val DaySky = SampleForecast.current.copy(condition = SampleForecast.daily.first().condition)

    private val ClearState = SampleState.copy(
        now = SampleState.now.copy(
            nowcast = SampleNowcast.copy(ratesMmPerHour = List(61) { 0f }),
            settings = SampleSettings.copy(alerts = SampleSettings.alerts.copy(dailySummary = true)),
        ),
        alerts = emptyList(),
    )

    private fun CaptureScreen(
        name: String,
        dark: Boolean = false,
        fontScale: Float = 1f,
        sky: currentWeather? = null,
        before: () -> Unit = {},
        screen: @Composable () -> Unit,
    ) {
        compose.setContent {
            LightSkyTheme(darkTheme = dark, dynamicColor = false) {
                val scheme = MaterialTheme.colorScheme
                DeviceChrome(sky?.let { SkyTop(it) } ?: scheme.surface, if (sky != null) Color.White else scheme.onSurface, ClockText(sky?.time ?: SampleNow, SampleForecast.zone, is24Hour = true)) {
                    CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                        screen()
                    }
                }
            }
        }
        before()
        compose.onRoot().captureRoboImage(
            "src/test/screenshots/$name.png",
            roborazziOptions = RoborazziOptions(
                compareOptions = RoborazziOptions.CompareOptions(
                    outputDirectoryPath = "build/outputs/roborazzi",
                    imageComparator = SimpleImageComparator(maxDistance = 0.02f),
                ),
            ),
        )
    }

    private fun SkyTop(current: currentWeather) =
        StillSkyColor(SkyLook(SkySceneAt(SampleForecast, current.time, current.condition, current.windSpeedKmh)), skyBand(0.8f, 1.3f, 0.3f), 0f, 1.9f)

    @Composable
    private fun DeviceChrome(statusBar: Color, ink: Color, clock: String, content: @Composable () -> Unit) {
        val scheme = MaterialTheme.colorScheme
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().background(statusBar).height(36.dp).padding(horizontal = 28.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(clock, Modifier.weight(1f), color = ink, style = MaterialTheme.typography.labelLarge)
                Canvas(Modifier.size(width = 24.dp, height = 12.dp)) {
                    val body = Size(size.width - 3.dp.toPx(), size.height)
                    drawRoundRect(ink.copy(alpha = 0.3f), size = body, cornerRadius = CornerRadius(3.dp.toPx()))
                    drawRoundRect(ink, size = Size(body.width * 0.72f, body.height), cornerRadius = CornerRadius(3.dp.toPx()))
                    drawRoundRect(
                        ink.copy(alpha = 0.3f),
                        topLeft = Offset(body.width + 1.dp.toPx(), size.height * 0.3f),
                        size = Size(2.dp.toPx(), size.height * 0.4f),
                        cornerRadius = CornerRadius(1.dp.toPx()),
                    )
                }
            }
            Box(Modifier.weight(1f)) { content() }
            Box(Modifier.fillMaxWidth().background(scheme.surface).height(24.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(width = 108.dp, height = 4.dp).background(scheme.onSurface, CircleShape))
            }
        }
    }

    @Test
    fun NowLight() = Capture("now-light", NowTab)

    private fun Under(condition: skyCondition, isDay: Boolean): appState {
        val now = if (isDay) SampleNow else SampleNow.plusSeconds(6 * 3600L)
        val clear = condition == skyCondition.Clear
        val state = if (clear) ClearState else SampleState
        val current = SampleForecast.current.copy(time = now, condition = condition, isDay = isDay, temperatureC = if (isDay) 14.0 else 11.0, feelsLikeC = if (isDay) 12.0 else 9.0)
        val hours = SampleForecast.hourly.map {
            if (clear && it.time.isBefore(now.plusSeconds(48 * 3600L))) it.copy(condition = skyCondition.Clear, precipitationProbability = 0, precipitationMm = 0.0) else it
        }
        return state.copy(now = state.now.copy(forecast = SampleForecast.copy(current = current, fetchedAt = now, hourly = hours)))
    }

    @Test
    fun NowClearLight() = Capture("now-clear-light", NowTab, state = Under(skyCondition.Clear, isDay = true))

    @Test
    fun NowStormLight() = Capture("now-storm-light", NowTab, state = Under(skyCondition.Storm, isDay = true))

    @Test
    fun NowClearDark() = Capture("now-clear-dark", NowTab, dark = true, state = Under(skyCondition.Clear, isDay = true))

    @Test
    fun NowStormDark() = Capture("now-storm-dark", NowTab, dark = true, state = Under(skyCondition.Storm, isDay = true))

    @Test
    fun NowNightLight() = Capture("now-night-light", NowTab, state = Under(skyCondition.Clear, isDay = false))

    @Test
    fun NowNightDark() = Capture("now-night-dark", NowTab, dark = true, state = Under(skyCondition.Clear, isDay = false))

    @Test
    fun NowScrolledLight() = Capture("now-scrolled-light", NowTab, sky = false, before = {
        compose.onRoot().performTouchInput { swipe(Offset(centerX, height * 0.7f), Offset(centerX, height * 0.2f), durationMillis = 600) }
    })

    @Test
    fun NowFadingLight() = Capture("now-fading-light", NowTab, state = Under(skyCondition.PartlyCloudy, isDay = true), before = {
        compose.onRoot().performTouchInput { swipe(Offset(centerX, height * 0.7f), Offset(centerX, height * 0.7f - 120.dp.toPx()), durationMillis = 1000) }
    })

    @Test
    fun NowDark() = Capture("now-dark", NowTab, dark = true)

    @Test
    @Config(qualifiers = "+h2200dp")
    fun NowFullPage() = Capture("now-full-light", NowTab)

    @Test
    @Config(qualifiers = "+h2200dp")
    fun NowFullPageDark() = Capture("now-full-dark", NowTab, dark = true)

    @Test
    @Config(qualifiers = "+h3400dp")
    fun NowLargeText() = Capture("now-large-text", NowTab, fontScale = 2f)

    @Test
    @Config(qualifiers = "+h2600dp")
    fun NowWeekFullPage() = Capture("now-week-full-light", NowTab, state = WeekState)

    @Test
    @Config(qualifiers = "+h2600dp")
    fun NowWeekFullPageDark() = Capture("now-week-full-dark", NowTab, dark = true, state = WeekState)

    @Test
    fun RadarLight() = Capture("radar-light", RadarTab, radarOffset = 20f)

    @Test
    fun RadarDark() = Capture("radar-dark", RadarTab, dark = true, radarOffset = 20f)

    @Test
    @Config(qualifiers = "en-rGB-w1280dp-h800dp-land-xhdpi")
    fun TabletLight() = Capture("tablet-light", NowTab, radarOffset = 20f, sky = false)

    @Test
    @Config(qualifiers = "en-rGB-w915dp-h412dp-land-xxhdpi")
    fun PhoneLandscapeLight() = Capture("now-landscape-light", NowTab, radarOffset = 20f)

    @Test
    @Config(qualifiers = "en-rGB-w673dp-h841dp-xhdpi")
    fun FoldableDark() = Capture("foldable-dark", AlertsTab, dark = true)

    @Test
    @Config(qualifiers = "fr-rFR-w412dp-h2200dp-xxhdpi")
    fun NowFrench() = Capture("now-full-fr-light", NowTab)

    @Test
    @Config(qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi")
    fun NowHourFrench() = Capture("now-hour-fr-dark", NowTab, dark = true, before = {
        compose.onNode(hasText("16") and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)).performClick()
    })

    @Test
    @Config(qualifiers = "fr-rFR-w412dp-h2000dp-xxhdpi")
    fun AlertsFrench() = Capture("alerts-full-fr-light", AlertsTab)

    @Test
    fun AlertsLight() = Capture("alerts-light", AlertsTab)

    @Test
    @Config(qualifiers = "+h2000dp")
    fun AlertsClearLight() = Capture("alerts-clear-light", AlertsTab, state = ClearState, notificationsBlocked = true)

    @Test
    fun RadarNowLight() = Capture("radar-now-light", RadarTab)

    @Test
    fun AlertsDark() = Capture("alerts-dark", AlertsTab, dark = true)

    @Test
    @Config(qualifiers = "+h2000dp")
    fun AlertsFullPage() = Capture("alerts-full-light", AlertsTab)

    @Test
    @Config(qualifiers = "+h1640dp")
    fun DayLight() = CaptureScreen("day-light", sky = DaySky) {
        DayScreen(SampleState.now, SampleForecast.daily.first().date, onBack = {}, uncertainty = SampleUncertainty, normal = SampleNormal)
    }

    @Test
    @Config(qualifiers = "+h1640dp")
    fun DayDark() = CaptureScreen("day-dark", dark = true, sky = DaySky) {
        DayScreen(SampleState.now, SampleForecast.daily.first().date, onBack = {}, uncertainty = SampleUncertainty, normal = SampleNormal)
    }

    @Test
    fun HistoryLight() = CaptureScreen("history-light") {
        HistoryScreen(
            historyState(SamplePastDay.date, SamplePastDay, SampleNormal.copy(date = SamplePastDay.date, usualHighC = 24.1, usualLowC = 14.0)),
            SampleSettings,
            "Kreuzberg, Berlin",
            latest = SampleNow.atZone(java.time.ZoneId.of("Europe/Berlin")).toLocalDate().minusDays(5),
            onPick = {},
            onBack = {},
        )
    }

    @Test
    @Config(qualifiers = "+h1640dp")
    fun SettingsLight() = CaptureScreen("settings-light") { SettingsScreen(SampleSettings, onChange = {}, onBack = {}, onAbout = {}) }

    @Test
    @Config(qualifiers = "+h1640dp")
    fun SettingsDark() = CaptureScreen("settings-dark", dark = true) { SettingsScreen(SampleSettings, onChange = {}, onBack = {}, onAbout = {}) }

    @Test
    fun NowOfflineLight() = Capture("now-offline-light", NowTab, sky = false, state = LoadingState.copy(now = LoadingState.now.copy(error = app.lightsky.R.string.error_offline)))

    @Test
    fun AboutLight() = CaptureScreen("about-light") { AboutPage("0.6.0", onBack = {}, onLicenses = {}, onLicense = { _, _ -> }) }

    @Test
    fun AboutDark() = CaptureScreen("about-dark", dark = true) { AboutPage("0.6.0", onBack = {}, onLicenses = {}, onLicense = { _, _ -> }) }

    @Test
    fun LicensesLight() = CaptureScreen("licenses-light") { LicensesPage(onBack = {}, onLicense = { _, _ -> }) }

    @Test
    fun LicensesDark() = CaptureScreen("licenses-dark", dark = true) { LicensesPage(onBack = {}, onLicense = { _, _ -> }) }

    @Test
    @Config(qualifiers = "fr-rFR-w412dp-h915dp-xxhdpi")
    fun LicensesOpenFrench() = CaptureScreen("licenses-open-fr-light", before = {
        compose.onNode(hasSetTextAction()).performTextInput("bsd")
        compose.onNode(hasText("MapLibre Compose")).performClick()
    }) { LicensesPage(onBack = {}, onLicense = { _, _ -> }) }

    @Test
    fun PlacesLight() = CaptureScreen("places-light") {
        PlacesScreen(
            SampleSettings.copy(savedPlaces = listOf(SamplePlace.copy(name = "Kreuzberg", region = "Berlin, Germany", isDeviceLocation = false))),
            results = emptyList(),
            onSearch = {},
            onChoose = {},
            onRemove = {},
            onBack = {},
            forecastFor = { SampleForecast },
        )
    }

    @Test
    fun NowLoadingLight() = Capture("now-loading-light", NowTab, state = LoadingState)

    @Test
    fun NowLoadingDark() = Capture("now-loading-dark", NowTab, dark = true, state = LoadingState)

    @Test
    fun RadarLoadingLight() = Capture("radar-loading-light", RadarTab, state = LoadingState)

    @Test
    fun AlertsLoadingLight() = Capture("alerts-loading-light", AlertsTab, state = LoadingState)

    @Test
    @Config(qualifiers = "en-rGB-w1280dp-h800dp-land-xhdpi")
    fun TabletLoadingLight() = Capture("tablet-loading-light", NowTab, state = LoadingState)

    @Test
    fun HistoryLoadingLight() = CaptureScreen("history-loading-light") {
        HistoryScreen(
            historyState(SamplePastDay.date, loading = true),
            SampleSettings,
            "Kreuzberg, Berlin",
            latest = SampleNow.atZone(java.time.ZoneId.of("Europe/Berlin")).toLocalDate().minusDays(5),
            onPick = {},
            onBack = {},
        )
    }

    @Test
    fun PlacesLoadingLight() = CaptureScreen("places-loading-light", before = { compose.onNode(hasSetTextAction()).performTextInput("Pots") }) {
        PlacesScreen(SampleSettings, results = emptyList(), onSearch = {}, onChoose = {}, onRemove = {}, onBack = {}, searching = true)
    }
}
