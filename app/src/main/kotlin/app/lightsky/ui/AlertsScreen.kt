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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.lightsky.R
import app.lightsky.domain.NextHourSummary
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
    Triple(R.drawable.ic_umbrella, "Rain starting soon", "Up to 60 min ahead, for your exact location"),
    Triple(R.drawable.ic_check, "Rain stopping", "When it is dry enough to head out"),
    Triple(R.drawable.ic_warning, "Severe weather", "Official warnings for your area"),
    Triple(R.drawable.ic_clock, "Daily summary", "Every morning at 07:00"),
)

private val Sensitivities = listOf("Any rain", "Moderate", "Heavy only")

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
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val enabled = listOf(settings.rainStarting, settings.rainStopping, settings.severeWeather, settings.dailySummary)
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val zone = ZoneId.systemDefault()
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text("Alerts") },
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
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    nowcast?.let { RainAlertCard(NextHourSummary(it.ratesMmPerHour), onOpenRadar, onSnooze) }
                    alerts.forEach { WarningCard(it, zone, is24Hour) }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle("Notify me about", Modifier.padding(horizontal = 8.dp))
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
                                supportingContent = { Text(summary) },
                                trailingContent = { Switch(checked = enabled[index], onCheckedChange = null) },
                            ) {
                                Text(title)
                            }
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle("Alert me for", Modifier.padding(horizontal = 8.dp))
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
                                Text(label, maxLines = 1)
                            }
                        }
                    }
                }
            }
            if (recent.isNotEmpty()) item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle("Recent", Modifier.padding(horizontal = 8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        recent.forEachIndexed { index, sent ->
                            SegmentedListItem(
                                shapes = ListItemDefaults.segmentedShapes(index = index, count = recent.size),
                                colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                leadingContent = { Icon(painterResource(KindIcon(sent.kind)), contentDescription = null) },
                                supportingContent = { Text("${RelativeDay(sent.time, zone, now.atZone(zone).toLocalDate())} ${ClockText(sent.time, zone, is24Hour)} · ${sent.detail}") },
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
                    Text("Rain alert", style = MaterialTheme.typography.labelLarge)
                    Text(summary, style = MaterialTheme.typography.headlineSmallEmphasized)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onOpenRadar, shapes = ButtonDefaults.shapes()) {
                    Icon(painterResource(R.drawable.ic_radar), contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                    Text("Open radar")
                }
                OutlinedButton(onClick = onSnooze, shapes = ButtonDefaults.shapes()) {
                    Icon(painterResource(R.drawable.ic_alarm_clock), contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                    Text("Snooze 1 h")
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
            Icon(painterResource(R.drawable.ic_warning), contentDescription = "Warning")
            Column {
                Text(alert.title, style = MaterialTheme.typography.titleMediumEmphasized)
                Text(listOfNotNull(AlertWindow(alert, zone, is24Hour), alert.description.ifBlank { null }).joinToString(" · "), style = MaterialTheme.typography.bodyMedium, maxLines = 3)
            }
        }
    }
}

private fun AlertWindow(alert: weatherAlert, zone: ZoneId, is24Hour: Boolean): String? {
    val start = alert.start ?: return alert.end?.let { "Until ${ClockText(it, zone, is24Hour)}" }
    val day = start.atZone(zone).dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())
    val end = alert.end?.let { " to ${ClockText(it, zone, is24Hour)}" }.orEmpty()
    return "$day ${ClockText(start, zone, is24Hour)}$end"
}
