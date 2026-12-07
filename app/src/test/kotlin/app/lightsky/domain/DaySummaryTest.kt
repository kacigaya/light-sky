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
    fun DryDay() = assertEquals("Dry all day", DaySummary(Day(), Hours { false }, zone))

    @Test
    fun RainUntil() = assertEquals("Rain until 15:00", DaySummary(Day(), Hours { it < 15 }, zone))

    @Test
    fun StormsAfter() = assertEquals("Storms after 18:00", DaySummary(Day(skyCondition.Storm), Hours { it >= 18 }, zone))

    @Test
    fun MostOfTheDay() = assertEquals("Rain most of the day", DaySummary(Day(), Hours { it >= 4 }, zone))

    @Test
    fun ShowerInTheMiddle() = assertEquals("Rain after 10:00", DaySummary(Day(), Hours { it in 10..12 }, zone))

    @Test
    fun RainReturns() = assertEquals("Rain until 03:00, then again later", DaySummary(Day(), Hours { it < 3 || it in 15..17 }, zone))

    @Test
    fun WithoutHoursUsesTheCondition() = assertEquals("Overcast", DaySummary(Day(skyCondition.Cloudy), emptyList(), zone))
}
