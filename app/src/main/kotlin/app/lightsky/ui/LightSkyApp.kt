package app.lightsky.ui

import androidx.compose.ui.util.lerp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.border
import androidx.compose.animation.core.animateFloatAsState
import android.view.accessibility.AccessibilityManager
import app.lightsky.work.NeedsDailyWork
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.State
import androidx.compose.material3.ripple
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import app.lightsky.domain.outsideActivity
import app.lightsky.domain.tileSetting
import app.lightsky.domain.place
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import app.lightsky.work.CanNotify
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import app.lightsky.BuildConfig
import app.lightsky.R
import app.lightsky.domain.alertSettings
import java.time.Instant
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.sign
import kotlinx.serialization.Serializable

const val NowTab = 0
const val RadarTab = 1
const val AlertsTab = 2
private val TwoPaneWidth = 840.dp
private const val RadarRefreshMillis = 5 * 60_000L
private val TwoPaneHeight = 480.dp

@Serializable
data object homeKey : NavKey

@Serializable
data object radarKey : NavKey

@Serializable
data object alertsKey : NavKey

@Serializable
data object placesKey : NavKey

@Serializable
data object settingsKey : NavKey

@Serializable
data class dayKey(val epochDay: Long) : NavKey

@Serializable
data object historyKey : NavKey

@Serializable
data object aboutKey : NavKey

@Serializable
data object licensesKey : NavKey

@Serializable
data class licenseKey(val title: String, val license: String) : NavKey

val TopLevel = listOf<NavKey>(homeKey, radarKey, alertsKey)
private const val TabMetadata = "app.lightsky.tab"
private const val DayMetadata = "app.lightsky.day"
private val TabEntryMetadata = TopLevel.indices.map { mapOf(TabMetadata to it) }

val LocalBottomBarSpace = compositionLocalOf { 0.dp }

fun SelectTab(backStack: MutableList<NavKey>, key: NavKey) {
    backStack.clear()
    backStack.add(homeKey)
    if (key != homeKey) backStack.add(key)
}

private fun Scene<NavKey>.Tab(): Int? =
    (previousEntries + entries).lastOrNull { TabMetadata in it.metadata }?.metadata?.get(TabMetadata) as? Int

private fun AnimatedContentTransitionScope<Scene<NavKey>>.TabSide(): Int? {
    val from = initialState.Tab() ?: return null
    val to = targetState.Tab() ?: return null
    return (to - from).sign.takeIf { it != 0 }
}

private fun Scene<NavKey>.Day(): Long? = entries.lastOrNull()?.metadata?.get(DayMetadata) as? Long

private fun AnimatedContentTransitionScope<Scene<NavKey>>.DaySide(): Int? {
    val from = initialState.Day() ?: return null
    val to = targetState.Day() ?: return null
    return (to - from).sign.takeIf { it != 0 }
}

