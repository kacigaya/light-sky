package app.lightsky.domain

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ideasTest {
    private fun Hour(rain: Int = 0, wind: Double = 10.0, feels: Double = 15.0, gust: Double = 20.0, uv: Double = 0.0, temperature: Double = 15.0, day: Boolean = true) = hourForecast(
        time = Instant.EPOCH,
        temperatureC = temperature,
        condition = skyCondition.Clear,
        isDay = day,
        precipitationProbability = rain,
        precipitationMm = 0.0,
        feelsLikeC = feels,
        windSpeedKmh = wind,
        windGustKmh = gust,
        uvIndex = uv,
    )

    @Test
    fun MoonMatchesKnownPhases() {
        val full = MoonAt(Instant.parse("2026-12-24T01:28:00Z"))
        assertEquals(moonPhase.Full, full.phase)
        assertEquals(100, full.litPercent)
        val new = MoonAt(Instant.parse("2026-12-09T00:52:00Z"))
        assertEquals(moonPhase.New, new.phase)
        assertEquals(true, new.litPercent <= 1)
        val before = MoonAt(Instant.parse("2026-12-07T13:20:00Z"))
        assertEquals(moonPhase.WaningCrescent, before.phase)
        assertEquals(false, before.nextIsFull)
        assertEquals(2, before.daysToNext)
    }

    @Test
    fun RatesHoursForEachActivity() {
        assertEquals(outsideRating(outsideLevel.Good, null), RateHour(Hour(), outsideActivity.Walk))
        assertEquals(outsideRating(outsideLevel.Poor, outsideReason.rain(60)), RateHour(Hour(rain = 60), outsideActivity.Walk))
        assertEquals(outsideRating(outsideLevel.Fair, outsideReason.rain(25)), RateHour(Hour(rain = 25), outsideActivity.Run))
        assertEquals(outsideRating(outsideLevel.Good, null), RateHour(Hour(rain = 25), outsideActivity.Walk))
        assertEquals(outsideRating(outsideLevel.Fair, outsideReason.feels(24.0)), RateHour(Hour(feels = 24.0), outsideActivity.Run))
        assertEquals(outsideRating(outsideLevel.Poor, outsideReason.wind(50.0)), RateHour(Hour(wind = 50.0), outsideActivity.Ride))
        assertEquals(outsideRating(outsideLevel.Fair, outsideReason.dark), RateHour(Hour(day = false), outsideActivity.Ride))
    }

    @Test
    fun BestWindowPrefersTheLongestGoodRun() {
        val g = outsideLevel.Good
        val f = outsideLevel.Fair
        val p = outsideLevel.Poor
        assertEquals(outsideWindow(4, 7, g), BestWindow(listOf(p, g, g, f, g, g, g, p)))
        assertEquals(outsideWindow(1, 3, f), BestWindow(listOf(p, f, f, p)))
        assertNull(BestWindow(listOf(p, p)))
    }

    @Test
    fun PollenUsesTheWorstKind() {
        assertEquals(pollenLevel.None, PollenLevel(pollenKind.Birch, 9.0))
        assertEquals(pollenLevel.Low, PollenLevel(pollenKind.Birch, 10.0))
        assertEquals(pollenLevel.VeryHigh, PollenLevel(pollenKind.Grass, 300.0))
        val hour = airQualityHour(Instant.EPOCH, 10, 0.0, 0.0, 0.0, 0.0, mapOf(pollenKind.Birch to 70.0, pollenKind.Grass to 20.0))
        assertEquals(pollenReading(pollenLevel.Moderate, pollenKind.Birch), PollenAt(hour))
        assertNull(PollenAt(hour.copy(pollen = emptyMap())))
    }

    @Test
    fun ConditionAlertsFindTheFirstHourOverTheLimit() {
        val hours = listOf(Hour(gust = 40.0, temperature = 3.0), Hour(gust = 65.0, uv = 6.4, temperature = -1.0))
        val on = DefaultConditions.mapValues { it.value.copy(on = true) }
        assertEquals(
            listOf(conditionKind.Cold to hours[1], conditionKind.HighUv to hours[1], conditionKind.StrongWind to hours[1]),
            ConditionsAhead(on, hours),
        )
        assertEquals(emptyList<Pair<conditionKind, hourForecast>>(), ConditionsAhead(DefaultConditions, hours))
        assertEquals(100, StepLimit(conditionKind.StrongWind, 100, 1))
        assertEquals(-10, StepLimit(conditionKind.Cold, -10, -1))
        assertEquals(4, StepLimit(conditionKind.HighUv, 3, 1))
    }

    @Test
    fun ConditionAlertsSkipHoursThatHavePassed() {
        val zone = java.time.ZoneId.of("Europe/Berlin")
        val start = java.time.LocalDate.of(2026, 12, 7).atStartOfDay(zone).toInstant()
        val hours = (0..30).map { Hour().copy(time = start.plusSeconds(it * 3600L)) }
        val left = HoursLeftToday(hours, start.plusSeconds(14 * 3600L + 1200), zone)
        assertEquals((14..23).map { start.plusSeconds(it * 3600L) }, left.map { it.time })
    }

    @Test
    fun TilesMoveAndNormalize() {
        val moved = MoveTile(DefaultTiles, 0, 2)
        assertEquals(listOf(tileKind.Wind, tileKind.Humidity, tileKind.Outside), moved.take(3).map { it.kind })
        assertEquals(DefaultTiles, MoveTile(DefaultTiles, 0, 99))
        assertEquals(DefaultTiles, NormalizeTiles(emptyList()))
    }
}
