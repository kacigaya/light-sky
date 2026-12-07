package app.lightsky.data.alerts

import app.lightsky.domain.alertKind
import app.lightsky.domain.alertSeverity
import app.lightsky.domain.alertSettings
import app.lightsky.domain.rainSensitivity
import app.lightsky.domain.weatherAlert
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class alertRulesTest {
    private val now = Instant.parse("2026-12-07T10:00:00Z")
    private val zone = ZoneId.of("Europe/Berlin")
    private val on = alertSettings(rainStarting = true, rainStopping = true, severeWeather = true)

    private fun Rain(from: Int, end: Int = 61, rate: Float = 1f) = List(61) { if (it in from until end) rate else 0f }

    private fun Alert(uri: String, severity: alertSeverity, end: Instant? = null) = weatherAlert(
        title = "Warning $uri",
        severity = severity,
        start = null,
        end = end,
        description = "Gale",
        regions = "Coast",
        uri = uri,
    )

    @Test
    fun ThresholdFollowsSensitivity() {
        assertEquals(0.1f, RainThreshold(rainSensitivity.AnyRain), 0f)
        assertEquals(2.5f, RainThreshold(rainSensitivity.Moderate), 0f)
        assertEquals(7.6f, RainThreshold(rainSensitivity.HeavyOnly), 0f)
    }

    @Test
    fun StateFindsNextStartAndStop() {
        assertEquals(rainState(false, 12, null), RainStateOf(Rain(12, 20), 0.1f))
        assertEquals(rainState(true, null, 5), RainStateOf(Rain(0, 5), 0.1f))
        assertEquals(rainState(true, null, null), RainStateOf(Rain(0), 0.1f))
        assertEquals(rainState(false, null, null), RainStateOf(Rain(61, 61), 0.1f))
        assertEquals(rainState(false, null, null), RainStateOf(emptyList(), 0.1f))
    }

    @Test
    fun RainStartingTitleFollowsPeakIntensity() {
        val light = Decide(now, on, Rain(12, 20, 1f), emptyList(), alertMemory(), zone).first.single()
        assertEquals(alertKind.RainStarting, light.kind)
        assertEquals("Light rain starting in 12 min", light.title)
        assertEquals("Light rain starting in 12 min, stopping 8 min later.", light.text)
        assertEquals("Rain starting in 12 min", Decide(now, on, Rain(12, 20, 3f), emptyList(), alertMemory(), zone).first.single().title)
        assertEquals("Heavy rain starting in 12 min", Decide(now, on, Rain(12, 20, 8f), emptyList(), alertMemory(), zone).first.single().title)
    }

    @Test
    fun RainStartingRecordsTimeAndHonoursCooldown() {
        val fresh = Decide(now, on, Rain(12, 20), emptyList(), alertMemory(), zone)
        assertEquals(now, fresh.second.notifiedStartAt)
        assertTrue(Decide(now, on, Rain(12, 20), emptyList(), alertMemory(notifiedStartAt = now.minusSeconds(30 * 60)), zone).first.isEmpty())
        assertEquals(1, Decide(now, on, Rain(12, 20), emptyList(), alertMemory(notifiedStartAt = now.minusSeconds(60 * 60)), zone).first.size)
    }

    @Test
    fun RainStartingNeedsAnHourLookaheadAndTheSetting() {
        assertTrue(Decide(now, on, Rain(61, 70), emptyList(), alertMemory(), zone).first.isEmpty())
        assertTrue(Decide(now, on.copy(rainStarting = false), Rain(12, 20), emptyList(), alertMemory(), zone).first.isEmpty())
    }

    @Test
    fun RainStoppingNotifiesWithinHalfAnHourOnly() {
        val stopping = Decide(now, on, Rain(0, 5), emptyList(), alertMemory(), zone)
        assertEquals(listOf(alertKind.RainStopping), stopping.first.map { it.kind })
        assertEquals("Rain stopping in 5 min", stopping.first.single().title)
        assertEquals(now, stopping.second.notifiedStopAt)
        assertTrue(Decide(now, on, Rain(0, 31), emptyList(), alertMemory(), zone).first.isEmpty())
        assertTrue(Decide(now, on.copy(rainStopping = false), Rain(0, 5), emptyList(), alertMemory(), zone).first.isEmpty())
    }

    @Test
    fun RainStoppingHonoursCooldown() {
        val recent = alertMemory(notifiedStopAt = now.minusSeconds(10 * 60))
        assertTrue(Decide(now, on, Rain(0, 5), emptyList(), recent, zone).first.isEmpty())
        val old = alertMemory(notifiedStopAt = now.minusSeconds(60 * 60))
        assertEquals(1, Decide(now, on, Rain(0, 5), emptyList(), old, zone).first.size)
    }

    @Test
    fun SensitivityRaisesTheBar() {
        val heavyOnly = on.copy(sensitivity = rainSensitivity.HeavyOnly)
        assertTrue(Decide(now, heavyOnly, Rain(12, 20, 1f), emptyList(), alertMemory(), zone).first.isEmpty())
        assertEquals(1, Decide(now, heavyOnly, Rain(12, 20, 8f), emptyList(), alertMemory(), zone).first.size)
    }

    @Test
    fun SnoozeSuppressesNotificationsButKeepsMemory() {
        val snoozed = on.copy(snoozedUntil = now.plusSeconds(3600))
        val (notes, memory) = Decide(now, snoozed, Rain(0, 5), listOf(Alert("a", alertSeverity.Severe)), alertMemory(), zone)
        assertTrue(notes.isEmpty())
        assertEquals(emptySet<String>(), memory.notifiedUris)
        assertTrue(memory.lastRaining)
        assertEquals(1, Decide(now, on.copy(snoozedUntil = now), Rain(0, 5), emptyList(), alertMemory(), zone).first.size)
    }

    @Test
    fun SevereAlertsNotifyOncePerUriAtModerateOrAbove() {
        val alerts = listOf(
            Alert("a", alertSeverity.Moderate),
            Alert("b", alertSeverity.Minor),
            Alert("c", alertSeverity.Unknown),
            Alert("d", alertSeverity.Extreme, end = Instant.parse("2026-12-07T17:30:00Z")),
        )
        val (notes, memory) = Decide(now, on, null, alerts, alertMemory(), zone)
        assertEquals(listOf("Warning a", "Warning d"), notes.map { it.title })
        assertTrue(notes.all { it.kind == alertKind.Severe })
        assertEquals("Gale", notes[0].text)
        assertEquals("Gale Until 18:30.", notes[1].text)
        assertEquals(setOf("a", "d"), memory.notifiedUris)
        assertTrue(Decide(now, on, null, alerts, memory, zone).first.isEmpty())
    }

    @Test
    fun SevereMemoryPrunesGoneAlertsSoTheyNotifyAgainWhenBack() {
        val (none, pruned) = Decide(now, on, null, listOf(Alert("a", alertSeverity.Severe)), alertMemory(notifiedUris = setOf("a", "old")), zone)
        assertTrue(none.isEmpty())
        assertEquals(setOf("a"), pruned.notifiedUris)
        val (gone, cleared) = Decide(now, on, null, emptyList(), pruned, zone)
        assertTrue(gone.isEmpty())
        assertEquals(emptySet<String>(), cleared.notifiedUris)
        assertEquals(1, Decide(now, on, null, listOf(Alert("a", alertSeverity.Severe)), cleared, zone).first.size)
    }

    @Test
    fun FailedAlertFetchKeepsSevereMemory() {
        val memory = alertMemory(notifiedUris = setOf("a"))
        val (notes, next) = Decide(now, on, null, null, memory, zone)
        assertTrue(notes.isEmpty())
        assertEquals(setOf("a"), next.notifiedUris)
    }

    @Test
    fun SevereDisabledSendsNothing() {
        val (notes, _) = Decide(now, on.copy(severeWeather = false), null, listOf(Alert("a", alertSeverity.Extreme)), alertMemory(), zone)
        assertTrue(notes.isEmpty())
    }

    @Test
    fun MissingRatesLeaveRainMemoryUntouched() {
        val memory = alertMemory(lastRaining = true, notifiedStartAt = now.minusSeconds(60))
        val (notes, next) = Decide(now, on, null, emptyList(), memory, zone)
        assertTrue(notes.isEmpty())
        assertEquals(memory, next)
    }
}