@Composable
fun LightSkyApp(viewModel: weatherViewModel = viewModel(factory = weatherViewModel.Factory), updateModel: updateViewModel = viewModel()) {
    val updates = updateModel.updates
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val results by viewModel.searchResults.collectAsStateWithLifecycle()
    val searching by viewModel.searching.collectAsStateWithLifecycle()
    val placeForecasts by viewModel.placeForecasts.collectAsStateWithLifecycle()
    val devicePoint by viewModel.devicePoint.collectAsStateWithLifecycle()
    val backStack = rememberNavBackStack(homeKey)
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { viewModel.Refresh(force = false) }
    val askLocation = { permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
    val activity = LocalActivity.current
    val dayMetadata = remember { mutableMapOf<Long, Map<String, Any>>() }
    val morph = remember { dayMorph() }
    val haptics = LocalHapticFeedback.current
    var notificationsBlocked by remember { mutableStateOf(false) }
    var checkedLocation by rememberSaveable { mutableStateOf(false) }
    val askedNotifications by viewModel.notificationsAsked.collectAsStateWithLifecycle()
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notificationsBlocked = !CanNotify(context) }
    val openNotificationSettings = {
        runCatching { context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)) }
        Unit
    }
    val allowNotifications = {
        val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        val rationale = activity?.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) == true
        if (needsPermission && (!askedNotifications || rationale)) {
            viewModel.MarkNotificationsAsked()
            notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openNotificationSettings()
        }
    }
    val changeAlerts = { alerts: alertSettings ->
        val wantsAny = alerts.rainStarting || alerts.rainStopping || alerts.severeWeather || NeedsDailyWork(alerts)
        if (wantsAny && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            viewModel.MarkNotificationsAsked()
            notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        viewModel.UpdateAlerts(alerts)
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!checkedLocation && !granted && viewModel.settings.value.selectedPlace == null) askLocation()
        checkedLocation = true
    }
    LifecycleResumeEffect(Unit) {
        notificationsBlocked = !CanNotify(context)
        viewModel.Resume()
        updates.check()
        onPauseOrDispose {}
    }

    HomeScreen(
        state = state,
        onSearch = { backStack.add(placesKey) },
        onSettings = { backStack.add(settingsKey) },
        onRefresh = { viewModel.Refresh() },
        onOpenDay = { backStack.add(dayKey(it.toEpochDay())) },
        onAllowLocation = askLocation,
        onChoose = viewModel::Choose,
        onTiles = { tiles -> viewModel.UpdateSettings { it.SetTiles(tiles) } },
        onActivity = { activity -> viewModel.UpdateSettings { it.SetActivity(activity) } },
        onWeekHourly = { hourly -> viewModel.UpdateSettings { it.SetWeekHourly(hourly) } },
        onAlertSettings = changeAlerts,
        onSnooze = viewModel::Snooze,
        onRadarShown = viewModel::LoadRadar,
        notificationsBlocked = notificationsBlocked,
        onAllowNotifications = allowNotifications,
        onHistory = {
            viewModel.LoadHistory(viewModel.history.value.date)
            backStack.add(historyKey)
        },
        backStack = backStack,
        morph = morph,
        overlay = { UpdateOffer(updates) },
    ) {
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
                searching = searching,
                forecastFor = { place -> placeForecasts[place?.point ?: devicePoint] },
                onOpenDay = { place, date ->
                    viewModel.Choose(place)
                    backStack[backStack.lastIndex] = dayKey(date.toEpochDay())
                },
            )
            LaunchedEffect(settings.savedPlaces) { viewModel.LoadPlaces() }
        }
        entry<settingsKey> {
            SettingsScreen(settings = settings, onChange = viewModel::UpdateSettings, onBack = { backStack.removeLastOrNull() }, onAbout = { backStack.add(aboutKey) }) { count ->
                val update by updates.state.collectAsStateWithLifecycle()
                val check by updates.lastCheck.collectAsStateWithLifecycle()
                UpdateRow(update, check, onCheck = { updates.check(force = true) }, onShow = updates::show, count = count)
            }
        }
        entry<aboutKey> {
            AboutPage(
                version = BuildConfig.VERSION_NAME,
                onBack = { backStack.removeLastOrNull() },
                onLicenses = { backStack.add(licensesKey) },
                onLicense = { title, license -> backStack.add(licenseKey(title, license)) },
            )
        }
        entry<licensesKey> {
            LicensesPage(onBack = { backStack.removeLastOrNull() }, onLicense = { title, license -> backStack.add(licenseKey(title, license)) })
        }
        entry<licenseKey> { key ->
            LicenseTextPage(key.title, key.license, onBack = { backStack.removeLastOrNull() })
        }
        entry<dayKey>(metadata = { dayMetadata.getOrPut(it.epochDay) { mapOf(DayMetadata to it.epochDay) } }) { key ->
            val date = LocalDate.ofEpochDay(key.epochDay)
            LaunchedEffect(date, state.now.forecast?.point) { viewModel.LoadDay(date) }
            DayScreen(
                state = state.now,
                date = date,
                onBack = {
                    morph.Close(date)
                    backStack.removeLastOrNull()
                },
                uncertainty = state.uncertainty,
                normal = state.normals[date],
                onDay = {
                    if (it != date) haptics.Tick()
                    backStack[backStack.lastIndex] = dayKey(it.toEpochDay())
                },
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
    }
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
    onChoose: (place?) -> Unit = {},
    onTiles: (List<tileSetting>) -> Unit = {},
    onActivity: (outsideActivity) -> Unit = {},
    onWeekHourly: (Boolean) -> Unit = {},
    notificationsBlocked: Boolean = false,
    onAllowNotifications: () -> Unit = {},
    startTab: Int = NowTab,
    radarOffset: Float = 0f,
    radarMap: (@Composable (radarView?, Int, radarCamera, Modifier) -> Unit)? = null,
    clock: () -> Instant = Instant::now,
    backStack: NavBackStack<NavKey> = rememberNavBackStack(*listOfNotNull(homeKey, TopLevel[startTab].takeIf { it != homeKey }).toTypedArray()),
    morph: dayMorph = remember { dayMorph() },
    overlay: @Composable () -> Unit = {},
    details: EntryProviderScope<NavKey>.() -> Unit = {},
) {
    val forecast = state.now.forecast
    val haptics = LocalHapticFeedback.current
    val selected = backStack.lastOrNull { it in TopLevel }
    var openAlert by rememberSaveable { mutableStateOf<String?>(null) }
    var radarFull by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(selected) { radarFull = false }
    val show = { key: NavKey ->
        if (key != selected) haptics.Tick()
        SelectTab(backStack, key)
    }
    val select = { key: NavKey ->
        openAlert = null
        show(key)
    }
    val suiteType = NavigationSuiteScaffoldDefaults.navigationSuiteType(currentWindowAdaptiveInfo())
    val floating = suiteType == NavigationSuiteType.NavigationBar ||
        suiteType == NavigationSuiteType.ShortNavigationBarCompact ||
        suiteType == NavigationSuiteType.ShortNavigationBarMedium
    val screen = backStack.lastOrNull()
    var docked by remember { mutableStateOf(false) }
    LaunchedEffect(screen) { docked = false }
    val context = LocalContext.current
    val exploring = remember(context) { context.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true }
    val compact = docked && floating && !exploring
    val dock = animateFloatAsState(if (compact) 1f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "dock")
    val dockScroll = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                docked = DockAfterScroll(docked, consumed.y, available.y)
                return Offset.Zero
            }
        }
    }
    val tabs = listOf(
        Triple(homeKey, stringResource(R.string.now), @Composable { AlertCount(if (compact && selected == homeKey) state.alerts.size else 0, R.drawable.ic_sun_cloud) }),
        Triple(radarKey, stringResource(R.string.radar), @Composable { Icon(painterResource(R.drawable.ic_radar), contentDescription = null) }),
        Triple(alertsKey, stringResource(R.string.alerts), @Composable { AlertCount(state.alerts.size, R.drawable.ic_bell) }),
    )
    val radarLayer = rememberSaveable { mutableIntStateOf(0) }
    var radarNow by remember { mutableStateOf(clock()) }
    val radar = @Composable { modifier: Modifier ->
        val center = state.now.place?.point ?: forecast?.point
        val zone = forecast?.zone ?: ZoneId.systemDefault()
        if (radarMap == null) {
            RadarScreen(state.now.nowcast, radarNow, zone, state.radar, center, modifier, startOffset = radarOffset, temperatures = state.temperatures, temperaturesLoading = state.temperaturesLoading, unit = state.now.settings.temperature, layerState = radarLayer, loading = state.radarLoading, precipitation = state.now.settings.precipitation, fullMap = radarFull, onFullMap = { radarFull = it })
        } else {
            RadarScreen(state.now.nowcast, radarNow, zone, state.radar, center, modifier, startOffset = radarOffset, temperatures = state.temperatures, temperaturesLoading = state.temperaturesLoading, unit = state.now.settings.temperature, layerState = radarLayer, map = radarMap, loading = state.radarLoading, precipitation = state.now.settings.precipitation, fullMap = radarFull, onFullMap = { radarFull = it })
        }
    }
    val bottomSpace = if (floating) {
        FloatingToolbarDefaults.ContainerSize + FloatingToolbarDefaults.ScreenOffset + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    } else {
        0.dp
    }
    val backCard = rememberBackCard { backStack.size }
    val pageCard = remember(backCard, morph) {
        NavEntryDecorator<NavKey> { entry -> BackCardPage(backCard) { DayMorphPage(morph, DayMetadata in entry.metadata) { entry.Content() } } }
    }
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val slide = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val pageSlide = { side: Int ->
        slideInHorizontally(slide) { it / 6 * side } + fadeIn(fade) togetherWith slideOutHorizontally(slide) { -it / 6 * side } + fadeOut(fade)
    }
    val stack = remember { recede() }
    val back = animateFloatAsState(if (stack.sheets > 0) 1f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "recede")
    val moving = rememberMotion()
    val behind = MaterialTheme.colorScheme.outlineVariant
    CompositionLocalProvider(LocalRecede provides stack, LocalDayMorph provides morph) {
        NavigationSuiteScaffold(
            modifier = Modifier
                .drawBehind { if (moving && back.value > 0f) drawRect(behind) }
                .graphicsLayer {
                    val amount = if (moving) back.value.coerceIn(0f, 1f) else 0f
                    scaleX = lerp(1f, RecedeScale, amount)
                    scaleY = scaleX
                    clip = amount > 0f
                    shape = RoundedCornerShape(RecedeCorner.toPx() * amount)
                },
            navigationItems = {
                tabs.forEach { (key, label, icon) ->
                    NavigationSuiteItem(selected = selected == key, onClick = { select(key) }, icon = icon, label = { Text(label) }, navigationSuiteType = suiteType)
                }
            },
            navigationSuiteType = if (floating) NavigationSuiteType.None else suiteType,
            navigationItemVerticalArrangement = Arrangement.Center,
        ) {
            CompositionLocalProvider(LocalBottomBarSpace provides bottomSpace) {
                BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { morph.page = it }.then(if (floating) Modifier.nestedScroll(dockScroll) else Modifier)) {
                    val twoPane = maxWidth >= TwoPaneWidth && maxHeight >= TwoPaneHeight
                    val radarVisible = selected == radarKey || (twoPane && selected == homeKey)
                    LaunchedEffect(radarVisible, state.now.place?.point ?: forecast?.point) {
                        while (radarVisible) {
                            radarNow = clock()
                            onRadarShown()
                            delay(RadarRefreshMillis)
                        }
                    }
                    NavDisplay(
                        backStack = backStack,
                        modifier = if (floating) Modifier.consumeWindowInsets(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)) else Modifier,
                        onBack = {
                            val tab = backStack.lastOrNull { it in TopLevel }
                            val gesture = backCard.dragging
                            (backStack.lastOrNull() as? dayKey)?.takeIf { !gesture }?.let { morph.Close(LocalDate.ofEpochDay(it.epochDay)) }
                            backStack.removeLastOrNull()
                            if (!gesture && backStack.lastOrNull { it in TopLevel } != tab) haptics.Tick()
                        },
                        entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator(), pageCard),
                        transitionSpec = { if (morph.bounds != null) BackCardTransform else pageSlide(TabSide() ?: DaySide() ?: 1) },
                        popTransitionSpec = { if (morph.bounds != null) BackCardTransform else pageSlide(TabSide() ?: -1) },
                        predictivePopTransitionSpec = { BackCardTransform },
                        entryProvider = entryProvider {
                            entry<homeKey>(metadata = TabEntryMetadata[NowTab]) {
                                Row(Modifier.fillMaxSize()) {
                                    NowScreen(
                                        state.now,
                                        onSearch,
                                        onSettings,
                                        onRefresh,
                                        onOpenDay,
                                        Modifier.weight(1f),
                                        onAllowLocation = onAllowLocation,
                                        needsLocation = state.needsLocation,
                                        onHistory = onHistory,
                                        onChoose = onChoose,
                                        alerts = state.alerts,
                                        onOpenAlert = {
                                            openAlert = it.uri
                                            show(alertsKey)
                                        },
                                        onTiles = onTiles,
                                        onActivity = onActivity,
                                        onWeekHourly = onWeekHourly,
                                    )
                                    if (twoPane) {
                                        Box(
                                            Modifier.weight(1f).fillMaxHeight().safeDrawingPadding().padding(top = 16.dp, end = 16.dp, bottom = 16.dp)
                                                .clip(RoundedCornerShape(44.dp)),
                                        ) { radar(Modifier) }
                                    }
                                }
                            }
                            entry<radarKey>(metadata = TabEntryMetadata[RadarTab]) { radar(Modifier) }
                            entry<alertsKey>(metadata = TabEntryMetadata[AlertsTab]) {
                                AlertsScreen(
                                    placeTitle = PlaceTitle(LocalResources.current, state.now.place),
                                    nowcast = state.now.nowcast,
                                    alerts = state.alerts,
                                    settings = state.now.settings.alerts,
                                    recent = state.recent,
                                    onSettingsChange = onAlertSettings,
                                    onSnooze = onSnooze,
                                    onOpenRadar = { select(radarKey) },
                                    now = forecast?.current?.time ?: Instant.now(),
                                    loading = forecast == null && state.now.error == null,
                                    notificationsBlocked = notificationsBlocked,
                                    onAllowNotifications = onAllowNotifications,
                                    openAlert = openAlert,
                                    units = state.now.settings,
                                    hours = forecast?.hourly.orEmpty(),
                                    hoursZone = forecast?.zone ?: ZoneId.systemDefault(),
                                )
                            }
                            details()
                        },
                    )
                    if (floating) {
                        AnimatedVisibility(screen != radarKey && maxHeight >= TwoPaneHeight, Modifier.align(Alignment.BottomCenter), enter = fadeIn(fade), exit = fadeOut(fade)) {
                            BarFade(bottomSpace + 40.dp) { dock.value.coerceIn(0f, 1f) }
                        }
                        AnimatedVisibility(
                            !(radarFull && selected == radarKey),
                            modifier = Modifier.align(Alignment.BottomCenter),
                            enter = fadeIn(fade) + slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it },
                            exit = fadeOut(fade) + slideOutVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it },
                        ) {
                            FloatingNavBar(
                                tabs,
                                selected,
                                compact,
                                dock,
                                { key ->
                                    if (compact) {
                                        haptics.Toggle(true)
                                        docked = false
                                    } else {
                                        select(key)
                                    }
                                },
                                Modifier.navigationBarsPadding().padding(bottom = FloatingToolbarDefaults.ScreenOffset),
                            )
                        }
                    }
                }
            }
        }
        overlay()
    }
}

