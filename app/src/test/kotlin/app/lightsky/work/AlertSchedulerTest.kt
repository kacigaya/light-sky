package app.lightsky.work

import app.lightsky.domain.DefaultConditions
import app.lightsky.domain.alertSettings
import app.lightsky.domain.conditionAlert
import app.lightsky.domain.conditionKind
import java.time.Duration
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class alertSchedulerTest {
    @Test
    fun SummaryWaitsForTheChosenTimeToday() {
        val now = LocalDateTime.of(2026, 12, 7, 6, 15)
        assertEquals(Duration.ofMinutes(75).toMillis(), DelayUntilSummary(now, 7 * 60 + 30))
    }

    @Test
    fun SummaryMovesToTomorrowOnceTheTimeHasPassed() {
        val now = LocalDateTime.of(2026, 12, 7, 9, 0)
        assertEquals(Duration.ofHours(22).toMillis(), DelayUntilSummary(now, 7 * 60))
        assertEquals(Duration.ofHours(24).toMillis(), DelayUntilSummary(now, 9 * 60))
    }

    @Test
    fun DailyWorkRunsForTheSummaryOrAnyConditionAlert() {
        assertEquals(false, NeedsDailyWork(alertSettings(dailySummary = false)))
        assertEquals(true, NeedsDailyWork(alertSettings(dailySummary = true)))
        assertEquals(true, NeedsDailyWork(alertSettings(conditions = DefaultConditions + (conditionKind.Cold to conditionAlert(true, 0)))))
    }

    @Test
    fun EachSummaryTimeHasItsOwnWork() {
        assertEquals("daily-summary-420", SummaryWorkName(7 * 60))
        assertEquals("daily-summary-570", SummaryWorkName(9 * 60 + 30))
    }
}
