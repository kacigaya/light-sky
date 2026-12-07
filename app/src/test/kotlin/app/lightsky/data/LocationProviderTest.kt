package app.lightsky.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import app.lightsky.domain.appSettings
import app.lightsky.domain.geoPoint
import app.lightsky.domain.place
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LocationProviderTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val berlin = place("Berlin", null, geoPoint(52.52, 13.405))
    private val live = geoPoint(48.85, 2.35)
    private val stored = geoPoint(51.5, -0.12)

    private fun TestScope.Store() = settingsStore(PreferenceDataStoreFactory.create(scope = backgroundScope) {
        folder.root.resolve("settings.preferences_pb")
    })

    @Test
    fun SelectedPlaceWinsWithoutAskingForALiveFix() = runTest {
        var asked = 0
        val point = BackgroundPoint(appSettings(selectedPlace = berlin), Store()) {
            asked++
            live
        }
        assertEquals(berlin.point, point)
        assertEquals(0, asked)
    }

    @Test
    fun LiveFixBeatsStoredPoint() = runTest {
        val store = Store()
        store.SaveDevicePoint(stored)
        assertEquals(live, BackgroundPoint(appSettings(), store) { live })
    }

    @Test
    fun StoredPointIsUsedWhenNoLiveFix() = runTest {
        val store = Store()
        store.SaveDevicePoint(stored)
        assertEquals(stored, BackgroundPoint(appSettings(), store) { null })
    }

    @Test
    fun NullWhenNothingIsKnown() = runTest {
        assertNull(BackgroundPoint(appSettings(), Store()) { null })
    }
}
