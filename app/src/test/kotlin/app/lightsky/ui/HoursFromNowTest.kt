package app.lightsky.ui

import app.lightsky.domain.skyCondition
import org.junit.Assert.assertEquals
import org.junit.Test

class hoursFromNowTest {
    @Test
    fun NowChipShowsCurrentConditionsAndLaterHoursKeepTheForecast() {
        val current = SampleForecast.current.copy(temperatureC = 2.0, condition = skyCondition.Clear, isDay = false)
        val hours = HoursFromNow(SampleForecast.copy(current = current))
        assertEquals(SampleForecast.hourly.first().time, hours.first().time)
        assertEquals(2.0, hours.first().temperatureC, 0.0)
        assertEquals(skyCondition.Clear, hours.first().condition)
        assertEquals(false, hours.first().isDay)
        assertEquals(SampleForecast.hourly.first().precipitationProbability, hours.first().precipitationProbability)
        assertEquals(SampleForecast.hourly[1], hours[1])
    }
}
