package app.lightsky.domain

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class daySummaryTest {
    private val zone = ZoneId.of("Europe/Berlin")
    private val date = LocalDate.of(2026, 12, 7)

    private fun Day(condition: skyCondition = skyCondition.Rain) =
        dayForecast(date, condition, 5.0, 10.0, 80, 4.0, null, null, 1.0, 20.0)

    private fun Hours(wet: (Int) -> Boolean) = (0..23).map { hour ->
        hourForecast(date.atTime(hour, 0).atZone(zone).toInstant(), 8.0, skyCondition.Cloudy, true, if (wet(hour)) 80 else 10, 0.0)
    }

    @Test
    fun DryDay() = assertEquals(daySummary.dryAllDay, DaySummary(Day(), Hours { false }, zone))

    @Test
    fun RainUntil() = assertEquals(daySummary.until(precipitationKind.Rain, 15, returnsLater = false), DaySummary(Day(), Hours { it < 15 }, zone))

    @Test
    fun StormsAfter() = assertEquals(daySummary.after(precipitationKind.Storms, 18), DaySummary(Day(skyCondition.Storm), Hours { it >= 18 }, zone))

    @Test
    fun MostOfTheDay() = assertEquals(daySummary.mostOfTheDay(precipitationKind.Rain), DaySummary(Day(), Hours { it >= 4 }, zone))

    @Test
    fun ShowerInTheMiddle() = assertEquals(daySummary.after(precipitationKind.Rain, 10), DaySummary(Day(), Hours { it in 10..12 }, zone))

    @Test
    fun RainReturns() = assertEquals(daySummary.until(precipitationKind.Rain, 3, returnsLater = true), DaySummary(Day(), Hours { it < 3 || it in 15..17 }, zone))

    @Test
    fun WithoutHoursUsesTheCondition() = assertEquals(daySummary.condition(skyCondition.Cloudy), DaySummary(Day(skyCondition.Cloudy), emptyList(), zone))
}