private const val DockSlop = 6f

fun DockAfterScroll(docked: Boolean, consumed: Float, available: Float): Boolean = when {
    consumed < -DockSlop -> true
    consumed > DockSlop || available > DockSlop -> false
    else -> docked
}

@Composable
private fun AlertCount(count: Int, icon: Int) {
    if (count == 0) {
        Icon(painterResource(icon), contentDescription = null)
        return
    }
    val description = pluralStringResource(R.plurals.active_alerts, count, count)
    BadgedBox(badge = { Badge { Text("$count") } }, modifier = Modifier.semantics { contentDescription = description }) {
        Icon(painterResource(icon), contentDescription = null)
    }
}

@Composable
private fun BarFade(height: Dp, dock: () -> Float) {
    val surface = MaterialTheme.colorScheme.surface
    Spacer(
        Modifier.fillMaxWidth().height(height).drawBehind {
            val amount = dock()
            drawRect(
                Brush.verticalGradient(
                    0f to surface.copy(alpha = 0f),
                    lerp(0.6f, 0.45f, amount) to surface.copy(alpha = lerp(0.45f, 0.8f, amount)),
                    lerp(1f, 0.8f, amount) to surface.copy(alpha = lerp(0.75f, 1f, amount)),
                ),
            )
        },
    )
}

