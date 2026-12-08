package app.lightsky.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import app.lightsky.R
import app.lightsky.domain.alertSettings
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.serialization.Serializable

const val NowTab = 0
const val RadarTab = 1
const val AlertsTab = 2
private val RailWidth = 600.dp
private val TwoPaneWidth = 840.dp
private val TwoPaneHeight = 480.dp

@Serializable
data object homeKey : NavKey

@Serializable
data object placesKey : NavKey

@Serializable
data object settingsKey : NavKey

@Serializable
data class dayKey(val epochDay: Long) : NavKey

@Serializable
data object historyKey : NavKey

@Composable
fun LightSkyApp(viewModel: weatherViewModel = viewModel(factory = weatherViewModel.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val results by viewModel.searchResults.collectAsStateWithLifecycle()
    val backStack = rememberNavBackStack(homeKey)
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { viewModel.Refresh(force = false) }
    val askLocation = { permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val changeAlerts = { alerts: alertSettings ->
        val wantsAny = alerts.rainStarting || alerts.rainStopping || alerts.severeWeather || alerts.dailySummary
        if (wantsAny && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        viewModel.UpdateAlerts(alerts)
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!granted && viewModel.settings.value.selectedPlace == null) askLocation()
    }
    LifecycleResumeEffect(Unit) {
        viewModel.Refresh(force = false)
        onPauseOrDispose {}
    }

    val backCard = rememberBackCard { backStack.size }
    val pageCard = remember(backCard) { NavEntryDecorator<NavKey> { entry -> BackCardPage(backCard) { entry.Content() } } }
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), pageCard),
        predictivePopTransitionSpec = { BackCardTransform },
        entryProvider = entryProvider {
            entry<homeKey> {
                HomeScreen(
                    state = state,
                    onSearch = { backStack.add(placesKey) },
                    onSettings = { backStack.add(settingsKey) },
                    onRefresh = { viewModel.Refresh() },
                    onOpenDay = { backStack.add(dayKey(it.toEpochDay())) },
                    onAllowLocation = askLocation,
                    onAlertSettings = changeAlerts,
                    onSnooze = viewModel::Snooze,
                    onRadarShown = viewModel::LoadRadar,
                    onHistory = {
                        viewModel.LoadHistory(viewModel.history.value.date)
                        backStack.add(historyKey)
                    },
                )
            }
            entry<placesKey> {
                PlacesScreen(
                    settings = settings,
                    results = results,
                    onSearch = viewModel::Search,
                    onChoose = {
                        viewModel.Choose(it)
                        backStack.removeLastOrNull()
                    },
                    onRemove = viewModel::Remove,
                    onBack = { backStack.removeLastOrNull() },
                )
            }
            entry<settingsKey> {
                SettingsScreen(settings = settings, onChange = viewModel::UpdateSettings, onBack = { backStack.removeLastOrNull() })
            }
            entry<dayKey> { key ->
                val date = LocalDate.ofEpochDay(key.epochDay)
                LaunchedEffect(date) { viewModel.LoadDay(date) }
                DayScreen(
                    state = state.now,
                    date = date,
                    onBack = { backStack.removeLastOrNull() },
                    uncertainty = state.uncertainty,
                    normal = state.normals[date],
                )
            }
            entry<historyKey> {
                val history by viewModel.history.collectAsStateWithLifecycle()
                val zone = state.now.forecast?.zone ?: ZoneId.systemDefault()
                HistoryScreen(
                    state = history,
                    settings = settings,
                    placeTitle = PlaceTitle(LocalResources.current, state.now.place),
                    latest = LocalDate.now(zone).minusDays(5),
                    onPick = viewModel::LoadHistory,
                    onBack = { backStack.removeLastOrNull() },
                )
            }
        },
    )
}

