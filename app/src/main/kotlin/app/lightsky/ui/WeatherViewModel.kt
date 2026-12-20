package app.lightsky.ui

import kotlinx.coroutines.CancellationException
import app.lightsky.domain.geoPoint
import app.lightsky.domain.airQuality
import androidx.annotation.StringRes
import app.lightsky.R
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.lightsky.data.appGraph
import app.lightsky.data.openmeteo.SearchPlaces
import app.lightsky.data.openmeteo.TemperatureGrid
import app.lightsky.data.openmeteo.gridTemperature
import app.lightsky.domain.appSettings
import app.lightsky.domain.cached
import app.lightsky.domain.forecast
import app.lightsky.domain.nowcast
import app.lightsky.domain.place
import app.lightsky.domain.weatherAlert
import app.lightsky.domain.radarMaps
import app.lightsky.domain.alertSettings
import app.lightsky.domain.sentAlert
import app.lightsky.domain.climateNormal
import app.lightsky.domain.forecastUncertainty
import java.time.LocalDate
import java.time.Instant
import java.time.temporal.ChronoUnit
import app.lightsky.lightSkyApplication
import app.lightsky.work.ScheduleAlerts
import app.lightsky.ui.widget.lightSkyWidget
import androidx.glance.appwidget.updateAll
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class appState(
    val now: nowState,
    val alerts: List<weatherAlert> = emptyList(),
    val needsLocation: Boolean = false,
    val recent: List<sentAlert> = emptyList(),
    val radar: radarMaps? = null,
    val radarLoading: Boolean = false,
    val temperatures: List<gridTemperature> = emptyList(),
    val temperaturesLoading: Boolean = false,
    val uncertainty: forecastUncertainty? = null,
    val normals: Map<LocalDate, climateNormal> = emptyMap(),
)

private data class loadState(
    val uncertainty: forecastUncertainty? = null,
    val normals: Map<LocalDate, climateNormal> = emptyMap(),
    val radar: radarMaps? = null,
    val radarFailed: Boolean = false,
    val temperatures: List<gridTemperature> = emptyList(),
    val temperaturesFailed: Boolean = false,
    val forecast: cached<forecast>? = null,
    val air: airQuality? = null,
    val nowcast: nowcast? = null,
    val alerts: List<weatherAlert> = emptyList(),
    val place: place? = null,
    val refreshing: Boolean = false,
    @param:StringRes val error: Int? = null,
    val needsLocation: Boolean = false,
)

