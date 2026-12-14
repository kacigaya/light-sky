@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.lightsky.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.nestedscroll.nestedScroll
import android.content.res.Resources
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.lightsky.R
import app.lightsky.domain.NextHour
import app.lightsky.domain.nowcast
import app.lightsky.domain.alertKind
import app.lightsky.domain.alertSettings
import app.lightsky.domain.alertSeverity
import app.lightsky.domain.rainSensitivity
import app.lightsky.domain.sentAlert
import app.lightsky.domain.weatherAlert
import android.text.format.DateFormat
import androidx.compose.ui.platform.LocalContext
import java.time.Instant
import java.time.ZoneId

private val AlertTypes = listOf(
    Triple(R.drawable.ic_umbrella, R.string.alert_rain_starting, R.string.alert_rain_starting_summary),
    Triple(R.drawable.ic_sun_cloud, R.string.alert_rain_stopping, R.string.alert_rain_stopping_summary),
    Triple(R.drawable.ic_warning, R.string.alert_severe, R.string.alert_severe_summary),
    Triple(R.drawable.ic_clock, R.string.alert_daily, R.string.alert_daily_summary),
)

private val Sensitivities = listOf(
    R.string.sensitivity_any to R.drawable.ic_drops_1,
    R.string.sensitivity_moderate to R.drawable.ic_drops_2,
    R.string.sensitivity_heavy to R.drawable.ic_drops_3,
)
private val SensitivityIconsWidth = 304.dp

