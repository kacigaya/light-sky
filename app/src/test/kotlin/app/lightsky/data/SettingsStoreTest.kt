package app.lightsky.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import app.lightsky.domain.alertSettings
import app.lightsky.domain.appSettings
import app.lightsky.domain.geoPoint
import app.lightsky.domain.place
import app.lightsky.domain.precipitationUnit
import app.lightsky.domain.rainSensitivity
import app.lightsky.domain.temperatureUnit
import app.lightsky.domain.themeMode
import app.lightsky.domain.windUnit
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class settingsStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val berlin = place("Berlin", "State of Berlin, Germany", geoPoint(52.52, 13.405))
    private val paris = place("Paris", "Île-de-France, France", geoPoint(48.85, 2.35))

    @Test
    fun DefaultsWhenNothingIsStored() = runTest {
        val store = settingsStore(PreferenceDataStoreFactory.create(scope = backgroundScope) {
            folder.root.resolve("settings.preferences_pb")
        })
        assertEquals(appSettings(), store.settings.first())
    }

    @Test
    fun RoundTripsEverySetting() = runTest {
        val store = settingsStore(PreferenceDataStoreFactory.create(scope = backgroundScope) {
            folder.root.resolve("settings.preferences_pb")
        })
        val alerts = alertSettings(
            rainStarting = false,
            rainStopping = true,
            severeWeather = false,
            dailySummary = true,
            sensitivity = rainSensitivity.HeavyOnly,
            snoozedUntil = Instant.ofEpochMilli(1_000),
            summaryMinute = 9 * 60 + 30,
        )
        store.SetTemperatureUnit(temperatureUnit.Fahrenheit)
        store.SetWindUnit(windUnit.Knots)
        store.SetPrecipitationUnit(precipitationUnit.Inches)
        store.SetTheme(themeMode.Dark)
        store.SetDynamicColor(false)
        store.SetAlerts(alerts)
        store.SavePlace(berlin)
        store.SavePlace(paris)
        store.SelectPlace(paris)
        store.RemovePlace(berlin)
        assertEquals(
            appSettings(
                temperature = temperatureUnit.Fahrenheit,
                wind = windUnit.Knots,
                precipitation = precipitationUnit.Inches,
                theme = themeMode.Dark,
                dynamicColor = false,
                alerts = alerts,
                savedPlaces = listOf(paris),
                selectedPlace = paris,
            ),
            store.settings.first(),
        )
    }

    @Test
    fun CorruptValuesFallBackToDefaults() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            folder.root.resolve("settings.preferences_pb")
        }
        dataStore.edit {
            it[themeKey] = "Purple"
            it[sensitivityKey] = "Loud"
            it[savedPlacesKey] = "[not json"
            it[selectedPlaceKey] = "{"
        }
        assertEquals(appSettings(), settingsStore(dataStore).settings.first())
    }

    @Test
    fun StoresDevicePointRoundedToThreeDecimals() = runTest {
        val store = settingsStore(PreferenceDataStoreFactory.create(scope = backgroundScope) {
            folder.root.resolve("settings.preferences_pb")
        })
        store.SaveDevicePoint(geoPoint(52.52001, 13.40499))
        assertEquals(geoPoint(52.52, 13.405), store.lastDevicePoint.first())
    }

    @Test
    fun CorruptDevicePointReadsAsNull() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(scope = backgroundScope) {
            folder.root.resolve("settings.preferences_pb")
        }
        val store = settingsStore(dataStore)
        listOf("not,a point", "95.0,10.0", "NaN,1.0", "52.5").forEach { text ->
            dataStore.edit { it[lastDevicePointKey] = text }
            assertNull(store.lastDevicePoint.first())
        }
    }

    @Test
    fun RemembersThatNotificationsWereAsked() = runTest {
        val store = settingsStore(PreferenceDataStoreFactory.create(scope = backgroundScope) {
            folder.root.resolve("settings.preferences_pb")
        })
        assertEquals(false, store.notificationsAsked.first())
        store.MarkNotificationsAsked()
        assertEquals(true, store.notificationsAsked.first())
    }
}
