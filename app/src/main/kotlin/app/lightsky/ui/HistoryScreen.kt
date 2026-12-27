package app.lightsky.ui

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.lightsky.R
import app.lightsky.domain.appSettings
import app.lightsky.domain.climateNormal
import app.lightsky.domain.pastDay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private const val ArchiveDelayDays = 5L
private const val EarliestYear = 1940

data class historyState(
    val date: LocalDate,
    val day: pastDay? = null,
    val normal: climateNormal? = null,
    val loading: Boolean = false,
    val failed: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HistoryScreen(
    state: historyState,
    settings: appSettings,
    placeTitle: String,
    latest: LocalDate,
    onPick: (LocalDate) -> Unit,
    onBack: () -> Unit,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val locale = LocalConfiguration.current.locales[0]
    val dateText = state.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))
    Scaffold(
        topBar = {
            TopAppBar(
                title = { PageTitle(stringResource(R.string.past_weather)) },
                subtitle = { Text(placeTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back)) }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, top = padding.calculateTopPadding() + 8.dp, end = 16.dp, bottom = padding.calculateBottomPadding() + LocalBottomBarSpace.current + 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Button(onClick = { picking = true }, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth()) {
                    Icon(painterResource(R.drawable.ic_calendar), contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                    Text(dateText)
                }
            }
            item {
                when {
                    state.loading -> PastDaySkeleton()
                    state.day != null -> PastDayCard(state.day, settings)
                    state.failed -> Text(
                        pluralStringResource(R.plurals.history_no_data, ArchiveDelayDays.toInt(), ArchiveDelayDays),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
            }
            state.normal?.let { normal ->
                item { NormalCard(normal, state.day?.maxC, settings.temperature, forecastLowC = state.day?.minC) }
            }
            item {
                Text(
                    pluralStringResource(R.plurals.history_source, ArchiveDelayDays.toInt(), EarliestYear, ArchiveDelayDays),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
        }
    }
    if (picking) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.date.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
            yearRange = EarliestYear..latest.year,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) =
                    !Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate().isAfter(latest)
            },
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                        onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    picking = false
                }) { Text(stringResource(R.string.show)) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(pickerState) }
    }
}

@Composable
private fun PastDayCard(day: pastDay, settings: appSettings) {
    Row(Modifier.padding(horizontal = 8.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "${FormatTemperature(day.maxC, settings.temperature)} / ${FormatTemperature(day.minC, settings.temperature)}",
                style = MaterialTheme.typography.displaySmallEmphasized,
            )
            Text(ConditionLabel(LocalResources.current, day.condition, true), style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(R.string.precipitation_amount, FormatPrecipitation(day.precipitationMm, settings.precipitation)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HeroIcon(day.condition, true, Modifier.size(104.dp))
    }
}