class weatherViewModel(
    private val graph: appGraph,
    private val locationAllowed: () -> Boolean,
    private val scheduleAlerts: (alertSettings) -> Unit = {},
    private val refreshWidgets: suspend () -> Unit = {},
) : ViewModel() {
    private val load = MutableStateFlow(loadState(refreshing = true))
    private val results = MutableStateFlow<List<place>>(emptyList())
    private val searchingFlow = MutableStateFlow(false)
    private var refreshJob: Job? = null
    private var searchJob: Job? = null
    private var radarJob: Job? = null
    private var historyJob: Job? = null
    private var placesJob: Job? = null
    private val placesFlow = MutableStateFlow<Map<geoPoint, forecast>>(emptyMap())

    val placeForecasts: StateFlow<Map<geoPoint, forecast>> = placesFlow.asStateFlow()

    val searchResults: StateFlow<List<place>> = results.asStateFlow()
    val searching: StateFlow<Boolean> = searchingFlow.asStateFlow()

    private val storedSettings = graph.settings.settings.shareIn(viewModelScope, SharingStarted.Eagerly, replay = 1)

    val settings: StateFlow<appSettings> = storedSettings.stateIn(viewModelScope, SharingStarted.Eagerly, appSettings())

    val state: StateFlow<appState> = combine(storedSettings, load, graph.recentAlerts) { settings, l, recent ->
        appState(
            now = nowState(
                place = l.place,
                forecast = l.forecast?.value,
                nowcast = l.nowcast,
                settings = settings,
                isRefreshing = l.refreshing && l.forecast != null,
                isStale = l.forecast?.isStale == true,
                error = l.error,
                air = l.air,
            ),
            alerts = l.alerts,
            needsLocation = l.needsLocation,
            radar = l.radar,
            radarLoading = l.radar == null && !l.radarFailed,
            temperatures = l.temperatures,
            temperaturesLoading = l.temperatures.isEmpty() && !l.temperaturesFailed,
            uncertainty = l.uncertainty,
            normals = l.normals,
            recent = recent,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), appState(nowState(null, null, null, appSettings())))

    init {
        viewModelScope.launch {
            storedSettings.map { it.alerts.copy(snoozedUntil = null) }.distinctUntilChanged().collect { withContext(Dispatchers.Default) { scheduleAlerts(it) } }
        }
        viewModelScope.launch {
            storedSettings.map { it.selectedPlace }.distinctUntilChanged().drop(1).collect { Refresh(force = false) }
        }
    }

    fun Resume() {
        if (refreshJob?.isActive != true) Refresh(force = false)
    }

    fun Refresh(force: Boolean = true) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            load.update { it.copy(refreshing = true, error = null) }
            val selected = storedSettings.first().selectedPlace
            val point = selected?.point
                ?: graph.location.Current()?.also { graph.settings.SaveDevicePoint(it) }
                ?: graph.settings.lastDevicePoint.first()
            if (point == null) {
                val allowed = locationAllowed()
                load.update {
                    it.copy(
                        refreshing = false,
                        needsLocation = !allowed,
                        error = if (it.forecast == null) (if (allowed) R.string.error_no_fix else R.string.error_no_location) else null,
                    )
                }
                return@launch
            }
            graph.forecasts.Cached(point)
                ?.takeIf { cached -> load.value.forecast?.value?.point != cached.value.point }
                ?.let { Show(it, selected, refreshing = true) }
            try {
                coroutineScope {
                    val alerts = async { graph.ActiveAlertsFor(point) }
                    val air = async { graph.airQuality.AirQuality(point, forceRefresh = force)?.value }
                    val forecast = graph.forecasts.Forecast(point, forceRefresh = force)
                    Show(forecast, selected, refreshing = false)
                    launch { alerts.await().let { a -> load.update { it.copy(alerts = a) } } }
                    launch { air.await()?.let { a -> load.update { it.copy(air = a) } } }
                    val nowcast = graph.nowcasts.Nowcast(point, forecast.value.minutely15)
                    load.update { it.copy(nowcast = nowcast) }
                }
                refreshWidgets()
            } catch (e: IOException) {
                load.update { it.copy(refreshing = false, error = R.string.error_offline) }
            }
        }
    }

    private fun Show(forecast: cached<forecast>, selected: place?, refreshing: Boolean) = load.update {
        val moved = it.forecast?.value?.point != forecast.value.point
        it.copy(
            forecast = forecast,
            place = selected,
            refreshing = refreshing,
            needsLocation = false,
            uncertainty = if (moved) null else it.uncertainty,
            normals = if (moved) emptyMap() else it.normals,
            radar = if (moved) null else it.radar,
            temperatures = if (moved) emptyList() else it.temperatures,
            air = if (moved) null else it.air,
        )
    }

    fun LoadRadar() {
        radarJob?.cancel()
        radarJob = viewModelScope.launch {
            load.update { it.copy(radarFailed = false, temperaturesFailed = false) }
            val maps = graph.nowcasts.Maps()
            load.update { it.copy(radar = maps ?: it.radar, radarFailed = maps == null && it.radar == null) }
            val point = load.value.place?.point ?: load.value.forecast?.value?.point
            val grid = try {
                point?.let { TemperatureGrid(graph.http, it) }.orEmpty()
            } catch (e: IOException) {
                emptyList()
            }
            load.update {
                it.copy(
                    temperatures = grid.ifEmpty { it.temperatures },
                    temperaturesFailed = grid.isEmpty() && it.temperatures.isEmpty(),
                )
            }
        }
    }

    private val historyFlow = MutableStateFlow(historyState(LocalDate.now().minusYears(1)))
    val history: StateFlow<historyState> = historyFlow.asStateFlow()

    private fun Point() = load.value.place?.point ?: load.value.forecast?.value?.point

    fun LoadDay(date: LocalDate) {
        val point = Point() ?: return
        if (load.value.uncertainty == null) viewModelScope.launch {
            graph.insights.Uncertainty(point)?.let { u -> load.update { it.copy(uncertainty = u) } }
        }
        if (date !in load.value.normals) viewModelScope.launch {
            graph.insights.Normal(point, date)?.let { n -> load.update { it.copy(normals = it.normals + (date to n)) } }
        }
    }

    fun LoadHistory(date: LocalDate) {
        val point = Point() ?: return
        historyJob?.cancel()
        historyFlow.value = historyState(date, loading = true)
        historyJob = viewModelScope.launch {
            val day = graph.insights.Past(point, date)
            historyFlow.value = historyState(date, day, loading = false, failed = day == null)
            val normal = graph.insights.Normal(point, date)
            historyFlow.update { it.copy(normal = normal) }
        }
    }

    val devicePoint: StateFlow<geoPoint?> = graph.settings.lastDevicePoint.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun LoadPlaces() {
        placesJob?.cancel()
        placesJob = viewModelScope.launch {
            val points = listOfNotNull(graph.settings.lastDevicePoint.first()) + storedSettings.first().savedPlaces.map { it.point }
            points.distinct().forEach { point ->
                graph.forecasts.Cached(point)?.let { cached -> placesFlow.update { it + (point to cached.value) } }
                try {
                    val fresh = graph.forecasts.Forecast(point).value
                    placesFlow.update { it + (point to fresh) }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                }
            }
        }
    }

    fun Search(query: String) {
        searchJob?.cancel()
        if (query.isBlank()) {
            results.value = emptyList()
            searchingFlow.value = false
            return
        }
        searchingFlow.value = true
        searchJob = viewModelScope.launch {
            results.value = try {
                SearchPlaces(graph.http, query.trim(), Locale.getDefault().language)
            } catch (e: IOException) {
                emptyList()
            }
            searchingFlow.value = false
        }
    }

    fun Choose(place: place?) {
        viewModelScope.launch {
            if (place != null) graph.settings.SavePlace(place)
            graph.settings.SelectPlace(place)
        }
    }

    fun Remove(place: place) {
        viewModelScope.launch {
            graph.settings.RemovePlace(place)
            if (storedSettings.first().selectedPlace == place) graph.settings.SelectPlace(null)
        }
    }

    val notificationsAsked: StateFlow<Boolean> = graph.settings.notificationsAsked.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun MarkNotificationsAsked() {
        viewModelScope.launch { graph.settings.MarkNotificationsAsked() }
    }

    fun UpdateAlerts(alerts: alertSettings) {
        viewModelScope.launch { graph.settings.SetAlerts(alerts) }
    }

    fun Snooze() {
        viewModelScope.launch {
            val current = storedSettings.first().alerts
            graph.settings.SetAlerts(current.copy(snoozedUntil = Instant.now().plus(1, ChronoUnit.HOURS)))
        }
    }

    fun UpdateSettings(change: suspend (app.lightsky.data.settingsStore) -> Unit) {
        viewModelScope.launch { change(graph.settings) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as lightSkyApplication
                weatherViewModel(
                    app.graph,
                    locationAllowed = {
                        ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    },
                    scheduleAlerts = { ScheduleAlerts(app, it) },
                    refreshWidgets = { lightSkyWidget().updateAll(app) },
                )
            }
        }
    }
}
