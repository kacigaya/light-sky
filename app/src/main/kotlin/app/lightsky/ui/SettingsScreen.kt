package app.lightsky.ui

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.lightsky.R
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
    val res = LocalResources.current
    val uriHandler = LocalUriHandler.current
    val haptics = LocalHapticFeedback.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { PageTitle(stringResource(R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back)) }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, top = padding.calculateTopPadding(), end = 16.dp, bottom = padding.calculateBottomPadding() + LocalBottomBarSpace.current + 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            item {
                Choice(stringResource(R.string.temperature), temperatureUnit.entries, settings.temperature, { if (it == temperatureUnit.Celsius) "°C" else "°F" }) { unit ->
                    onChange { it.SetTemperatureUnit(unit) }
                }
            }
            item {
                Choice(stringResource(R.string.wind), windUnit.entries, settings.wind, {
                    when (it) {
                        windUnit.KilometersPerHour -> "km/h"
                        windUnit.MilesPerHour -> "mph"
                        windUnit.MetersPerSecond -> "m/s"
                        windUnit.Knots -> "kn"
                    }
                }) { unit -> onChange { it.SetWindUnit(unit) } }
            }
            item {
                Choice(stringResource(R.string.precipitation), precipitationUnit.entries, settings.precipitation, { if (it == precipitationUnit.Millimeters) "mm" else "in" }) { unit ->
                    onChange { it.SetPrecipitationUnit(unit) }
                }
            }
            item {
                Choice(stringResource(R.string.theme), themeMode.entries, settings.theme, {
                    res.getString(
                        when (it) {
                            themeMode.System -> R.string.theme_system
                            themeMode.Light -> R.string.theme_light
                            themeMode.Dark -> R.string.theme_dark
                        },
                    )
                }) { mode -> onChange { it.SetTheme(mode) } }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item {
                    SegmentedListItem(
                        checked = settings.dynamicColor,
                        onCheckedChange = { enabled ->
                            haptics.Toggle(enabled)
                            onChange { it.SetDynamicColor(enabled) }
                        },
                        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        leadingContent = { Icon(painterResource(R.drawable.ic_sun), contentDescription = null) },
                        supportingContent = { Text(stringResource(R.string.dynamic_color_summary)) },
                        trailingContent = { Switch(checked = settings.dynamicColor, onCheckedChange = null) },
                    ) { Text(stringResource(R.string.dynamic_color)) }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle(stringResource(R.string.data_and_credits), Modifier.padding(horizontal = 8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        Credits.forEachIndexed { index, (what, who, url) ->
                            SegmentedListItem(
                                onClick = { uriHandler.openUri(url) },
                                shapes = ListItemDefaults.segmentedShapes(index = index, count = Credits.size),
                                colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                supportingContent = { Text(stringResource(who)) },
                            ) { Text(stringResource(what)) }
                        }
                    }
                    Text(
                        stringResource(R.string.privacy_note),
                        modifier = Modifier.padding(horizontal = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    val count = if (updates == null) 1 else 2
                    updates?.invoke(count)
                    SegmentedListItem(
                        onClick = onAbout,
                        shapes = ListItemDefaults.segmentedShapes(index = count - 1, count = count),
                        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        leadingContent = { Icon(painterResource(R.drawable.ic_info), contentDescription = null) },
                        supportingContent = { Text(stringResource(R.string.about_summary)) },
                        trailingContent = { Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null) },
                    ) { Text(stringResource(R.string.about)) }
                }
            }
        }
    }
}

@Composable
private fun <T> Choice(title: String, options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle(title, Modifier.padding(horizontal = 8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
            options.forEachIndexed { index, option ->
                ToggleButton(
                    checked = option == selected,
                    onCheckedChange = {
                        if (option != selected) haptics.Tick()
                        onSelect(option)
                    },
                    shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    },
                    modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
                ) { Text(label(option), maxLines = 1) }
            }
        }
    }
}