@Composable
fun HomeScreen(
    state: appState,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onRefresh: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    onAllowLocation: () -> Unit,
    onAlertSettings: (alertSettings) -> Unit = {},
    onSnooze: () -> Unit = {},
    onRadarShown: () -> Unit = {},
    onHistory: () -> Unit = {},
    startTab: Int = NowTab,
    radarOffset: Float = 0f,
    radarMap: (@Composable (radarView?, Int, Pair<Int, Double?>, Modifier) -> Unit)? = null,
) {
    var tab by rememberSaveable { mutableIntStateOf(startTab) }
    val backState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(state = backState, isBackEnabled = tab != NowTab, onBackCompleted = { tab = NowTab })
    val forecast = state.now.forecast
    val alertIcon = @Composable {
        if (state.alerts.isEmpty()) {
            Icon(painterResource(R.drawable.ic_bell), contentDescription = null)
        } else {
            val description = pluralStringResource(R.plurals.active_alerts, state.alerts.size, state.alerts.size)
            BadgedBox(
                badge = { Badge { Text("${state.alerts.size}") } },
                modifier = Modifier.semantics { contentDescription = description },
            ) {
                Icon(painterResource(R.drawable.ic_bell), contentDescription = null)
            }
        }
    }
    val destinations = listOf(
        Triple(stringResource(R.string.now), @Composable { Icon(painterResource(R.drawable.ic_sun_cloud), contentDescription = null) }, NowTab),
        Triple(stringResource(R.string.radar), @Composable { Icon(painterResource(R.drawable.ic_radar), contentDescription = null) }, RadarTab),
        Triple(stringResource(R.string.alerts), alertIcon, AlertsTab),
    )
    val radarLayer = rememberSaveable { mutableIntStateOf(0) }
    val radar = @Composable { modifier: Modifier ->
        val now = forecast?.current?.time ?: state.now.nowcast?.start ?: Instant.now()
        val center = state.now.place?.point ?: forecast?.point
        val zone = forecast?.zone ?: ZoneId.systemDefault()
        if (radarMap == null) {
            RadarScreen(state.now.nowcast, now, zone, state.radar, center, modifier, startOffset = radarOffset, temperatures = state.temperatures, unit = state.now.settings.temperature, layerState = radarLayer)
        } else {
            RadarScreen(state.now.nowcast, now, zone, state.radar, center, modifier, startOffset = radarOffset, layerState = radarLayer, map = radarMap)
        }
    }
    val now = @Composable { modifier: Modifier ->
        NowScreen(state.now, onSearch, onSettings, onRefresh, onOpenDay, modifier, onAllowLocation = onAllowLocation, needsLocation = state.needsLocation, onHistory = onHistory)
    }
    val content = @Composable { shown: Int, twoPane: Boolean ->
        when (shown) {
            NowTab -> Row(Modifier.fillMaxSize()) {
                now(Modifier.weight(1f))
                if (twoPane) {
                    Box(
                        Modifier.weight(1f).fillMaxHeight().safeDrawingPadding().padding(top = 16.dp, end = 16.dp, bottom = 16.dp)
                            .clip(MaterialTheme.shapes.extraLarge),
                    ) { radar(Modifier) }
                }
            }
            RadarTab -> radar(Modifier)
            else -> AlertsScreen(
                placeTitle = PlaceTitle(LocalResources.current, state.now.place),
                nowcast = state.now.nowcast,
                alerts = state.alerts,
                settings = state.now.settings.alerts,
                recent = state.recent,
                onSettingsChange = onAlertSettings,
                onSnooze = onSnooze,
                onOpenRadar = { tab = RadarTab },
                now = forecast?.current?.time ?: Instant.now(),
            )
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= RailWidth
        val twoPane = maxWidth >= TwoPaneWidth && maxHeight >= TwoPaneHeight
        val radarVisible = tab == RadarTab || (twoPane && tab == NowTab)
        LaunchedEffect(radarVisible, state.now.place?.point ?: forecast?.point) { if (radarVisible) onRadarShown() }
        Row(Modifier.fillMaxSize()) {
            if (wide) {
                WideNavigationRail(arrangement = Arrangement.Center) {
                    destinations.forEach { (label, icon, index) ->
                        WideNavigationRailItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = icon,
                            label = { Text(label) },
                            railExpanded = false,
                        )
                    }
                }
            }
            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = WindowInsets(0),
                bottomBar = {
                    if (!wide) {
                        ShortNavigationBar {
                            destinations.forEach { (label, icon, index) ->
                                ShortNavigationBarItem(selected = tab == index, onClick = { tab = index }, icon = icon, label = { Text(label) })
                            }
                        }
                    }
                },
            ) { padding ->
                Crossfade(tab, Modifier.padding(padding).consumeWindowInsets(padding), MaterialTheme.motionScheme.defaultEffectsSpec()) { content(it, twoPane) }
            }
        }
    }
}
