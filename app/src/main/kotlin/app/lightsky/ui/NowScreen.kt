package app.lightsky.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.lightsky.R
import app.lightsky.data.NextHourSummary
import app.lightsky.data.dayForecast
import app.lightsky.data.hourForecast
import app.lightsky.data.weatherDetail
import app.lightsky.data.weatherReport

@Composable
fun NowScreen(report: weatherReport, modifier: Modifier = Modifier) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(painterResource(R.drawable.ic_near_me), contentDescription = "Current location", Modifier.size(20.dp))
                        Text(report.place)
                    }
                },
                subtitle = { Text(report.updated) },
                actions = {
                    IconButton(onClick = {}) {
                        Icon(painterResource(R.drawable.ic_search), contentDescription = "Search places")
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        val gutter = Modifier.padding(horizontal = 16.dp)
        LazyColumn(
            contentPadding = PaddingValues(top = padding.calculateTopPadding() + 8.dp, bottom = padding.calculateBottomPadding() + 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            item { CurrentConditions(report, gutter.padding(horizontal = 8.dp)) }
            item { NextHourCard(report.rainPerMinute, gutter) }
            item { HourlyStrip(report.hourly) }
            item { DetailGrid(report, gutter) }
            item { WeekList(report.daily, gutter) }
        }
    }
}

@Composable
private fun CurrentConditions(report: weatherReport, modifier: Modifier = Modifier) {
    val today = report.daily.first()
    Row(modifier.fillMaxWidth().semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("${report.temperature}°", style = MaterialTheme.typography.displayLargeEmphasized)
            Text(report.condition.label, style = MaterialTheme.typography.titleLarge)
            Text(
                "Feels like ${report.feelsLike}° · High ${today.high}° · Low ${today.low}°",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ConditionBadge(report.condition, Modifier.size(112.dp))
    }
}

@Composable
private fun NextHourCard(rainPerMinute: List<Float>, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLargeIncreased,
        color = MaterialTheme.colorScheme.primaryContainer,
    ) {
        Column(Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(R.drawable.ic_umbrella), contentDescription = null, Modifier.size(20.dp))
                Text("Next hour", style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(12.dp))
            Text(NextHourSummary(rainPerMinute), style = MaterialTheme.typography.headlineMediumEmphasized)
            Spacer(Modifier.height(20.dp))
            PrecipitationGraph(rainPerMinute, Modifier.fillMaxWidth().height(132.dp))
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("Now", "15", "30", "45", "60 min").forEach {
                    Text(it, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun HourlyStrip(hours: List<hourForecast>) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Today", Modifier.padding(horizontal = 24.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(hours) { index, hour -> HourChip(hour, current = index == 0) }
        }
    }
}

@Composable
private fun HourChip(hour: hourForecast, current: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        shape = if (current) CircleShape else MaterialTheme.shapes.largeIncreased,
        color = if (current) scheme.primary else scheme.surfaceContainer,
    ) {
        Column(
            Modifier.widthIn(min = 64.dp).padding(horizontal = 12.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(hour.label, style = MaterialTheme.typography.labelLarge)
            Icon(painterResource(ConditionIcon(hour.condition)), contentDescription = hour.condition.label, Modifier.size(24.dp))
            Text("${hour.temperature}°", style = MaterialTheme.typography.titleMediumEmphasized)
            Text(
                "${hour.rainChance}%",
                style = MaterialTheme.typography.labelMedium,
                color = when {
                    current -> LocalContentColor.current
                    hour.rainChance >= 30 -> scheme.primary
                    else -> scheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun DetailGrid(report: weatherReport, modifier: Modifier = Modifier) {
    val rows = listOf(
        listOf(R.drawable.ic_air to report.wind, R.drawable.ic_humidity_percentage to report.humidity),
        listOf(R.drawable.ic_sunny to report.uvIndex, R.drawable.ic_visibility to report.visibility),
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (icon, detail) -> DetailTile(icon, detail, Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
}

@Composable
private fun DetailTile(icon: Int, detail: weatherDetail, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.largeIncreased,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(icon), contentDescription = null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(detail.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(detail.value, style = MaterialTheme.typography.titleLargeEmphasized)
            Text(detail.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun WeekList(days: List<dayForecast>, modifier: Modifier = Modifier) {
    val weekLow = days.minOf { it.low }
    val weekHigh = days.maxOf { it.high }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Next 7 days", Modifier.padding(horizontal = 8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            days.forEachIndexed { index, day ->
                SegmentedListItem(
                    onClick = {},
                    shapes = ListItemDefaults.segmentedShapes(index = index, count = days.size),
                    colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    leadingContent = {
                        Icon(painterResource(ConditionIcon(day.condition)), contentDescription = day.condition.label)
                    },
                    supportingContent = { Text(day.summary) },
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "${day.low}°",
                                modifier = Modifier.widthIn(min = 28.dp),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                            )
                            TemperatureRangeBar(day.low, day.high, weekLow, weekHigh, Modifier.width(72.dp))
                            Text(
                                "${day.high}°",
                                modifier = Modifier.widthIn(min = 28.dp),
                                style = MaterialTheme.typography.bodyLargeEmphasized,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    },
                ) {
                    Text(day.day)
                }
            }
        }
    }
}
