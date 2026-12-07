package app.lightsky.data

import app.lightsky.domain.precipitationStep
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class nowcastSeriesTest {
    private val start = Instant.parse("2026-12-07T21:10:00Z")

    @Test
    fun EmptyInputIsAllZeros() = assertEquals(List(61) { 0f }, MinuteSeries(emptyList(), start))

    @Test
    fun SinglePointFillsTheWholeHour() = assertEquals(List(61) { 1.5f }, MinuteSeries(listOf(start to 1.5), start))

    @Test
    fun InterpolatesBetweenPoints() {
        val series = MinuteSeries(listOf(start to 0.0, start.plusSeconds(600) to 10.0), start)
        assertEquals(0f, series[0], 0f)
        assertEquals(5f, series[5], 0.001f)
        assertEquals(10f, series[10], 0f)
    }

    @Test
    fun HoldsFirstAndLastValuesOutsideThePoints() {
        val series = MinuteSeries(listOf(start.plusSeconds(120) to 2.0, start.plusSeconds(180) to 4.0), start)
        assertEquals(2f, series[0], 0f)
        assertEquals(2f, series[2], 0f)
        assertEquals(4f, series[3], 0f)
        assertEquals(4f, series[60], 0f)
    }

    @Test
    fun TruncatesStartToTheMinuteAndSortsPoints() {
        val series = MinuteSeries(listOf(start.plusSeconds(60) to 1.0, start to 0.0), start.plusSeconds(45))
        assertEquals(0f, series[0], 0f)
        assertEquals(1f, series[1], 0f)
    }

    @Test
    fun FallbackIsNullWithoutSteps() = assertNull(MinutelyFallback(emptyList(), start))

    @Test
    fun FallbackPlacesQuarterHourTotalsAtStepMiddles() {
        val steps = listOf(precipitationStep(start, 1.0), precipitationStep(start.plusSeconds(900), 0.0))
        val series = MinutelyFallback(steps, start)!!
        assertEquals(4f, series[7], 0.001f)
        assertEquals(3.8667f, series[8], 0.001f)
        assertEquals(2f, series[15], 0.001f)
        assertEquals(0f, series[60], 0f)
    }
}
