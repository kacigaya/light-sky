package app.lightsky.ui

import app.lightsky.domain.outsideWindow
import app.lightsky.domain.outsideLevel
import app.lightsky.R
import app.lightsky.data.alerts.notice
import app.lightsky.domain.daySummary
import app.lightsky.domain.nextHour
import app.lightsky.domain.nowcast
import app.lightsky.domain.nowcastSource
import app.lightsky.domain.precipitationKind
import app.lightsky.domain.precipitationUnit
import app.lightsky.domain.rainIntensity
import app.lightsky.domain.skyCondition
import app.lightsky.work.NoticeText
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rGB")
class stringsTest {
    private val context get() = RuntimeEnvironment.getApplication()
    private val res get() = context.resources
    private val zone = ZoneId.of("Europe/Berlin")

    @Test
    fun NextHourInEnglish() {
        assertEquals("Light rain starting in 12 min, stopping 35 min later.", NextHourText(res, nextHour.starting(rainIntensity.Light, 12, 35)))
        assertEquals("Heavy rain starting in 40 min.", NextHourText(res, nextHour.starting(rainIntensity.Heavy, 40, null)))
        assertEquals("Rain stopping in 20 min.", NextHourText(res, nextHour.stopping(rainIntensity.Moderate, 20)))
        assertEquals("No rain for the next hour.", NextHourText(res, nextHour.dry))
    }

    @Test
    fun DaySummaryInEnglish() {
        assertEquals("Rain until 03:00, then again later", DaySummaryText(res, daySummary.until(precipitationKind.Rain, 3, returnsLater = true)))
        assertEquals("Storms after 18:00", DaySummaryText(res, daySummary.after(precipitationKind.Storms, 18)))
        assertEquals("Overcast", DaySummaryText(res, daySummary.condition(skyCondition.Cloudy)))
        assertEquals("Sunny", ConditionLabel(res, skyCondition.Clear, isDay = true))
    }

    @Test
    fun SevereNoticeAddsLocalEndTime() {
        val text = NoticeText(context, notice.severe("Gale warning", "Gale", Instant.parse("2026-12-07T17:30:00Z")), zone)
        assertEquals("Gale warning" to "Gale Until 18:30.", text)
        assertEquals("Gale warning" to "Gale", NoticeText(context, notice.severe("Gale warning", "Gale", null), zone))
    }

    @Test
    fun RainRateUsesNowcastStart() {
        val start = Instant.parse("2026-12-07T13:18:00Z")
        val cast = nowcast(start, List(120) { it.toFloat() }, nowcastSource.OpenMeteo)
        assertEquals(2f, RateAt(cast, Instant.parse("2026-12-07T13:20:00Z")))
        assertEquals(0f, RateAt(cast, Instant.parse("2026-12-07T13:00:00Z")))
        assertEquals(0f, RateAt(null, start))
    }

    private fun Short(window: outsideWindow?) = OutsideShortTitle(res, window, 24, { "%02d:00".format((14 + it) % 24) }, { it >= 10 })

    @Test
    fun ShortOutsideTitles() {
        assertEquals("None in 24 hours", Short(null))
        assertEquals("Any time", Short(outsideWindow(0, 24, outsideLevel.Good)))
        assertEquals("Until 19:00", Short(outsideWindow(0, 5, outsideLevel.Good)))
        assertEquals("Until tomorrow 02:00", Short(outsideWindow(0, 12, outsideLevel.Good)))
        assertEquals("From 17:00", Short(outsideWindow(3, 24, outsideLevel.Good)))
        assertEquals("Tomorrow from 08:00", Short(outsideWindow(18, 24, outsideLevel.Good)))
        assertEquals("17:00–20:00", Short(outsideWindow(3, 6, outsideLevel.Good)))
        assertEquals("Fair · Tomorrow 08:00–11:00", Short(outsideWindow(18, 21, outsideLevel.Fair)))
    }

    @Test
    @Config(qualifiers = "fr-rFR")
    fun FrenchTexts() {
        assertEquals("Dès 17:00", Short(outsideWindow(3, 24, outsideLevel.Good)))
        assertEquals("Pluie faible dans 12 min, pendant 35 min.", NextHourText(res, nextHour.starting(rainIntensity.Light, 12, 35)))
        assertEquals("Orages après 18:00", DaySummaryText(res, daySummary.after(precipitationKind.Storms, 18)))
        assertEquals("Sud-ouest", CompassLabel(res, 225))
        assertEquals("1,5 mm", FormatPrecipitation(1.5, precipitationUnit.Millimeters))
        assertEquals("Position actuelle", PlaceTitle(res, null))
        assertEquals("Il y a 30 min", OffsetText(res, -30))
        assertEquals("Il y a 1 h", OffsetText(res, -60))
        assertEquals("Maintenant", OffsetText(res, -4))
        assertEquals("−2 h", EdgeText(res, -120))
        assertEquals("+30 min", EdgeText(res, 28))
        assertEquals("2 alertes en cours", res.getQuantityString(R.plurals.active_alerts, 2, 2))
        assertEquals(
            "Forte pluie dans 5 min" to "Forte pluie dans 5 min, pendant 10 min.",
            NoticeText(context, notice.rainStarting(rainIntensity.Heavy, 5, nextHour.starting(rainIntensity.Heavy, 5, 10)), zone),
        )
    }
}
