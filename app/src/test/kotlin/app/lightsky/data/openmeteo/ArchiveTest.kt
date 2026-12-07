package app.lightsky.data.openmeteo

import app.lightsky.domain.pastDay
import app.lightsky.domain.skyCondition
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ArchiveTest {
    private fun Fixture(name: String) = javaClass.getResource("/openmeteo/$name")!!.readText()

    private fun Day(date: String, maxC: Double, minC: Double) =
        pastDay(LocalDate.parse(date), skyCondition.Clear, minC, maxC, 0.0)

    @Test
    fun RecordedArchiveGivesEveryDay() {
        val days = ParsePastDays(Fixture("archive_berlin_3y.json"))
        assertEquals(1096, days.size)
        assertEquals(LocalDate.of(2022, 1, 1), days.first().date)
        assertEquals(LocalDate.of(2024, 12, 31), days.last().date)
    }

    @Test
    fun DaysWithoutTemperatureAreSkipped() {
        val body = """{"daily":{"time":["2024-01-01","2024-01-02"],"weather_code":[0,3],""" +
            """"temperature_2m_max":[null,5.0],"temperature_2m_min":[1.0,-2.0],"precipitation_sum":[0.0,null]}}"""
        val days = ParsePastDays(body)
        assertEquals(listOf(LocalDate.of(2024, 1, 2)), days.map { it.date })
        assertEquals(0.0, days.single().precipitationMm, 0.0)
    }

    @Test
    fun NormalWindowWrapsYearsAndCountsEachYear() {
        val days = listOf(
            Day("2023-12-29", 4.0, -1.0),
            Day("2023-12-28", 40.0, -20.0),
            Day("2024-01-04", 8.0, 2.0),
            Day("2020-01-02", 10.0, -3.0),
        )
        val normal = NormalFor(days, LocalDate.of(2025, 1, 1))!!
        assertEquals(22.0 / 3, normal.usualHighC, 1e-9)
        assertEquals(-2.0 / 3, normal.usualLowC, 1e-9)
        assertEquals(days[3], normal.recordHigh)
        assertEquals(days[3], normal.recordLow)
        assertEquals(3, normal.years)
        assertNull(NormalFor(emptyList(), LocalDate.of(2025, 1, 1)))
    }

    @Test
    fun LeapDayUsesCalendarDayAcrossNonLeapYears() {
        val days = listOf(
            Day("2023-03-02", 6.0, 0.0),
            Day("2019-02-26", 2.0, -2.0),
            Day("2019-03-04", 30.0, 20.0),
        )
        val normal = NormalFor(days, LocalDate.of(2024, 2, 29))!!
        assertEquals(4.0, normal.usualHighC, 1e-9)
        assertEquals(2, normal.years)
    }

    @Test
    fun RecordedThreeYearsGiveNormalForJuly() {
        val days = ParsePastDays(Fixture("archive_berlin_3y.json"))
        val normal = NormalFor(days, LocalDate.of(2025, 7, 1))!!
        assertEquals(23.819047619, normal.usualHighC, 1e-6)
        assertEquals(14.623809524, normal.usualLowC, 1e-6)
        assertEquals(LocalDate.of(2024, 6, 29), normal.recordHigh.date)
        assertEquals(28.9, normal.recordHigh.maxC, 1e-9)
        assertEquals(LocalDate.of(2023, 6, 29), normal.recordLow.date)
        assertEquals(3, normal.years)
    }
}
