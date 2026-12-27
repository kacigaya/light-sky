@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.lightsky.ui

import java.util.Locale
import java.time.format.TextStyle
import app.lightsky.domain.StepLimit
import app.lightsky.domain.RuleOf
import app.lightsky.domain.NextCondition
import app.lightsky.domain.conditionAlert
import app.lightsky.domain.conditionKind
import app.lightsky.domain.hourForecast
import app.lightsky.domain.appSettings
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import android.content.res.Resources
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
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
import app.lightsky.domain.SummaryMinutes
import app.lightsky.domain.SummaryStepMinutes
import app.lightsky.domain.nextHour
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.style.TextAlign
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

private fun KindIcon(kind: alertKind) = when (kind) {
    alertKind.RainStarting -> R.drawable.ic_rain
    alertKind.RainStopping -> R.drawable.ic_sun_cloud
    alertKind.Severe -> R.drawable.ic_warning
    alertKind.DailySummary -> R.drawable.ic_clock
    alertKind.Condition -> R.drawable.ic_thermometer
}

private const val RecentLimit = 3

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
    notificationsBlocked: Boolean = false,
    onAllowNotifications: () -> Unit = {},
    openAlert: String? = null,
    units: appSettings = appSettings(),
    hours: List<hourForecast> = emptyList(),
    hoursZone: ZoneId = ZoneId.systemDefault(),
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val enabled = listOf(settings.rainStarting, settings.rainStopping, settings.severeWeather, settings.dailySummary)
    val anyOn = enabled.any { it } || settings.conditions.values.any { it.on }
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val zone = ZoneId.systemDefault()
    val res = LocalResources.current
    val scheme = MaterialTheme.colorScheme
    var older by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            MediumFlexibleTopAppBar(
                title = { PageTitle(stringResource(R.string.alerts)) },
                subtitle = { Text(placeTitle) },
                colors = TopAppBarDefaults.topAppBarColors(scrolledContainerColor = scheme.surface),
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
                    if (notificationsBlocked && anyOn) NotificationsOffCard(onAllowNotifications)
                    nowcast?.let {
                        val next = NextHour(it.ratesMmPerHour)
                        val snoozedUntil = settings.snoozedUntil?.takeIf { until -> until.isAfter(now) }?.let { until -> ClockText(until, zone, is24Hour) }
                        if (next == nextHour.dry && snoozedUntil == null && alerts.isEmpty()) {
                            AllClearCard(placeTitle, onOpenRadar)
                        } else {
                            RainAlertCard(
                                summary = NextHourText(res, next),
                                snoozedUntil = snoozedUntil,
                                onOpenRadar = onOpenRadar,
                                onSnooze = onSnooze,
                                onUndo = { onSettingsChange(settings.copy(snoozedUntil = null)) },
                            )
                        }
                    }
                    if (nowcast == null && loading) RainCardSkeleton()
                    alerts.forEach { WarningCard(it, zone, is24Hour, startOpen = it.uri == openAlert) }
                }
            }
            if (recent.isNotEmpty()) item {
                val today = now.atZone(zone).toLocalDate()
                val shown = if (older) recent else recent.take(RecentLimit)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle(stringResource(R.string.recent), Modifier.padding(horizontal = 8.dp))
                    shown.groupBy { it.time.atZone(zone).toLocalDate() }.values.forEach { day ->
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
                    if (recent.size > RecentLimit) {
                        OutlinedButton(onClick = {
                            older = !older
                            haptics.Toggle(older)
                        }, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(if (older) R.string.hide_older_alerts else R.string.show_older_alerts))
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle(stringResource(R.string.notify_me_about), Modifier.padding(horizontal = 8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        AlertTypes.forEachIndexed { index, (icon, title, summary) ->
                            Column {
                                val shapes = ListItemDefaults.segmentedShapes(index = index, count = AlertTypes.size + if (settings.dailySummary) 1 else 0)
                                SegmentedListItem(
                                    checked = enabled[index],
                                    onCheckedChange = { on ->
                                        haptics.Toggle(on)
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
                                    supportingContent = {
                                        Text(if (index == 3) stringResource(summary, MinuteText(settings.summaryMinute, is24Hour)) else stringResource(summary))
                                    },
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
                                        ChoiceGroup(
                                            Sensitivities,
                                            selected = settings.sensitivity.ordinal,
                                            onSelect = { onSettingsChange(settings.copy(sensitivity = rainSensitivity.entries[it])) },
                                            description = stringResource(R.string.alert_me_for),
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
                                        )
                                    }
                                }
                                if (index == 3) AnimatedVisibility(settings.dailySummary) {
                                    Surface(
                                        modifier = Modifier.padding(top = ListItemDefaults.SegmentedGap),
                                        shape = ListItemDefaults.segmentedShapes(index = AlertTypes.size, count = AlertTypes.size + 1).shape,
                                        color = scheme.surfaceContainer,
                                    ) {
                                        SummaryTime(settings.summaryMinute, is24Hour) {
                                            haptics.Tick()
                                            onSettingsChange(settings.copy(summaryMinute = it))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                ConditionAlerts(settings, units, hours, hoursZone, is24Hour, onSettingsChange)
            }
        }
    }
}

@Composable
private fun ConditionAlerts(settings: alertSettings, units: appSettings, hours: List<hourForecast>, zone: ZoneId, is24Hour: Boolean, onSettingsChange: (alertSettings) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val res = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val parts = conditionKind.entries.flatMap { kind -> listOf(kind to false) + if (settings.conditions.getValue(kind).on) listOf(kind to true) else emptyList() }
    val update = { kind: conditionKind, alert: conditionAlert -> onSettingsChange(settings.copy(conditions = settings.conditions + (kind to alert))) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle(stringResource(R.string.conditions), Modifier.padding(horizontal = 8.dp))
        Text(stringResource(R.string.conditions_note), Modifier.padding(horizontal = 8.dp), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            conditionKind.entries.forEach { kind ->
                val alert = settings.conditions.getValue(kind)
                val shapes = ListItemDefaults.segmentedShapes(index = parts.indexOf(kind to false), count = parts.size)
                SegmentedListItem(
                    checked = alert.on,
                    onCheckedChange = { on ->
                        haptics.Toggle(on)
                        update(kind, alert.copy(on = on))
                    },
                    shapes = shapes.copy(selectedShape = shapes.shape),
                    colors = ListItemDefaults.segmentedColors(
                        containerColor = scheme.surfaceContainer,
                        selectedContainerColor = scheme.surfaceContainer,
                        selectedContentColor = scheme.onSurface,
                        selectedLeadingContentColor = scheme.onSurfaceVariant,
                        selectedSupportingContentColor = scheme.onSurfaceVariant,
                    ),
                    leadingContent = { Icon(painterResource(ConditionKindIcon(kind)), contentDescription = null) },
                    supportingContent = { Text(ConditionLimitText(res, kind, alert.limit, units)) },
                    trailingContent = { Switch(checked = alert.on, onCheckedChange = null) },
                ) { Text(stringResource(ConditionName(kind))) }
                AnimatedVisibility(alert.on) {
                    Surface(shape = ListItemDefaults.segmentedShapes(index = parts.indexOf(kind to true).coerceAtLeast(0), count = parts.size).shape, color = scheme.surfaceContainer) {
                        Column(Modifier.padding(bottom = 12.dp)) {
                            LimitStepper(kind, alert.limit, units) {
                                haptics.Tick()
                                update(kind, alert.copy(limit = it))
                            }
                            val next = NextCondition(kind, alert.limit, hours)
                            Text(
                                next?.let {
                                    val date = it.time.atZone(zone).toLocalDate()
                                    val day = if (date == hours.first().time.atZone(zone).toLocalDate()) res.getString(R.string.today) else date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
                                    res.getString(R.string.condition_next, day, ClockText(it.time, zone, is24Hour), ConditionReading(res, kind, it, units))
                                } ?: res.getString(R.string.condition_not_soon),
                                Modifier.padding(start = 56.dp, end = 16.dp).semantics { liveRegion = LiveRegionMode.Polite },
                                style = MaterialTheme.typography.labelLarge,
                                color = scheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun ConditionKindIcon(kind: conditionKind) = when (kind) {
    conditionKind.Cold -> R.drawable.ic_snow
    conditionKind.HighUv -> R.drawable.ic_sun
    conditionKind.StrongWind -> R.drawable.ic_wind
}

@Composable
private fun LimitStepper(kind: conditionKind, limit: Int, units: appSettings, onChange: (Int) -> Unit) {
    val range = RuleOf(kind).range
    Row(
        Modifier.fillMaxWidth().padding(start = 56.dp, top = 8.dp, end = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.limit), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FilledTonalIconButton(onClick = { onChange(StepLimit(kind, limit, -1)) }, enabled = limit > range.first, shapes = IconButtonDefaults.shapes()) {
            Icon(painterResource(R.drawable.ic_minus), contentDescription = stringResource(R.string.lower_limit))
        }
        Text(
            ConditionLimitValue(kind, limit, units),
            Modifier.widthIn(min = 72.dp).semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.titleMediumEmphasized,
            textAlign = TextAlign.Center,
        )
        FilledTonalIconButton(onClick = { onChange(StepLimit(kind, limit, 1)) }, enabled = limit < range.last, shapes = IconButtonDefaults.shapes()) {
            Icon(painterResource(R.drawable.ic_plus), contentDescription = stringResource(R.string.raise_limit))
        }
    }
}

@Composable
private fun SummaryTime(minute: Int, is24Hour: Boolean, onChange: (Int) -> Unit) {
    val time = MinuteText(minute, is24Hour)
    Row(
        Modifier.fillMaxWidth().padding(start = 56.dp, top = 8.dp, end = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.send_at), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FilledTonalIconButton(onClick = { onChange(minute - SummaryStepMinutes) }, enabled = minute - SummaryStepMinutes in SummaryMinutes, shapes = IconButtonDefaults.shapes()) {
            Icon(painterResource(R.drawable.ic_minus), contentDescription = stringResource(R.string.summary_earlier))
        }
        Text(
            time,
            Modifier.widthIn(min = 64.dp).semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.titleMediumEmphasized,
            textAlign = TextAlign.Center,
        )
        FilledTonalIconButton(onClick = { onChange(minute + SummaryStepMinutes) }, enabled = minute + SummaryStepMinutes in SummaryMinutes, shapes = IconButtonDefaults.shapes()) {
            Icon(painterResource(R.drawable.ic_plus), contentDescription = stringResource(R.string.summary_later))
        }
    }
}

@Composable
private fun NotificationsOffCard(onAllow: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.extraLargeIncreased, color = scheme.tertiaryContainer, contentColor = scheme.onTertiaryContainer) {
        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Icon(painterResource(R.drawable.ic_bell), contentDescription = null, Modifier.size(28.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.notifications_off), style = MaterialTheme.typography.titleMediumEmphasized)
                    Text(stringResource(R.string.notifications_off_text), style = MaterialTheme.typography.bodyMedium)
                }
            }
            Button(
                onClick = onAllow,
                shapes = ButtonDefaults.shapes(),
                colors = ButtonDefaults.buttonColors(containerColor = scheme.tertiary, contentColor = scheme.onTertiary),
                modifier = Modifier.padding(start = 44.dp),
            ) {
                Text(stringResource(R.string.allow_notifications))
            }
        }
    }
}

@Composable
private fun AllClearCard(placeTitle: String, onOpenRadar: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.extraLargeIncreased, color = scheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(
                    Modifier.size(64.dp).background(scheme.secondaryContainer, MaterialShapes.Cookie9Sided.toShape()),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_check), contentDescription = null, Modifier.size(32.dp), tint = scheme.onSecondaryContainer)
                }
                Column {
                    Text(stringResource(R.string.all_clear), style = MaterialTheme.typography.headlineSmallEmphasized)
                    Text(stringResource(R.string.all_clear_text, placeTitle), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                }
            }
            OutlinedButton(onClick = onOpenRadar, shapes = ButtonDefaults.shapes()) {
                Icon(painterResource(R.drawable.ic_radar), contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.open_radar))
            }
        }
    }
}

@Composable
private fun RainAlertCard(summary: String, snoozedUntil: String?, onOpenRadar: () -> Unit, onSnooze: () -> Unit, onUndo: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    Surface(shape = MaterialTheme.shapes.extraLargeIncreased, color = scheme.primaryContainer) {
        if (snoozedUntil != null) {
            Row(
                Modifier.fillMaxWidth().padding(start = 24.dp, top = 12.dp, end = 16.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(painterResource(R.drawable.ic_alarm_clock), contentDescription = null)
                Text(stringResource(R.string.snoozed_until, snoozedUntil), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                OutlinedButton(onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onUndo()
                }, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.undo)) }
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
                OutlinedButton(onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onSnooze()
                }, shapes = ButtonDefaults.shapes()) {
                    Icon(painterResource(R.drawable.ic_alarm_clock), contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.snooze_hour))
                }
            }
        }
    }
}

@Composable
private fun WarningCard(alert: weatherAlert, zone: ZoneId, is24Hour: Boolean, startOpen: Boolean = false) {
    val res = LocalResources.current
    var open by rememberSaveable(alert.uri) { mutableStateOf(startOpen) }
    val haptics = LocalHapticFeedback.current
    val turn = animateFloatAsState(if (open) 180f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "chevron")
    val headline = remember(res, alert, zone, is24Hour) { listOfNotNull(SeverityLabel(res, alert.severity), AlertWindow(res, alert, zone, is24Hour)).joinToString(" · ") }
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.errorContainer) {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable(onClickLabel = stringResource(if (open) R.string.hide_details else R.string.show_details), role = Role.Button) {
                    open = !open
                    haptics.Toggle(open)
                }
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
                Icon(painterResource(R.drawable.ic_chevron_down), contentDescription = null, Modifier.graphicsLayer { rotationZ = turn.value })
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

fun SeverityLabel(res: Resources, severity: alertSeverity): String? = when (severity) {
    alertSeverity.Minor -> res.getString(R.string.severity_minor)
    alertSeverity.Moderate -> res.getString(R.string.severity_moderate)
    alertSeverity.Severe -> res.getString(R.string.severity_severe)
    alertSeverity.Extreme -> res.getString(R.string.severity_extreme)
    alertSeverity.Unknown -> null
}

fun AlertWindow(res: Resources, alert: weatherAlert, zone: ZoneId, is24Hour: Boolean): String? {
    val start = alert.start ?: return alert.end?.let { res.getString(R.string.until, ClockText(it, zone, is24Hour)) }
    val day = start.atZone(zone).dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())
    val from = ClockText(start, zone, is24Hour)
    return alert.end?.let { res.getString(R.string.alert_window_range, day, from, ClockText(it, zone, is24Hour)) }
        ?: res.getString(R.string.alert_window, day, from)
}