@Composable
private fun FloatingNavBar(
    tabs: List<Triple<NavKey, String, @Composable () -> Unit>>,
    selected: NavKey?,
    compact: Boolean,
    dock: State<Float>,
    onSelect: (NavKey) -> Unit,
    modifier: Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.5f
    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier
            .graphicsLayer {
                shape = CircleShape
                shadowElevation = lerp(6.dp, 3.dp, dock.value.coerceIn(0f, 1f)).toPx()
            }
            .then(if (dark) Modifier.border(1.dp, scheme.onSurface.copy(alpha = 0.08f), CircleShape) else Modifier),
        colors = FloatingToolbarDefaults.standardFloatingToolbarColors(toolbarContainerColor = if (dark) scheme.surfaceContainerHighest else scheme.surfaceContainerLowest),
        expandedShadowElevation = 0.dp,
        collapsedShadowElevation = 0.dp,
    ) {
        for ((key, label, icon) in tabs) {
            TabVisibility(selected == key || !compact) { TabChip(selected == key, compact, label, icon) { onSelect(key) } }
        }
    }
}

@Composable
private fun TabVisibility(visible: Boolean, content: @Composable () -> Unit) {
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    AnimatedVisibility(
        visible,
        enter = expandHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
        exit = shrinkHorizontally(MaterialTheme.motionScheme.fastSpatialSpec()),
    ) {
        val opacity = transition.animateFloat(transitionSpec = { effects }, label = "tab fade") {
            if (it == EnterExitState.Visible) 1f else 0f
        }
        Box(Modifier.graphicsLayer {
            compositingStrategy = CompositingStrategy.ModulateAlpha
            alpha = opacity.value
        }) { content() }
    }
}

