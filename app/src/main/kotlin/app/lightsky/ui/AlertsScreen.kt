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
import app.lightsky.data.NextHourSummary
import app.lightsky.data.weatherReport

private val AlertTypes = listOf(
    Triple(R.drawable.ic_umbrella, "Rain starting soon", "Up to 60 min ahead, for your exact location"),
    Triple(R.drawable.ic_check, "Rain stopping", "When it is dry enough to head out"),
    Triple(R.drawable.ic_warning, "Severe weather", "Official warnings for your area"),
    Triple(R.drawable.ic_schedule, "Daily summary", "Every morning at 07:00"),
)

private val Sensitivities = listOf("Any rain", "Moderate", "Heavy only")

private val RecentAlerts = listOf(
    Triple(R.drawable.ic_check, "Rain stopped", "Today 09:32 · lasted 20 min"),
    Triple(R.drawable.ic_rainy, "Rain started", "Today 09:12 · light"),
    Triple(R.drawable.ic_thunderstorm, "Thunderstorm warning ended", "Yesterday 23:40"),
)

@Composable
fun AlertsScreen(report: weatherReport, onOpenRadar: () -> Unit, modifier: Modifier = Modifier) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val enabled = remember { mutableStateListOf(true, false, true, true) }
    var sensitivity by rememberSaveable { mutableIntStateOf(0) }
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text("Alerts") },
                subtitle = { Text(report.place) },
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
                    RainAlertCard(NextHourSummary(report.rainPerMinute), onOpenRadar)
                    WarningCard()
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle("Notify me about", Modifier.padding(horizontal = 8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        AlertTypes.forEachIndexed { index, (icon, title, summary) ->
                            SegmentedListItem(
                                checked = enabled[index],
                                onCheckedChange = { enabled[index] = it },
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
                                checked = sensitivity == index,
                                onCheckedChange = { sensitivity = index },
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
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionTitle("Recent", Modifier.padding(horizontal = 8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                        RecentAlerts.forEachIndexed { index, (icon, title, time) ->
                            SegmentedListItem(
                                shapes = ListItemDefaults.segmentedShapes(index = index, count = RecentAlerts.size),
                                colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                leadingContent = { Icon(painterResource(icon), contentDescription = null) },
                                supportingContent = { Text(time) },
                            ) {
                                Text(title)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RainAlertCard(summary: String, onOpenRadar: () -> Unit) {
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
                OutlinedButton(onClick = {}, shapes = ButtonDefaults.shapes()) {
                    Icon(painterResource(R.drawable.ic_snooze), contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                    Text("Snooze 1 h")
                }
            }
        }
    }
}

@Composable
private fun WarningCard() {
    Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.errorContainer) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp).semantics(mergeDescendants = true) {},
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(painterResource(R.drawable.ic_warning), contentDescription = "Warning")
            Column {
                Text("Thunderstorm warning", style = MaterialTheme.typography.titleMediumEmphasized)
                Text("Friday 18:00 to 23:00 · gusts up to 75 km/h", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
