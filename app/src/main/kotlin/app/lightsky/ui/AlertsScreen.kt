@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package app.lightsky.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.lazy.rememberLazyListState
import app.lightsky.domain.skyCondition
import app.lightsky.domain.forecast
import app.lightsky.domain.SkySceneAt
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import app.kit.ui.Banner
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
import androidx.compose.material3.Text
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
private val CardGuess = 200.dp
private val RowGuess = 88.dp
private val ChoiceGuess = 72.dp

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
    forecast: forecast? = null,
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
    val list = rememberLazyListState()
    val stages = rememberPageStages()
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            MediumFlexibleTopAppBar(
                title = { PageTitle(stringResource(R.string.alerts), Modifier.padding(start = 8.dp)) },
                subtitle = { Text(placeTitle, Modifier.padding(start = 8.dp)) },
                colors = TopAppBarDefaults.topAppBarColors(scrolledContainerColor = scheme.surface),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        if (!stages.started) return@Scaffold
        CompositionLocalProvider(LocalPageStages provides stages) {
            LazyColumn(
                state = list,
                cacheWindow = PreparedItems(list),
                contentPadding = PaddingValues(
                    start = SkyGutter,
                    top = padding.calculateTopPadding() + 8.dp,
                    end = SkyGutter,
                    bottom = padding.calculateBottomPadding() + LocalBottomBarSpace.current + 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(40.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        if (notificationsBlocked && anyOn) Banner(
                            text = stringResource(R.string.notifications_off_text),
                            icon = painterResource(R.drawable.ic_bell),
                            title = stringResource(R.string.notifications_off),
                            actionLabel = stringResource(R.string.allow_notifications),
                            onAction = onAllowNotifications,
                        )
                        nowcast?.let {
                            val next = NextHour(it.ratesMmPerHour)
                            val snoozedUntil = settings.snoozedUntil?.takeIf { until -> until.isAfter(now) }?.let { until -> ClockText(until, zone, is24Hour) }
                            Later(CardGuess) {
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
                        }
                        if (nowcast == null && loading) RainCardSkeleton()
                        alerts.forEach { Later(CardGuess) { WarningCard(it, forecast?.zone ?: zone, is24Hour, forecast, startOpen = it.uri == openAlert) } }
                    }
                }
                if (recent.isNotEmpty()) item {
                    Later(CardGuess) {
                        val today = now.atZone(zone).toLocalDate()
                        val shown = if (older) recent else recent.take(RecentLimit)
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionTitle(stringResource(R.string.recent))
                            shown.groupBy { it.time.atZone(zone).toLocalDate() }.values.forEach { day ->
                                Text(
                                    RelativeDay(res, day.first().time, zone, today),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = scheme.onSurfaceVariant,
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                                    day.forEachIndexed { index, sent ->
                                        SegmentedListItem(
                                            shapes = ListShapes(index, day.size),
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
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionTitle(stringResource(R.string.notify_me_about))
                        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                            AlertTypes.forEachIndexed { index, (icon, title, summary) ->
                                Later(RowGuess) {
                                    Column {
                                        val shapes = ListShapes(index, AlertTypes.size + if (settings.dailySummary) 1 else 0)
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
                                            trailingContent = { OnOffSwitch(enabled[index]) },
                                        ) {
                                            Text(stringResource(title))
                                        }
                                        if (index == 0) AnimatedVisibility(settings.rainStarting) {
                                            Surface(
                                                modifier = Modifier.padding(top = ListItemDefaults.SegmentedGap),
                                                shape = ListShape(1, AlertTypes.size),
                                                color = scheme.surfaceContainer,
                                            ) {
                                                Later(ChoiceGuess) {
                                                    ChoiceGroup(
                                                        Sensitivities,
                                                        selected = settings.sensitivity.ordinal,
                                                        onSelect = { onSettingsChange(settings.copy(sensitivity = rainSensitivity.entries[it])) },
                                                        description = stringResource(R.string.alert_me_for),
                                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
                                                    )
                                                }
                                            }
                                        }
                                        if (index == 3) AnimatedVisibility(settings.dailySummary) {
                                            Surface(
                                                modifier = Modifier.padding(top = ListItemDefaults.SegmentedGap),
                                                shape = ListShape(AlertTypes.size, AlertTypes.size + 1),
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
                }
                item {
                    Later(CardGuess) { ConditionAlerts(settings, units, hours, hoursZone, is24Hour, onSettingsChange) }
                }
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
        SectionTitle(stringResource(R.string.conditions))
        Text(stringResource(R.string.conditions_note), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            conditionKind.entries.forEach { kind ->
                val alert = settings.conditions.getValue(kind)
                val shapes = ListShapes(parts.indexOf(kind to false), parts.size)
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
                    trailingContent = { OnOffSwitch(alert.on) },
                ) { Text(stringResource(ConditionName(kind))) }
                AnimatedVisibility(alert.on) {
                    Surface(shape = ListShape(parts.indexOf(kind to true).coerceAtLeast(0), parts.size), color = scheme.surfaceContainer) {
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
private fun AllClearCard(placeTitle: String, onOpenRadar: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.extraLarge, color = scheme.surfaceContainer) {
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
    Surface(shape = MaterialTheme.shapes.extraLarge, color = scheme.primaryContainer) {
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
private fun WarningCard(alert: weatherAlert, zone: ZoneId, is24Hour: Boolean, forecast: forecast?, startOpen: Boolean = false) {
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
                .padding(8.dp)
                .animateContentSize(MaterialTheme.motionScheme.defaultSpatialSpec()),
        ) {
            Column(Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
            val shot = remember(alert, forecast) { forecast?.let { WarningShot(it, alert) } }
            if (shot != null) SkyPicture(shot, Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(20.dp)))
        }
    }
}

private val WorstFirst = listOf(
    skyCondition.Storm, skyCondition.HeavyRain, skyCondition.Snow, skyCondition.Sleet, skyCondition.Rain,
    skyCondition.Drizzle, skyCondition.Fog, skyCondition.Cloudy, skyCondition.PartlyCloudy, skyCondition.Clear,
)

fun WarningShot(forecast: forecast, alert: weatherAlert): skyShot? {
    val start = maxOf(alert.start ?: forecast.current.time, forecast.current.time)
    val end = alert.end?.takeIf { it.isAfter(start) } ?: start.plusSeconds(3600)
    val hours = forecast.hourly.filter { !it.time.isBefore(start.minusSeconds(1800)) && it.time.isBefore(end) }
    val day = forecast.daily.firstOrNull { it.date == start.atZone(forecast.zone).toLocalDate() }
    val condition = WorstFirst.firstOrNull { worst -> hours.any { it.condition == worst } } ?: day?.condition ?: return null
    val storm = condition == skyCondition.Storm
    return skyShot(SkySceneAt(forecast, start, condition, 0.0), horizon = 0.12f, glass = if (storm) 0f else null, flash = if (storm) 0.9f else 0f, drift = 7f)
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