@Composable
private fun TabChip(on: Boolean, compact: Boolean, label: String, icon: @Composable () -> Unit, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val padding = animateDpAsState(if (on && !compact) 20.dp else 12.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "tab padding")
    val container = animateColorAsState(if (on) scheme.primaryContainer else Color.Transparent, MaterialTheme.motionScheme.fastEffectsSpec(), label = "tab container")
    val content by animateColorAsState(if (on) scheme.onPrimaryContainer else scheme.onSurfaceVariant, MaterialTheme.motionScheme.fastEffectsSpec(), label = "tab content")
    val press = remember { MutableInteractionSource() }
    val description = if (on && compact) stringResource(R.string.tab_show_all, label) else label
    Box(
        Modifier.height(48.dp)
            .selectable(on, interactionSource = press, indication = null, role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = description }
            .animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec()),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.matchParentSize().clip(CircleShape).drawBehind { drawRect(container.value) }.indication(press, ripple()))
        TabContent(on && !compact, label, icon, padding, content)
    }
}

@Composable
private fun TabContent(labelled: Boolean, label: String, icon: @Composable () -> Unit, padding: State<Dp>, content: Color) {
    Row(
        Modifier.fillMaxHeight().layout { measurable, constraints ->
            val side = padding.value.roundToPx()
            val placeable = measurable.measure(constraints.offset(horizontal = -2 * side))
            layout(constraints.constrainWidth(placeable.width + 2 * side), placeable.height) { placeable.place(side, 0) }
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides content) { icon() }
        TabVisibility(labelled) {
            Text(
                label,
                style = MaterialTheme.typography.labelLargeEmphasized,
                fontWeight = FontWeight.Bold,
                color = content,
                maxLines = 1,
                modifier = Modifier.padding(start = 8.dp).clearAndSetSemantics {},
            )
        }
    }
}
