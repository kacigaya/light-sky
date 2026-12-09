package app.lightsky.ui

import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSearchBarState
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
) {
    val text = rememberTextFieldState()
    val searchState = rememberSearchBarState()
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
                title = { Text(stringResource(R.string.places)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back)) }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, top = padding.calculateTopPadding(), end = 16.dp, bottom = padding.calculateBottomPadding() + LocalBottomBarSpace.current + 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            item {
                SearchBar(
                    state = searchState,
                    inputField = {
                        SearchBarDefaults.InputField(
                            textFieldState = text,
                            searchBarState = searchState,
                            onSearch = onSearch,
                            placeholder = { Text(stringResource(R.string.search_city)) },
                            leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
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
                item { SavedPlaces(settings, onChoose, onRemove) }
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
private fun SavedPlaces(settings: appSettings, onChoose: (place?) -> Unit, onRemove: ((place) -> Unit)?, container: Color = MaterialTheme.colorScheme.surfaceContainer) {
    PlaceGroup(stringResource(R.string.your_places)) {
        val count = settings.savedPlaces.size + 1
        SegmentedListItem(
            selected = settings.selectedPlace == null,
            onClick = { onChoose(null) },
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = count),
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
                onRemove = onRemove?.let { { it(place) } },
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
) {
    SegmentedListItem(
        selected = selected,
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = ListItemDefaults.segmentedColors(containerColor = container),
        leadingContent = { Icon(painterResource(icon), contentDescription = null) },
        supportingContent = place.region?.let { { Text(it) } },
        trailingContent = onRemove?.let {
            {
                IconButton(onClick = it) {
                    Icon(painterResource(R.drawable.ic_trash), contentDescription = stringResource(R.string.remove_place, place.name))
                }
            }
        },
    ) { Text(place.name) }
}
