@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package app.lightsky.ui

import androidx.compose.material3.SheetValue
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.Alignment
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.Row
import java.time.LocalDate
import app.lightsky.domain.LikelyRainPercent
import app.lightsky.domain.forecast
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import app.lightsky.R
import app.lightsky.domain.appSettings
import app.lightsky.domain.place
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

private const val SearchDelayMillis = 300L

@Composable
fun PlacesScreen(
    settings: appSettings,
    results: List<place>,
    onSearch: (String) -> Unit,
    onChoose: (place?) -> Unit,
    onRemove: (place) -> Unit,
    onBack: () -> Unit,
    searching: Boolean = false,
    forecastFor: (place?) -> forecast? = { null },
    onOpenDay: (place?, LocalDate) -> Unit = { _, _ -> },
) {
    val text = rememberTextFieldState()
    var typing by remember { mutableStateOf(false) }
    LaunchedEffect(text) {
        snapshotFlow { text.text.toString() }.collectLatest {
            typing = it.isNotBlank()
            delay(SearchDelayMillis)
            onSearch(it)
            typing = false
        }
    }
    val query = text.text.isNotBlank()
    val loading = searching || typing
    Scaffold(
        topBar = {
            TopAppBar(
                title = { PageTitle(stringResource(R.string.places)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back)) }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.imePadding(),
            contentPadding = PaddingValues(start = 16.dp, top = padding.calculateTopPadding(), end = 16.dp, bottom = padding.calculateBottomPadding() + LocalBottomBarSpace.current + 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            item {
                val searchLabel = stringResource(R.string.search_city)
                val searchColors = SearchBarDefaults.colors()
                TextField(
                    state = text,
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = searchLabel },
                    placeholder = { Text(searchLabel) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = { onSearch(text.text.toString()) },
                    shape = SearchBarDefaults.inputFieldShape,
                    colors = searchColors.inputFieldColors.copy(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                )
            }
            if (query) {
                item {
                    PlaceGroup(stringResource(if (results.isEmpty() && !loading) R.string.no_matches else R.string.results)) {
                        if (loading) Skeleton { ListSkeleton(3, title = false) }
                        else results.forEachIndexed { index, place ->
                            PlaceRow(place, index, results.size, selected = false, icon = R.drawable.ic_pin, onClick = { onChoose(place) })
                        }
                    }
                }
            } else {
                item { SavedPlaces(settings, onChoose, onRemove, forecastFor = forecastFor, onOpenDay = onOpenDay) }
                item {
                    Text(
                        stringResource(R.string.search_privacy),
                        modifier = Modifier.padding(horizontal = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedPlaces(
    settings: appSettings,
    onChoose: (place?) -> Unit,
    onRemove: ((place) -> Unit)?,
    container: Color = MaterialTheme.colorScheme.surfaceContainer,
    forecastFor: (place?) -> forecast? = { null },
    onOpenDay: (place?, LocalDate) -> Unit = { _, _ -> },
) {
    PlaceGroup(stringResource(R.string.your_places)) {
        val count = settings.savedPlaces.size + 1
        SegmentedListItem(
            selected = settings.selectedPlace == null,
            onClick = { onChoose(null) },
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = count),
            colors = ListItemDefaults.segmentedColors(containerColor = container),
            leadingContent = { Icon(painterResource(R.drawable.ic_location_arrow), contentDescription = null) },
            supportingContent = { WithDays(stringResource(R.string.approximate_location), null, forecastFor(null), settings) { onOpenDay(null, it) } },
        ) { Text(stringResource(R.string.current_location)) }
        settings.savedPlaces.forEachIndexed { index, place ->
            PlaceRow(
                place,
                index + 1,
                count,
                selected = settings.selectedPlace == place,
                icon = R.drawable.ic_pin,
                onClick = { onChoose(place) },
                onRemove = onRemove?.let { { it(place) } },
                container = container,
                supporting = { WithDays(place.region, place.name, forecastFor(place), settings) { onOpenDay(place, it) } },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaceSheet(settings: appSettings, onChoose: (place?) -> Unit, onSearch: () -> Unit, onDismiss: () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close = { then: () -> Unit ->
        scope.launch { sheet.hide() }.invokeOnCompletion {
            onDismiss()
            then()
        }
    }
    if (sheet.targetValue != SheetValue.Hidden) RecedePage()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SavedPlaces(settings, onChoose = { place -> close { onChoose(place) } }, onRemove = null, container = MaterialTheme.colorScheme.surfaceContainerHighest)
            FilledTonalButton(onClick = { close(onSearch) }, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Icon(painterResource(R.drawable.ic_search), contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.search_city))
            }
        }
    }
}

@Composable
private fun PlaceGroup(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle(title, Modifier.padding(horizontal = 8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) { content() }
    }
}

@Composable
private fun PlaceRow(
    place: place,
    index: Int,
    count: Int,
    selected: Boolean,
    icon: Int,
    onClick: () -> Unit,
    onRemove: (() -> Unit)? = null,
    container: Color = MaterialTheme.colorScheme.surfaceContainer,
    supporting: (@Composable () -> Unit)? = place.region?.let { { Text(it) } },
) {
    val haptics = LocalHapticFeedback.current
    SegmentedListItem(
        selected = selected,
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = ListItemDefaults.segmentedColors(containerColor = container),
        leadingContent = { Icon(painterResource(icon), contentDescription = null) },
        supportingContent = supporting,
        trailingContent = onRemove?.let {
            {
                IconButton(onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    it()
                }) {
                    Icon(painterResource(R.drawable.ic_trash), contentDescription = stringResource(R.string.remove_place, place.name))
                }
            }
        },
    ) { Text(place.name) }
}

private const val RibbonDays = 5

@Composable
private fun WithDays(text: String?, name: String?, forecast: forecast?, settings: appSettings, onOpenDay: (LocalDate) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        text?.let { Text(it) }
        forecast?.let { DayRibbon(name, it, settings, onOpenDay) }
    }
}

@Composable
private fun DayRibbon(name: String?, forecast: forecast, settings: appSettings, onOpenDay: (LocalDate) -> Unit) {
    val res = LocalResources.current
    val scheme = MaterialTheme.colorScheme
    val today = forecast.current.time.atZone(forecast.zone).toLocalDate()
    val title = name ?: stringResource(R.string.current_location)
    val morph = LocalDayMorph.current
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        forecast.daily.take(RibbonDays).forEach { day ->
            val wet = day.precipitationProbability >= LikelyRainPercent
            val label = DayText(res, day.date, today)
            val description = stringResource(
                R.string.place_day_description,
                title,
                label,
                ConditionLabel(res, day.condition, true),
                FormatTemperature(day.maxC, settings.temperature),
                FormatTemperature(day.minC, settings.temperature),
                day.precipitationProbability,
            )
            Surface(
                onClick = {
                    morph?.Open(title to day.date)
                    onOpenDay(day.date)
                },
                modifier = Modifier.weight(1f).DayOrigin(morph, title to day.date).clearAndSetSemantics {
                    contentDescription = description
                    role = Role.Button
                },
                shape = MaterialTheme.shapes.small,
                color = scheme.surface,
            ) {
                Column(Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    Icon(painterResource(ConditionIcon(day.condition)), contentDescription = null, Modifier.size(20.dp))
                    Text(FormatTemperature(day.maxC, settings.temperature), style = MaterialTheme.typography.titleSmallEmphasized)
                    Text(
                        if (wet) "${day.precipitationProbability}%" else FormatTemperature(day.minC, settings.temperature),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (wet) scheme.primary else scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
