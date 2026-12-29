package app.lightsky.ui

import android.view.Surface
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import app.lightsky.domain.MoonAt
import app.lightsky.domain.geoPoint
import app.lightsky.domain.hourForecast
import java.time.Duration
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import app.lightsky.domain.HoursLuminance
import app.lightsky.domain.SkyAir
import app.lightsky.domain.SkyLook
import app.lightsky.domain.SkySceneAt
import app.lightsky.domain.SunBesideText
import app.lightsky.domain.TextLuminance
import app.lightsky.domain.skyCondition
import app.lightsky.domain.skyScene
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class skyTest {
    private val band = skyBand(textBottom = 0.8f, hoursTop = 1.35f, horizon = 0.28f)
    private val ratio = 1.9f

    private fun Contrast(tone: Color): Float = 1.05f / (tone.luminance() + 0.05f)

    private fun Skies() = skyCondition.entries.flatMap { condition ->
        (0..23).map { hour -> SkyLook(SkySceneAt(SampleForecast, SampleNow.plusSeconds(hour * 3600L), condition, 20.0)) }
    }

    @Test
    fun WhiteTextIsReadableOnEveryStillSky() {
        Skies().forEach { look ->
            for (step in 0..80) {
                val y = step / 100f
                assertTrue("text at $y", Contrast(StillSkyColor(look, band, y, ratio)) >= 4.5f)
            }
            for (step in 135..190) {
                val y = step / 100f
                assertTrue("hours at $y", Contrast(StillSkyColor(look, band, y, ratio)) >= 4.5f)
            }
        }
    }

    @Test
    fun TheShaderKeepsTheSameLimits() {
        val shader = File("src/main/res/raw/sky_final.glsl").readText()
        assertTrue(shader, "mix($TextLuminance+side".replace("0.", ".") in shader && "mix(1.,$HoursLuminance,".replace("0.", ".") in shader)
    }

    @Test
    fun TheSkyFollowsTheHours() {
        val hours = HoursFromNow(SampleForecast)
        val now = SkySceneAt(SampleForecast, hours, 0f)
        val later = SkySceneAt(SampleForecast, hours, 1f)
        val between = SkySceneAt(SampleForecast, hours, 0.5f)
        assertEquals(SkyAir(skyCondition.Cloudy), now.air)
        assertEquals(SkyAir(skyCondition.Drizzle), later.air)
        assertEquals((now.air.wet + later.air.wet) / 2, between.air.wet, 0.001f)
        assertTrue(between.elevation < now.elevation && between.elevation > later.elevation)
        assertEquals(1f, SkyLook(SkySceneAt(SampleForecast, hours, 9f)).night, 0.001f)
        assertEquals(0f, SkyLook(now).night, 0.001f)
    }

    @Test
    fun TheSunCrossesTheSkyBetweenSunriseAndSunset() {
        val day = SampleForecast.daily.first()
        val xs = (1..6).map { SkyLook(SkySceneAt(SampleForecast, day.sunrise!!.plusSeconds(it * 3600L), skyCondition.Clear, 0.0)).sunX }
        assertEquals(xs.sorted(), xs)
        assertTrue(SkySceneAt(SampleForecast, day.sunset!!.plusSeconds(60), skyCondition.Clear, 0.0).dayShare < 0f)
    }

    @Test
    fun AHighSunStaysBesideTheText() {
        val noon = skyScene(80f, 0.5f, true, 0f, 0f, SkyAir(skyCondition.Clear), 0f)
        assertTrue(SkyLook(noon).sunX < 0.3f)
        assertEquals(0.36f, SunBesideText(SkyLook(noon), 1.35f, 0.9f), 0.001f)
        val low = SkyLook(noon.copy(elevation = 5f))
        assertEquals(low.sunX, SunBesideText(low, 1.35f, 0.9f), 0.001f)
    }

    @Test
    fun AWarningShowsTheWorstSkyOfItsHours() {
        val alert = SampleAlerts.first()
        val start = alert.start!!
        fun Shot(change: (hourForecast) -> hourForecast) = WarningShot(SampleForecast.copy(hourly = SampleForecast.hourly.map(change)), alert)!!
        val storm = Shot { if (it.time == start.plusSeconds(3600)) it.copy(condition = skyCondition.Storm) else it }
        assertEquals(1f, storm.scene.air.storm, 0.001f)
        assertTrue(storm.flash > 0f)
        val calm = Shot { if (it.time.isBefore(start.minusSeconds(7200))) it.copy(condition = skyCondition.Storm) else it.copy(condition = skyCondition.Fog) }
        assertEquals(SkyAir(skyCondition.Fog), calm.scene.air)
        assertEquals(0f, calm.flash, 0.001f)
        val later = WarningShot(SampleForecast.copy(hourly = emptyList()), alert.copy(end = null))!!
        assertEquals(1f, later.scene.air.storm, 0.001f)
    }

    @Test
    fun TheMoonMovesEvenlyPastMidnight() {
        val evening = SampleNow.plusSeconds(8 * 3600L)
        val full = (0..29).map { evening.plusSeconds(it * 86_400L) }.first { MoonAt(it).age in 0.48..0.52 }
        val forecast = SampleForecast.copy(daily = SampleForecast.daily.map { it.copy(date = it.date.plusDays(Duration.between(evening, full).toDays()), sunrise = it.sunrise!!.plus(Duration.between(evening, full)), sunset = it.sunset!!.plus(Duration.between(evening, full))) })
        val xs = (0..12).map { SkyLook(SkySceneAt(forecast, full.plusSeconds(it * 900L), skyCondition.Clear, 0.0)) }
        assertTrue(xs.all { it.moon > 0f })
        val steps = xs.zipWithNext { a, b -> b.sunX - a.sunX }
        assertTrue("$steps", steps.all { it in 0.005f..0.03f })
    }

    @Test
    fun PolarNightKeepsMiddayDark() {
        val north = SampleForecast.copy(
            point = geoPoint(78.2, 15.6),
            daily = SampleForecast.daily.map { it.copy(sunrise = it.sunset, sunset = it.sunset) },
        )
        val noon = SkyLook(SkySceneAt(north, SampleNow, skyCondition.Clear, 0.0))
        assertEquals(1f, noon.night, 0.2f)
        assertTrue(noon.sunX.isFinite() && noon.sunY.isFinite())
    }

    @Test
    fun SunAndDayMarksStayWithTheHourBeforeThem() {
        val hours = HoursFromNow(SampleForecast)
        val cells = Cells(StripItems(hours, SampleForecast.daily, SampleNow, SampleForecast.zone))
        assertEquals(hours.indices.toList(), cells.map { it.index })
        assertTrue(cells[1].marks.single() is stripItem.sun)
        assertTrue(cells.any { cell -> cell.marks.any { it is stripItem.day } })
    }

    @Test
    fun OnlyTheOuterCornersOfAListAreLarge() {
        val corner = { index: Int, count: Int -> ListShape(index, count).run { listOf(topStart, bottomStart).map { it.toPx(Size(100f, 100f), Density(1f)) } } }
        assertEquals(listOf(28f, 28f), corner(0, 1))
        assertEquals(listOf(28f, 8f), corner(0, 3))
        assertEquals(listOf(8f, 8f), corner(1, 3))
        assertEquals(listOf(8f, 28f), corner(2, 3))
    }

    @Test
    fun AHeldPoseIsTheRestOfTheTilt() {
        val filter = tiltFilter()
        assertEquals(Offset.Zero, filter.Next(0f, 7f, Surface.ROTATION_0))
        assertTrue(filter.Next(-3f, 7f, Surface.ROTATION_0).x > 0f)
        assertEquals(-1f, filter.Next(9.8f, 7f, Surface.ROTATION_0).x, 0.001f)
        repeat(400) { filter.Next(-3f, 7f, Surface.ROTATION_0) }
        assertEquals(0f, filter.Next(-3f, 7f, Surface.ROTATION_0).x, 0.001f)
    }
}
