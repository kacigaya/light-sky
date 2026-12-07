package app.lightsky.data

import org.junit.Assert.assertEquals
import org.junit.Test

class weatherTest {
    private fun Minutes(vararg spans: Pair<IntRange, Float>) =
        List(61) { minute -> spans.firstOrNull { minute in it.first }?.second ?: 0f }

    @Test
    fun DryHour() = assertEquals("No rain for the next hour.", NextHourSummary(Minutes()))

    @Test
    fun RainStartsAndStops() =
        assertEquals("Light rain starting in 12 min, stopping 35 min later.", NextHourSummary(Minutes(12..46 to 1f)))

    @Test
    fun RainStartsAndContinues() =
        assertEquals("Heavy rain starting in 40 min.", NextHourSummary(Minutes(40..60 to 9f)))

    @Test
    fun RainStops() = assertEquals("Rain stopping in 20 min.", NextHourSummary(Minutes(0..19 to 3f)))

    @Test
    fun RainAllHour() = assertEquals("Light rain for the hour.", NextHourSummary(Minutes(0..60 to 0.1f)))

    @Test
    fun NoData() = assertEquals("No rain data for the next hour.", NextHourSummary(emptyList()))

    @Test
    fun SampleMatchesTheMockups() =
        assertEquals("Rain starting in 12 min, stopping 35 min later.", NextHourSummary(SampleWeather.rainPerMinute))

    @Test
    fun RainLevelSplitsTheGraphInThreeBands() {
        assertEquals(0f, RainLevel(0f), 0.001f)
        assertEquals(1f / 3, RainLevel(LightRainLimit), 0.001f)
        assertEquals(2f / 3, RainLevel(HeavyRainLimit), 0.001f)
        assertEquals(1f, RainLevel(80f), 0.001f)
    }

    @Test
    fun ClockWrapsAroundMidnight() {
        assertEquals("14:20", ClockLabel(14 * 60 + 20))
        assertEquals("00:10", ClockLabel(24 * 60 + 10))
        assertEquals("23:50", ClockLabel(-10))
    }
}
