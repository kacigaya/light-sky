package app.lightsky.data.alerts

import app.lightsky.domain.alertKind
import app.lightsky.domain.alertSeverity
import app.lightsky.domain.alertSettings
import app.lightsky.domain.nextHour
import app.lightsky.domain.rainIntensity
import app.lightsky.domain.rainSensitivity
import app.lightsky.domain.weatherAlert
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class alertRulesTest {
    private val now = Instant.parse("2026-12-07T10:00:00Z")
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
        val light = Decide(now, on, Rain(12, 20, 1f), emptyList(), alertMemory()).first.single()
        assertEquals(alertKind.RainStarting, light.kind)
        assertEquals(notice.rainStarting(rainIntensity.Light, 12, nextHour.starting(rainIntensity.Light, 12, 8)), light.notice)
        val moderate = Decide(now, on, Rain(12, 20, 3f), emptyList(), alertMemory()).first.single().notice
        assertEquals(rainIntensity.Moderate, (moderate as notice.rainStarting).intensity)
        val heavy = Decide(now, on, Rain(12, 20, 8f), emptyList(), alertMemory()).first.single().notice
        assertEquals(rainIntensity.Heavy, (heavy as notice.rainStarting).intensity)
    }

    @Test
    fun RainStartingRecordsTimeAndHonoursCooldown() {
        val fresh = Decide(now, on, Rain(12, 20), emptyList(), alertMemory())
        assertEquals(now, fresh.second.notifiedStartAt)
        assertTrue(Decide(now, on, Rain(12, 20), emptyList(), alertMemory(notifiedStartAt = now.minusSeconds(30 * 60))).first.isEmpty())
        assertEquals(1, Decide(now, on, Rain(12, 20), emptyList(), alertMemory(notifiedStartAt = now.minusSeconds(60 * 60))).first.size)
    }

    @Test
    fun RainStartingNeedsAnHourLookaheadAndTheSetting() {
        assertTrue(Decide(now, on, Rain(61, 70), emptyList(), alertMemory()).first.isEmpty())
        assertTrue(Decide(now, on.copy(rainStarting = false), Rain(12, 20), emptyList(), alertMemory()).first.isEmpty())
    }

    @Test
    fun RainStoppingNotifiesWithinHalfAnHourOnly() {
        val stopping = Decide(now, on, Rain(0, 5), emptyList(), alertMemory())
        assertEquals(listOf(alertKind.RainStopping), stopping.first.map { it.kind })
        assertEquals(notice.rainStopping(5, nextHour.stopping(rainIntensity.Light, 5)), stopping.first.single().notice)
        assertEquals(now, stopping.second.notifiedStopAt)
        assertTrue(Decide(now, on, Rain(0, 31), emptyList(), alertMemory()).first.isEmpty())
        assertTrue(Decide(now, on.copy(rainStopping = false), Rain(0, 5), emptyList(), alertMemory()).first.isEmpty())
    }

    @Test
    fun RainStoppingHonoursCooldown() {
        val recent = alertMemory(notifiedStopAt = now.minusSeconds(10 * 60))
        assertTrue(Decide(now, on, Rain(0, 5), emptyList(), recent).first.isEmpty())
        val old = alertMemory(notifiedStopAt = now.minusSeconds(60 * 60))
        assertEquals(1, Decide(now, on, Rain(0, 5), emptyList(), old).first.size)
    }

    @Test
    fun SensitivityRaisesTheBar() {
        val heavyOnly = on.copy(sensitivity = rainSensitivity.HeavyOnly)
        assertTrue(Decide(now, heavyOnly, Rain(12, 20, 1f), emptyList(), alertMemory()).first.isEmpty())
        assertEquals(1, Decide(now, heavyOnly, Rain(12, 20, 8f), emptyList(), alertMemory()).first.size)
    }

    @Test
    fun SnoozeSuppressesNotificationsButKeepsMemory() {
        val snoozed = on.copy(snoozedUntil = now.plusSeconds(3600))
        val (notes, memory) = Decide(now, snoozed, Rain(0, 5), listOf(Alert("a", alertSeverity.Severe)), alertMemory())
        assertTrue(notes.isEmpty())
        assertEquals(emptySet<String>(), memory.notifiedUris)
        assertTrue(memory.lastRaining)
        assertEquals(1, Decide(now, on.copy(snoozedUntil = now), Rain(0, 5), emptyList(), alertMemory()).first.size)
    }

    @Test
    fun SevereAlertsNotifyOncePerUriAtModerateOrAbove() {
        val alerts = listOf(
            Alert("a", alertSeverity.Moderate),
            Alert("b", alertSeverity.Minor),
            Alert("c", alertSeverity.Unknown),
            Alert("d", alertSeverity.Extreme, end = Instant.parse("2026-12-07T17:30:00Z")),
        )
        val (notes, memory) = Decide(now, on, null, alerts, alertMemory())
        assertTrue(notes.all { it.kind == alertKind.Severe })
        assertEquals(
            listOf(notice.severe("Warning a", "Gale", null), notice.severe("Warning d", "Gale", Instant.parse("2026-12-07T17:30:00Z"))),
            notes.map { it.notice },
        )
        assertEquals(setOf("a", "d"), memory.notifiedUris)
        assertTrue(Decide(now, on, null, alerts, memory).first.isEmpty())
    }

    @Test
    fun SevereMemoryPrunesGoneAlertsSoTheyNotifyAgainWhenBack() {
        val (none, pruned) = Decide(now, on, null, listOf(Alert("a", alertSeverity.Severe)), alertMemory(notifiedUris = setOf("a", "old")))
        assertTrue(none.isEmpty())
        assertEquals(setOf("a"), pruned.notifiedUris)
        val (gone, cleared) = Decide(now, on, null, emptyList(), pruned)
        assertTrue(gone.isEmpty())
        assertEquals(emptySet<String>(), cleared.notifiedUris)
        assertEquals(1, Decide(now, on, null, listOf(Alert("a", alertSeverity.Severe)), cleared).first.size)
    }

    @Test
    fun FailedAlertFetchKeepsSevereMemory() {
        val memory = alertMemory(notifiedUris = setOf("a"))
        val (notes, next) = Decide(now, on, null, null, memory)
        assertTrue(notes.isEmpty())
        assertEquals(setOf("a"), next.notifiedUris)
    }

    @Test
    fun SevereDisabledSendsNothing() {
        val (notes, _) = Decide(now, on.copy(severeWeather = false), null, listOf(Alert("a", alertSeverity.Extreme)), alertMemory())
        assertTrue(notes.isEmpty())
    }

    @Test
    fun MissingRatesLeaveRainMemoryUntouched() {
        val memory = alertMemory(lastRaining = true, notifiedStartAt = now.minusSeconds(60))
        val (notes, next) = Decide(now, on, null, emptyList(), memory)
        assertTrue(notes.isEmpty())
        assertEquals(memory, next)
    }
}
