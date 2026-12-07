package app.lightsky.data.openmeteo

import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class EnsembleTest {
    private fun Fixture(name: String) = javaClass.getResource("/openmeteo/$name")!!.readText()

    private fun Column(times: List<Long>, value: (Int) -> Double?) =
        times.indices.joinToString(",", "[", "]") { value(it)?.toString() ?: "null" }

    @Test
    fun PercentileInterpolatesLinearly() {
        assertEquals(2.5, Percentile(listOf(4.0, 1.0, 3.0, 2.0), 0.5), 1e-9)
        assertEquals(4.6, Percentile(listOf(1.0, 2.0, 3.0, 4.0, 5.0), 0.9), 1e-9)
        assertEquals(7.0, Percentile(listOf(7.0), 0.1), 1e-9)
    }

    @Test
    fun RecordedResponseGivesBandsAndDays() {
        val uncertainty = ParseEnsemble(Fixture("ensemble_berlin.json"))
        assertEquals(48, uncertainty.hourly.size)
        assertEquals(listOf(LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 8)), uncertainty.daily.map { it.date })
        val (dry, wet) = uncertainty.daily
        assertEquals(40, dry.members)
        assertEquals(0, dry.wetChance)
        assertEquals(0.5, dry.highLowC, 1e-3)
        assertEquals(1.31, dry.highHighC, 1e-3)
        assertEquals(-1.51, dry.lowLowC, 1e-3)
        assertEquals(-0.89, dry.lowHighC, 1e-3)
        assertEquals(100, wet.wetChance)
        assertEquals(5.9, wet.highLowC, 1e-3)
        assertEquals(7.0, wet.highHighC, 1e-3)
    }

    @Test
    fun DaysWithFewerThanTwentyHoursAreSkipped() {
        val start = Instant.parse("2026-12-07T00:00:00Z").epochSecond
        val times = (0 until 20).map { start + 3600L * it } + (0 until 19).map { start + 86400L + 3600L * it }
        val body = """{"utc_offset_seconds":0,"hourly":{"time":${times.joinToString(",", "[", "]")},""" +
            """"temperature_2m":${Column(times) { 10.0 }},""" +
            """"temperature_2m_member01":${Column(times) { 12.0 }},""" +
            """"temperature_2m_member02":${Column(times) { 9.0 }},""" +
            """"temperature_2m_member03":${Column(times) { 11.0 }},""" +
            """"precipitation":${Column(times) { if (it == 0) 1.0 else 0.0 }},""" +
            """"precipitation_member01":${Column(times) { if (it == 0) 0.99 else 0.0 }},""" +
            """"precipitation_member02":${Column(times) { if (it == 0) 1.0 else 0.0 }},""" +
            """"precipitation_member03":${Column(times) { 0.0 }}}}"""
        val uncertainty = ParseEnsemble(body)
        assertEquals(39, uncertainty.hourly.size)
        val day = uncertainty.daily.single()
        assertEquals(LocalDate.of(2026, 12, 7), day.date)
        assertEquals(4, day.members)
        assertEquals(50, day.wetChance)
        assertEquals(11.7, day.highHighC, 1e-9)
    }
}
