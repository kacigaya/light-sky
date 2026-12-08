package app.lightsky.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class precipitationTest {
    private fun Minutes(vararg spans: Pair<IntRange, Float>) =
        List(61) { minute -> spans.firstOrNull { minute in it.first }?.second ?: 0f }

    @Test
    fun DryHour() = assertEquals(nextHour.dry, NextHour(Minutes()))

    @Test
    fun RainStartsAndStops() =
        assertEquals(nextHour.starting(rainIntensity.Light, 12, 35), NextHour(Minutes(12..46 to 1f)))

    @Test
    fun RainStartsAndContinues() =
        assertEquals(nextHour.starting(rainIntensity.Heavy, 40, null), NextHour(Minutes(40..60 to 9f)))

    @Test
    fun RainStops() = assertEquals(nextHour.stopping(rainIntensity.Moderate, 20), NextHour(Minutes(0..19 to 3f)))

    @Test
    fun RainAllHour() = assertEquals(nextHour.allHour(rainIntensity.Light), NextHour(Minutes(0..60 to 0.1f)))

    @Test
    fun NoData() = assertEquals(nextHour.noData, NextHour(emptyList()))


    @Test
    fun RainLevelSplitsTheGraphInThreeBands() {
        assertEquals(0f, RainLevel(0f), 0.001f)
        assertEquals(1f / 3, RainLevel(LightRainLimit), 0.001f)
        assertEquals(2f / 3, RainLevel(HeavyRainLimit), 0.001f)
        assertEquals(1f, RainLevel(80f), 0.001f)
    }

}
