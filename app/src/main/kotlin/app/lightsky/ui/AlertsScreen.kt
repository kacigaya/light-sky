@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.lightsky.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import android.content.res.Resources
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.lightsky.R
import app.lightsky.domain.NextHour
import app.lightsky.domain.nowcast
import app.lightsky.domain.alertKind
import app.lightsky.domain.alertSettings
import app.lightsky.domain.rainSensitivity
import app.lightsky.domain.sentAlert
import app.lightsky.domain.weatherAlert
import android.text.format.DateFormat
import androidx.compose.ui.platform.LocalContext
import java.time.Instant
import java.time.ZoneId

private val AlertTypes = listOf(
    Triple(R.drawable.ic_umbrella, R.string.alert_rain_starting, R.string.alert_rain_starting_summary),
    Triple(R.drawable.ic_check, R.string.alert_rain_stopping, R.string.alert_rain_stopping_summary),
    Triple(R.drawable.ic_warning, R.string.alert_severe, R.string.alert_severe_summary),
    Triple(R.drawable.ic_clock, R.string.alert_daily, R.string.alert_daily_summary),
)

private val Sensitivities = listOf(R.string.sensitivity_any, R.string.sensitivity_moderate, R.string.sensitivity_heavy)

private fun KindIcon(kind: alertKind) = when (kind) {
    alertKind.RainStarting -> R.drawable.ic_rain
    alertKind.RainStopping -> R.drawable.ic_check
    alertKind.Severe -> R.drawable.ic_warning
    alertKind.DailySummary -> R.drawable.ic_clock
}

@Composable
fun AlertsScreen(
    placeTitle: String,
    nowcast: nowcast?,
    alerts: List<weatherAlert>,
    settings: alertSettings,
    recent: List<sentAlert>,
    onSettingsChange: (alertSettings) -> Unit,
    onSnooze: () -> Unit,
    onOpenRadar: () -> Unit,
    now: Instant,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val enabled = listOf(settings.rainStarting, settings.rainStopping, settings.severeWeather, settings.dailySummary)
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val zone = ZoneId.systemDefault()
    val res = LocalResources.current
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text(stringResource(R.string.alerts)) },
                subtitle = { Text(placeTitle) },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                top = padding.calculateTopPadding() + 8.dp,
                end = 16.dp,
                bottom = padding.calculateBottomPadding() + LocalBottomBarSpace.current + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    nowcast?.let { RainAlertCard(NextHourText(res, NextHour(it.ratesMmPerHour)), onOpenRadar, onSnooze) }
                    if (nowcast == null && loading) RainCardSkeleton()
                    alerts.forEach { WarningCard(it, zone, is24Hour) }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle(stringResource(R.string.notify_me_about), Modifier.padding(horizontal = 8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        AlertTypes.forEachIndexed { index, (icon, title, summary) ->
                            SegmentedListItem(
                                checked = enabled[index],
                                onCheckedChange = { on ->
                                    onSettingsChange(
                                        when (index) {
                                            0 -> settings.copy(rainStarting = on)
                                            1 -> settings.copy(rainStopping = on)
                                            2 -> settings.copy(severeWeather = on)
                                            else -> settings.copy(dailySummary = on)
                                        },
                                    )
                                },
                                shapes = ListItemDefaults.segmentedShapes(index = index, count = AlertTypes.size),
                                colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                leadingContent = { Icon(painterResource(icon), contentDescription = null) },
                                supportingContent = { Text(stringResource(summary)) },
                                trailingContent = { Switch(checked = enabled[index], onCheckedChange = null) },
                            ) {
                                Text(stringResource(title))
                            }
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle(stringResource(R.string.alert_me_for), Modifier.padding(horizontal = 8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
                        Sensitivities.forEachIndexed { index, label ->
                            ToggleButton(
                                checked = settings.sensitivity.ordinal == index,
                                onCheckedChange = { onSettingsChange(settings.copy(sensitivity = rainSensitivity.entries[index])) },
                                shapes = when (index) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    Sensitivities.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                },
                                modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
                            ) {
                                Text(stringResource(label), maxLines = 1)
                            }
                        }
                    }
                }
            }
            if (recent.isNotEmpty()) item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle(stringResource(R.string.recent), Modifier.padding(horizontal = 8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        recent.forEachIndexed { index, sent ->
                            SegmentedListItem(
                                shapes = ListItemDefaults.segmentedShapes(index = index, count = recent.size),
                                colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                leadingContent = { Icon(painterResource(KindIcon(sent.kind)), contentDescription = null) },
                                supportingContent = { Text("${RelativeDay(res, sent.time, zone, now.atZone(zone).toLocalDate())} ${ClockText(sent.time, zone, is24Hour)} · ${sent.detail}") },
                            ) {
                                Text(sent.title)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RainAlertCard(summary: String, onOpenRadar: () -> Unit, onSnooze: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.extraLargeIncreased, color = scheme.tertiaryContainer) {
        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(
                    Modifier.size(64.dp).background(scheme.tertiary, MaterialShapes.Cookie9Sided.toShape()),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_umbrella), contentDescription = null, Modifier.size(32.dp), tint = scheme.onTertiary)
                }
                Column {
                    Text(stringResource(R.string.rain_alert), style = MaterialTheme.typography.labelLarge)
                    Text(summary, style = MaterialTheme.typography.headlineSmallEmphasized)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onOpenRadar, shapes = ButtonDefaults.shapes()) {
                    Icon(painterResource(R.drawable.ic_radar), contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.open_radar))
                }
                OutlinedButton(onClick = onSnooze, shapes = ButtonDefaults.shapes()) {
                    Icon(painterResource(R.drawable.ic_alarm_clock), contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.snooze_hour))
                }
            }
        }
    }
}

@Composable
private fun WarningCard(alert: weatherAlert, zone: ZoneId, is24Hour: Boolean) {
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.errorContainer) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp).semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(painterResource(R.drawable.ic_warning), contentDescription = stringResource(R.string.warning))
            Column {
                Text(alert.title, style = MaterialTheme.typography.titleMediumEmphasized)
                Text(listOfNotNull(AlertWindow(LocalResources.current, alert, zone, is24Hour), alert.description.ifBlank { null }).joinToString(" · "), style = MaterialTheme.typography.bodyMedium, maxLines = 3)
            }
        }
    }
}

private fun AlertWindow(res: Resources, alert: weatherAlert, zone: ZoneId, is24Hour: Boolean): String? {
    val start = alert.start ?: return alert.end?.let { res.getString(R.string.until, ClockText(it, zone, is24Hour)) }
    val day = start.atZone(zone).dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())
    val from = ClockText(start, zone, is24Hour)
    return alert.end?.let { res.getString(R.string.alert_window_range, day, from, ClockText(it, zone, is24Hour)) }
        ?: res.getString(R.string.alert_window, day, from)
}
