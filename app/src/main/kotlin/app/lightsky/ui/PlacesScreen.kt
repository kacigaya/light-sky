@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package app.lightsky.ui

import app.lightsky.domain.SkySceneAt
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.BorderStroke
import app.kit.ui.SearchField
import app.kit.ui.Skeleton
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import app.lightsky.R
import app.lightsky.domain.appSettings
import app.lightsky.domain.place
import kotlinx.coroutines.delay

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
    var text by rememberSaveable { mutableStateOf("") }
    var searched by remember { mutableStateOf("") }
    LaunchedEffect(text) {
        delay(SearchDelayMillis)
        onSearch(text)
        searched = text
    }
    val query = text.isNotBlank()
    val loading = searching || searched != text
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
            contentPadding = PaddingValues(start = SkyGutter, top = padding.calculateTopPadding() + 8.dp, end = SkyGutter, bottom = padding.calculateBottomPadding() + LocalBottomBarSpace.current + 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                SearchField(
                    query = text,
                    onQueryChange = { text = it },
                    label = stringResource(R.string.search_city),
                    icon = painterResource(R.drawable.ic_search),
                    clearLabel = stringResource(R.string.clear_search),
                    clearIcon = painterResource(R.drawable.ic_close),
                )
            }
            if (query) {
                item {
                    PlaceGroup(stringResource(if (results.isEmpty() && !loading) R.string.no_matches else R.string.results)) {
                        if (loading) Skeleton(stringResource(R.string.loading)) { ListSkeleton(3, title = false) }
                        else results.forEachIndexed { index, place ->
                            PlaceRow(place, index, results.size, selected = false, icon = R.drawable.ic_pin, onClick = { onChoose(place) })
                        }
                    }
                }
            } else {
                item { SectionTitle(stringResource(R.string.your_places)) }
                items(listOf<place?>(null) + settings.savedPlaces, key = { it?.point?.toString() ?: "here" }) { place ->
                    PlaceCard(place, settings.selectedPlace == place, forecastFor(place), settings, onChoose = { onChoose(place) }, onRemove = place?.let { { onRemove(it) } }) { onOpenDay(place, it) }
                }
                item {
                    Text(
                        stringResource(R.string.search_privacy),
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
    container: Color,
) {
    PlaceGroup(stringResource(R.string.your_places)) {
        val count = settings.savedPlaces.size + 1
        SegmentedListItem(
            selected = settings.selectedPlace == null,
            onClick = { onChoose(null) },
            shapes = ListShapes(0, count),
            colors = ListItemDefaults.segmentedColors(containerColor = container),
            leadingContent = { Icon(painterResource(R.drawable.ic_location_arrow), contentDescription = null) },
            supportingContent = { Text(stringResource(R.string.approximate_location)) },
        ) { Text(stringResource(R.string.current_location)) }
        settings.savedPlaces.forEachIndexed { index, place ->
            PlaceRow(
                place,
                index + 1,
                count,
                selected = settings.selectedPlace == place,
                icon = R.drawable.ic_pin,
                onClick = { onChoose(place) },
                container = container,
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
            SavedPlaces(settings, onChoose = { place -> close { onChoose(place) } }, container = MaterialTheme.colorScheme.surfaceContainerHighest)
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
        SectionTitle(title)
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
    container: Color = MaterialTheme.colorScheme.surfaceContainer,
) {
    SegmentedListItem(
        selected = selected,
        onClick = onClick,
        shapes = ListShapes(index, count),
        colors = ListItemDefaults.segmentedColors(containerColor = container),
        leadingContent = { Icon(painterResource(icon), contentDescription = null) },
        supportingContent = place.region?.let { { Text(it) } },
    ) { Text(place.name) }
}

private const val RibbonDays = 5

private val PlacePicture = 112.dp

@Composable
private fun PlaceCard(place: place?, selected: Boolean, forecast: forecast?, settings: appSettings, onChoose: () -> Unit, onRemove: (() -> Unit)?, onOpenDay: (LocalDate) -> Unit) {
    val res = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    val name = place?.name ?: stringResource(R.string.current_location)
    val current = forecast?.current
    Surface(shape = MaterialTheme.shapes.extraLarge, color = scheme.surfaceContainer, border = if (selected) BorderStroke(3.dp, scheme.primary) else null) {
        Column {
            Box(Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton, onClick = onChoose)) {
                if (forecast != null) {
                    val shot = remember(forecast) {
                        skyShot(SkySceneAt(forecast, forecast.current.time, forecast.current.condition, 0.0), horizon = 0.16f, sunX = 0.1f, sunY = 0.1f, textBottom = 0.23f, drift = (forecast.point.longitude.mod(10.0)).toFloat())
                    }
                    SkyPicture(shot, Modifier.matchParentSize())
                }
                CompositionLocalProvider(LocalContentColor provides if (forecast != null) Color.White else scheme.onSurface) {
                    Row(Modifier.heightIn(min = PlacePicture).padding(start = 24.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(name, style = MaterialTheme.typography.headlineSmallEmphasized, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                listOfNotNull(place?.region ?: stringResource(R.string.approximate_location).takeIf { current == null }, current?.let { ConditionLabel(res, it.condition, it.isDay) }).joinToString(" · "),
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (current != null) Text(FormatTemperature(current.temperatureC, settings.temperature), Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.displayMediumEmphasized, maxLines = 1)
                        if (onRemove != null) IconButton(onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                            onRemove()
                        }) { Icon(painterResource(R.drawable.ic_trash), contentDescription = stringResource(R.string.remove_place, name)) }
                    }
                }
            }
            forecast?.let { DayRibbon(place?.name, it, settings, onOpenDay) }
        }
    }
}

@Composable
private fun DayRibbon(name: String?, forecast: forecast, settings: appSettings, onOpenDay: (LocalDate) -> Unit) {
    val res = LocalResources.current
    val scheme = MaterialTheme.colorScheme
    val today = forecast.current.time.atZone(forecast.zone).toLocalDate()
    val title = name ?: stringResource(R.string.current_location)
    val morph = LocalDayMorph.current
    Row(Modifier.padding(horizontal = 8.dp, vertical = 12.dp)) {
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
                shape = MaterialTheme.shapes.large,
                color = scheme.surfaceContainer,
            ) {
                Column(Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    Icon(painterResource(ConditionIcon(day.condition)), contentDescription = null, Modifier.size(20.dp))
                    Text(FormatTemperature(day.maxC, settings.temperature), style = MaterialTheme.typography.titleSmallEmphasized)
                    Text(FormatTemperature(day.minC, settings.temperature), style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                    Text(
                        "${day.precipitationProbability}%",
                        style = if (wet) MaterialTheme.typography.labelMediumEmphasized else MaterialTheme.typography.labelMedium,
                        color = if (wet) scheme.primary else scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
