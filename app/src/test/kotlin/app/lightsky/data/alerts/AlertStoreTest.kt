package app.lightsky.data.alerts

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import app.lightsky.domain.alertKind
import app.lightsky.domain.sentAlert
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class alertStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun RoundTripsMemory() = runTest {
        val store = alertStore(PreferenceDataStoreFactory.create(scope = backgroundScope) { folder.root.resolve("alerts.preferences_pb") })
        val memory = alertMemory(
            lastRaining = true,
            notifiedStartAt = Instant.ofEpochSecond(100),
            notifiedStopAt = Instant.ofEpochSecond(200),
            notifiedUris = setOf("a", "b"),
            lastSummaryDate = LocalDate.of(2026, 12, 7),
        )
        store.SaveMemory(memory)
        assertEquals(memory, store.Memory())
    }

    @Test
    fun KeepsTwentyNewestSentAlertsFirst() = runTest {
        val store = alertStore(PreferenceDataStoreFactory.create(scope = backgroundScope) { folder.root.resolve("alerts.preferences_pb") })
        repeat(25) { store.Add(sentAlert(alertKind.RainStarting, "t$it", "d", Instant.ofEpochSecond(it.toLong()))) }
        val recent = store.recent.first()
        assertEquals(20, recent.size)
        assertEquals("t24", recent.first().title)
        assertEquals("t5", recent.last().title)
    }
}
