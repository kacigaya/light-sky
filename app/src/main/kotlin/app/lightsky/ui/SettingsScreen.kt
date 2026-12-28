package app.lightsky.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.kit.theme.Space
import app.kit.theme.ThemeMode
import app.kit.ui.AboutLinkRow
import app.kit.ui.Choice
import app.kit.ui.ChoiceButtons
import app.kit.ui.DynamicColorRow
import app.kit.ui.KitScreen
import app.kit.ui.LanguageRow
import app.kit.ui.SettingsGroup
import app.kit.ui.ThemePicker
import app.kit.ui.appLanguageAvailable
import app.kit.ui.dynamicColorAvailable
import app.lightsky.R
import app.lightsky.ToKit
import app.lightsky.data.settingsStore
import app.lightsky.domain.appSettings
import app.lightsky.domain.precipitationUnit
import app.lightsky.domain.temperatureUnit
import app.lightsky.domain.themeMode
import app.lightsky.domain.windUnit

private data class credit(val what: Int, val who: Int, val url: String)

private val Credits = listOf(
    credit(R.string.credit_forecasts, R.string.credit_forecasts_source, "https://open-meteo.com/"),
    credit(R.string.credit_radar, R.string.credit_radar_source, "https://github.com/JoshuaKimsey/LibreWXR"),
    credit(R.string.credit_nowcast, R.string.credit_nowcast_source, "https://api.met.no/"),
    credit(R.string.credit_map, R.string.credit_map_source, "https://www.openstreetmap.org/copyright"),
    credit(R.string.credit_renderer, R.string.credit_renderer_source, "https://maplibre.org/"),
    credit(R.string.credit_typeface, R.string.credit_typeface_source, "https://github.com/joshpuckett/allo"),
)

@Composable
fun SettingsScreen(settings: appSettings, onChange: (suspend (settingsStore) -> Unit) -> Unit, onBack: () -> Unit, onAbout: () -> Unit, updates: (@Composable (count: Int) -> Unit)? = null) {
    val uriHandler = LocalUriHandler.current
    val haptics = LocalHapticFeedback.current
    val open = painterResource(R.drawable.ic_open)
    KitScreen(
        title = stringResource(R.string.settings),
        backIcon = painterResource(R.drawable.ic_arrow_back),
        backLabel = stringResource(R.string.back),
        onBack = onBack,
        contentPadding = KitListPadding(),
    ) {
        item {
            SettingsGroup(title = stringResource(R.string.units)) {
                UnitRow(stringResource(R.string.temperature), temperatureUnit.entries, settings.temperature, { if (it == temperatureUnit.Celsius) "°C" else "°F" }, index = 0) { unit ->
                    onChange { it.SetTemperatureUnit(unit) }
                }
                UnitRow(stringResource(R.string.wind), windUnit.entries, settings.wind, {
                    when (it) {
                        windUnit.KilometersPerHour -> "km/h"
                        windUnit.MilesPerHour -> "mph"
                        windUnit.MetersPerSecond -> "m/s"
                        windUnit.Knots -> "kn"
                    }
                }, index = 1) { unit -> onChange { it.SetWindUnit(unit) } }
                UnitRow(stringResource(R.string.precipitation), precipitationUnit.entries, settings.precipitation, { if (it == precipitationUnit.Millimeters) "mm" else "in" }, index = 2) { unit ->
                    onChange { it.SetPrecipitationUnit(unit) }
                }
            }
        }
        item {
            SettingsGroup(title = stringResource(R.string.appearance)) {
                val rows = 1 + (if (dynamicColorAvailable) 1 else 0) + if (appLanguageAvailable) 1 else 0
                val theme = settings.theme.ToKit()
                ThemePicker(
                    themeMode = theme,
                    onThemeModeChange = { mode ->
                        if (mode != theme) haptics.Tick()
                        onChange { it.SetTheme(themeMode.entries.first { entry -> entry.ToKit() == mode }) }
                    },
                    title = stringResource(R.string.theme),
                    label = {
                        stringResource(
                            when (it) {
                                ThemeMode.System -> R.string.theme_system
                                ThemeMode.Light -> R.string.theme_light
                                ThemeMode.Dark -> R.string.theme_dark
                            },
                        )
                    },
                    icon = {
                        painterResource(
                            when (it) {
                                ThemeMode.System -> R.drawable.ic_phone
                                ThemeMode.Light -> R.drawable.ic_sun
                                ThemeMode.Dark -> R.drawable.ic_moon
                            },
                        )
                    },
                    index = 0,
                    count = rows,
                )
                DynamicColorRow(
                    checked = settings.dynamicColor,
                    onCheckedChange = { enabled ->
                        haptics.Toggle(enabled)
                        onChange { it.SetDynamicColor(enabled) }
                    },
                    title = stringResource(R.string.dynamic_color),
                    summary = stringResource(R.string.dynamic_color_summary),
                    icon = painterResource(R.drawable.ic_palette),
                    index = 1,
                    count = rows,
                )
                LanguageRow(
                    title = stringResource(R.string.language),
                    summary = { language, setForApp -> if (setForApp) language else stringResource(R.string.language_of_device, language) },
                    icon = painterResource(R.drawable.ic_language),
                    index = rows - 1,
                    count = rows,
                    openIcon = open,
                )
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(Space.S12)) {
                SettingsGroup(title = stringResource(R.string.data_and_credits)) {
                    Credits.forEachIndexed { index, (what, who, url) ->
                        AboutLinkRow(stringResource(what), stringResource(who), open, onClick = { uriHandler.openUri(url) }, index = index, count = Credits.size)
                    }
                }
                Text(
                    stringResource(R.string.privacy_note),
                    modifier = Modifier.padding(horizontal = Space.S8),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            SettingsGroup {
                val count = if (updates == null) 1 else 2
                updates?.invoke(count)
                AboutLinkRow(
                    title = stringResource(R.string.about),
                    summary = stringResource(R.string.about_summary),
                    openIcon = painterResource(R.drawable.ic_chevron_right),
                    onClick = onAbout,
                    icon = painterResource(R.drawable.ic_info),
                    index = count - 1,
                    count = count,
                )
            }
        }
    }
}

private const val UnitRows = 3

@Composable
private fun <T> UnitRow(title: String, options: List<T>, selected: T, label: (T) -> String, index: Int, onSelect: (T) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Surface(Modifier.fillMaxWidth(), shape = ListItemDefaults.segmentedShapes(index, UnitRows).shape, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(start = Space.S16, top = Space.S12, end = Space.S16, bottom = Space.S16), verticalArrangement = Arrangement.spacedBy(Space.S8)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            ChoiceButtons(
                choices = options.map { Choice(label(it)) },
                selected = options.indexOf(selected),
                onSelect = {
                    if (options[it] != selected) haptics.Tick()
                    onSelect(options[it])
                },
            )
        }
    }
}
