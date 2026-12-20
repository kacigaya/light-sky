package app.lightsky.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import app.lightsky.data.openmeteo.RoundedCoordinate
import app.lightsky.domain.alertSettings
import app.lightsky.domain.conditionAlert
import app.lightsky.domain.conditionKind
import app.lightsky.domain.NormalizeTiles
import app.lightsky.domain.RuleOf
import app.lightsky.domain.outsideActivity
import app.lightsky.domain.tileKind
import app.lightsky.domain.tileSetting
import app.lightsky.domain.appSettings
import app.lightsky.domain.geoPoint
import app.lightsky.domain.place
import app.lightsky.domain.precipitationUnit
import app.lightsky.domain.SummaryMinutes
import app.lightsky.domain.rainSensitivity
import app.lightsky.domain.temperatureUnit
import app.lightsky.domain.themeMode
import app.lightsky.domain.windUnit
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

internal val temperatureKey = stringPreferencesKey("temperature")
internal val windKey = stringPreferencesKey("wind")
internal val precipitationKey = stringPreferencesKey("precipitation")
internal val themeKey = stringPreferencesKey("theme")
internal val dynamicColorKey = booleanPreferencesKey("dynamicColor")
internal val rainStartingKey = booleanPreferencesKey("rainStarting")
internal val rainStoppingKey = booleanPreferencesKey("rainStopping")
internal val severeWeatherKey = booleanPreferencesKey("severeWeather")
internal val dailySummaryKey = booleanPreferencesKey("dailySummary")
internal val sensitivityKey = stringPreferencesKey("sensitivity")
internal val snoozedUntilKey = longPreferencesKey("snoozedUntil")
internal val summaryMinuteKey = intPreferencesKey("summaryMinute")
internal val savedPlacesKey = stringPreferencesKey("savedPlaces")
internal val selectedPlaceKey = stringPreferencesKey("selectedPlace")
internal val lastDevicePointKey = stringPreferencesKey("lastDevicePoint")
internal val notificationsAskedKey = booleanPreferencesKey("notificationsAsked")
internal val tilesKey = stringPreferencesKey("tiles")
internal val activityKey = stringPreferencesKey("activity")
internal val weekHourlyKey = booleanPreferencesKey("weekHourly")
internal fun ConditionOnKey(kind: conditionKind) = booleanPreferencesKey("condition${kind.name}")
internal fun ConditionLimitKey(kind: conditionKind) = intPreferencesKey("condition${kind.name}Limit")

private val settingsJson = Json { ignoreUnknownKeys = true }

class settingsStore(private val dataStore: DataStore<Preferences>) {
    val settings: Flow<appSettings> = dataStore.data.map { prefs ->
        val defaults = appSettings()
        val alertDefaults = alertSettings()
        appSettings(
            temperature = ReadEnum(prefs[temperatureKey], defaults.temperature),
            wind = ReadEnum(prefs[windKey], defaults.wind),
            precipitation = ReadEnum(prefs[precipitationKey], defaults.precipitation),
            theme = ReadEnum(prefs[themeKey], defaults.theme),
            dynamicColor = prefs[dynamicColorKey] ?: defaults.dynamicColor,
            alerts = alertSettings(
                rainStarting = prefs[rainStartingKey] ?: alertDefaults.rainStarting,
                rainStopping = prefs[rainStoppingKey] ?: alertDefaults.rainStopping,
                severeWeather = prefs[severeWeatherKey] ?: alertDefaults.severeWeather,
                dailySummary = prefs[dailySummaryKey] ?: alertDefaults.dailySummary,
                sensitivity = ReadEnum(prefs[sensitivityKey], alertDefaults.sensitivity),
                snoozedUntil = prefs[snoozedUntilKey]?.let { Instant.ofEpochMilli(it) },
                summaryMinute = prefs[summaryMinuteKey]?.takeIf { it in SummaryMinutes } ?: alertDefaults.summaryMinute,
                conditions = conditionKind.entries.associateWith { kind ->
                    conditionAlert(
                        on = prefs[ConditionOnKey(kind)] ?: false,
                        limit = prefs[ConditionLimitKey(kind)]?.takeIf { it in RuleOf(kind).range } ?: RuleOf(kind).default,
                    )
                },
            ),
            savedPlaces = ReadPlaces(prefs[savedPlacesKey]),
            selectedPlace = ReadPlace(prefs[selectedPlaceKey]),
            tiles = ReadTiles(prefs[tilesKey]),
            activity = ReadEnum(prefs[activityKey], outsideActivity.Walk),
            weekHourly = prefs[weekHourlyKey] ?: false,
        )
    }.flowOn(Dispatchers.Default)

    val lastDevicePoint: Flow<geoPoint?> = dataStore.data.map { ReadDevicePoint(it[lastDevicePointKey]) }