private fun KindIcon(kind: alertKind) = when (kind) {
    alertKind.RainStarting -> R.drawable.ic_rain
    alertKind.RainStopping -> R.drawable.ic_sun_cloud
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
    val scheme = MaterialTheme.colorScheme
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
                    nowcast?.let {
                        RainAlertCard(
                            summary = NextHourText(res, NextHour(it.ratesMmPerHour)),
                            snoozedUntil = settings.snoozedUntil?.takeIf { until -> until.isAfter(now) }?.let { until -> ClockText(until, zone, is24Hour) },
                            onOpenRadar = onOpenRadar,
                            onSnooze = onSnooze,
                            onUndo = { onSettingsChange(settings.copy(snoozedUntil = null)) },
                        )
                    }
                    if (nowcast == null && loading) RainCardSkeleton()
                    alerts.forEach { WarningCard(it, zone, is24Hour) }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle(stringResource(R.string.notify_me_about), Modifier.padding(horizontal = 8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        AlertTypes.forEachIndexed { index, (icon, title, summary) ->
                            Column {
                                val shapes = ListItemDefaults.segmentedShapes(index = index, count = AlertTypes.size)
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
                                    shapes = shapes.copy(selectedShape = shapes.shape),
                                    colors = ListItemDefaults.segmentedColors(
                                        containerColor = scheme.surfaceContainer,
                                        selectedContainerColor = scheme.surfaceContainer,
                                        selectedContentColor = scheme.onSurface,
                                        selectedLeadingContentColor = scheme.onSurfaceVariant,
                                        selectedSupportingContentColor = scheme.onSurfaceVariant,
                                    ),
                                    leadingContent = { Icon(painterResource(icon), contentDescription = null) },
                                    supportingContent = { Text(stringResource(summary)) },
                                    trailingContent = { Switch(checked = enabled[index], onCheckedChange = null) },
                                ) {
                                    Text(stringResource(title))
                                }
                                if (index == 0) AnimatedVisibility(settings.rainStarting) {
                                    Surface(
                                        modifier = Modifier.padding(top = ListItemDefaults.SegmentedGap),
                                        shape = ListItemDefaults.segmentedShapes(index = 1, count = AlertTypes.size).shape,
                                        color = scheme.surfaceContainer,
                                    ) {
                                        SensitivityGroup(
                                            selected = settings.sensitivity,
                                            onSelect = { onSettingsChange(settings.copy(sensitivity = it)) },
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if (recent.isNotEmpty()) item {
                val today = now.atZone(zone).toLocalDate()
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle(stringResource(R.string.recent), Modifier.padding(horizontal = 8.dp))
                    recent.groupBy { it.time.atZone(zone).toLocalDate() }.values.forEach { day ->
                        Text(
                            RelativeDay(res, day.first().time, zone, today),
                            Modifier.padding(horizontal = 8.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.onSurfaceVariant,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                            day.forEachIndexed { index, sent ->
                                SegmentedListItem(
                                    shapes = ListItemDefaults.segmentedShapes(index = index, count = day.size),
                                    colors = ListItemDefaults.segmentedColors(containerColor = scheme.surfaceContainer),
                                    leadingContent = { Icon(painterResource(KindIcon(sent.kind)), contentDescription = null) },
                                    supportingContent = { Text("${ClockText(sent.time, zone, is24Hour)} · ${sent.detail}") },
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
}

@Composable
private fun SensitivityGroup(selected: rainSensitivity, onSelect: (rainSensitivity) -> Unit, modifier: Modifier = Modifier) {
    val group = stringResource(R.string.alert_me_for)
    BoxWithConstraints(modifier.semantics { contentDescription = group }) {
        val showIcons = maxWidth >= SensitivityIconsWidth * LocalDensity.current.fontScale
        Row(horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
            Sensitivities.forEachIndexed { index, (label, icon) ->
                ToggleButton(
                    checked = selected.ordinal == index,
                    onCheckedChange = { onSelect(rainSensitivity.entries[index]) },
                    shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        Sensitivities.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    },
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    colors = ToggleButtonDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
                    modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
                ) {
                    if (showIcons) {
                        Icon(painterResource(icon), contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                        Spacer(Modifier.size(6.dp))
                    }
                    Text(stringResource(label), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun RainAlertCard(summary: String, snoozedUntil: String?, onOpenRadar: () -> Unit, onSnooze: () -> Unit, onUndo: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.extraLargeIncreased, color = scheme.primaryContainer) {
        if (snoozedUntil != null) {
            Row(
                Modifier.fillMaxWidth().padding(start = 24.dp, top = 12.dp, end = 16.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(painterResource(R.drawable.ic_alarm_clock), contentDescription = null)
                Text(stringResource(R.string.snoozed_until, snoozedUntil), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                OutlinedButton(onClick = onUndo, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.undo)) }
            }
            return@Surface
        }
        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(
                    Modifier.size(64.dp).background(scheme.primary, MaterialShapes.Cookie9Sided.toShape()),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_umbrella), contentDescription = null, Modifier.size(32.dp), tint = scheme.onPrimary)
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
    val res = LocalResources.current
    var open by rememberSaveable(alert.uri) { mutableStateOf(false) }
    val turn by animateFloatAsState(if (open) 180f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "chevron")
    val headline = listOfNotNull(SeverityLabel(res, alert.severity), AlertWindow(res, alert, zone, is24Hour)).joinToString(" · ")
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.errorContainer) {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = stringResource(if (open) R.string.hide_details else R.string.show_details), role = Role.Button) { open = !open }
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Icon(painterResource(R.drawable.ic_warning), contentDescription = stringResource(R.string.warning))
                Column(Modifier.weight(1f)) {
                    Text(alert.title, style = MaterialTheme.typography.titleLargeEmphasized)
                    if (headline.isNotEmpty()) Text(headline, style = MaterialTheme.typography.bodyMedium)
                }
                Icon(painterResource(R.drawable.ic_chevron_down), contentDescription = null, Modifier.rotate(turn))
            }
            if (alert.description.isNotBlank()) {
                Text(alert.description, style = MaterialTheme.typography.bodyMedium, maxLines = if (open) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis)
            }
            if (open && alert.regions.isNotBlank()) {
                Text(stringResource(R.string.alert_area, alert.regions), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private fun SeverityLabel(res: Resources, severity: alertSeverity): String? = when (severity) {
    alertSeverity.Minor -> res.getString(R.string.severity_minor)
    alertSeverity.Moderate -> res.getString(R.string.severity_moderate)
    alertSeverity.Severe -> res.getString(R.string.severity_severe)
    alertSeverity.Extreme -> res.getString(R.string.severity_extreme)
    alertSeverity.Unknown -> null
}

private fun AlertWindow(res: Resources, alert: weatherAlert, zone: ZoneId, is24Hour: Boolean): String? {
    val start = alert.start ?: return alert.end?.let { res.getString(R.string.until, ClockText(it, zone, is24Hour)) }
    val day = start.atZone(zone).dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())
    val from = ClockText(start, zone, is24Hour)
    return alert.end?.let { res.getString(R.string.alert_window_range, day, from, ClockText(it, zone, is24Hour)) }
        ?: res.getString(R.string.alert_window, day, from)
}