    val notificationsAsked: Flow<Boolean> = dataStore.data.map { it[notificationsAskedKey] ?: false }

    suspend fun MarkNotificationsAsked() = dataStore.edit { it[notificationsAskedKey] = true }

    suspend fun SaveDevicePoint(point: geoPoint) = dataStore.edit {
        it[lastDevicePointKey] = "${RoundedCoordinate(point.latitude)},${RoundedCoordinate(point.longitude)}"
    }

    suspend fun SetTemperatureUnit(unit: temperatureUnit) = dataStore.edit { it[temperatureKey] = unit.name }

    suspend fun SetWindUnit(unit: windUnit) = dataStore.edit { it[windKey] = unit.name }

    suspend fun SetPrecipitationUnit(unit: precipitationUnit) = dataStore.edit { it[precipitationKey] = unit.name }

    suspend fun SetTheme(mode: themeMode) = dataStore.edit { it[themeKey] = mode.name }

    suspend fun SetDynamicColor(enabled: Boolean) = dataStore.edit { it[dynamicColorKey] = enabled }

    suspend fun SetAlerts(alerts: alertSettings) = dataStore.edit {
        it[rainStartingKey] = alerts.rainStarting
        it[rainStoppingKey] = alerts.rainStopping
        it[severeWeatherKey] = alerts.severeWeather
        it[dailySummaryKey] = alerts.dailySummary
        it[sensitivityKey] = alerts.sensitivity.name
        it[summaryMinuteKey] = alerts.summaryMinute.coerceIn(SummaryMinutes)
        alerts.conditions.forEach { (kind, alert) ->
            it[ConditionOnKey(kind)] = alert.on
            it[ConditionLimitKey(kind)] = alert.limit.coerceIn(RuleOf(kind).range)
        }
        val snoozed = alerts.snoozedUntil
        if (snoozed == null) it.remove(snoozedUntilKey) else it[snoozedUntilKey] = snoozed.toEpochMilli()
    }

    suspend fun SetTiles(tiles: List<tileSetting>) = dataStore.edit {
        it[tilesKey] = NormalizeTiles(tiles).joinToString(",") { t -> (if (t.shown) "" else "-") + t.kind.name }
    }

    suspend fun SetActivity(activity: outsideActivity) = dataStore.edit { it[activityKey] = activity.name }

    suspend fun SetWeekHourly(hourly: Boolean) = dataStore.edit { it[weekHourlyKey] = hourly }

    suspend fun SavePlace(place: place) = dataStore.edit {
        val current = ReadPlaces(it[savedPlacesKey])
        if (place !in current) it[savedPlacesKey] = settingsJson.encodeToString(current.map { p -> p.ToDto() } + place.ToDto())
    }

    suspend fun RemovePlace(place: place) = dataStore.edit {
        val remaining = ReadPlaces(it[savedPlacesKey]).filter { p -> p != place }
        it[savedPlacesKey] = settingsJson.encodeToString(remaining.map { p -> p.ToDto() })
    }

    suspend fun SelectPlace(place: place?) = dataStore.edit {
        if (place == null) it.remove(selectedPlaceKey) else it[selectedPlaceKey] = settingsJson.encodeToString(place.ToDto())
    }

    private inline fun <reified E : Enum<E>> ReadEnum(name: String?, default: E): E =
        name?.let { runCatching { enumValueOf<E>(it) }.getOrNull() } ?: default

    private fun ReadTiles(text: String?): List<tileSetting> = NormalizeTiles(
        text.orEmpty().split(",").mapNotNull { item ->
            val name = item.removePrefix("-")
            runCatching { tileSetting(enumValueOf<tileKind>(name), shown = !item.startsWith("-")) }.getOrNull()
        },
    )

    private fun ReadPlaces(json: String?): List<place> =
        json?.let { runCatching { settingsJson.decodeFromString<List<PlaceDto>>(it) }.getOrNull() }
            .orEmpty()
            .map { it.ToDomain() }

    private fun ReadPlace(json: String?): place? =
        json?.let { runCatching { settingsJson.decodeFromString<PlaceDto>(it) }.getOrNull() }?.ToDomain()

    private fun ReadDevicePoint(text: String?): geoPoint? = text
        ?.split(",")
        ?.takeIf { it.size == 2 }
        ?.let { runCatching { geoPoint(it[0].toDouble(), it[1].toDouble()) }.getOrNull() }
        ?.takeIf { it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0 }
}

@Serializable
private data class PlaceDto(
    val name: String,
    val region: String?,
    val latitude: Double,
    val longitude: Double,
    val isDeviceLocation: Boolean = false,
) {
    fun ToDomain() = place(name, region, geoPoint(latitude, longitude), isDeviceLocation)
}

private fun place.ToDto() = PlaceDto(name, region, point.latitude, point.longitude, isDeviceLocation)
