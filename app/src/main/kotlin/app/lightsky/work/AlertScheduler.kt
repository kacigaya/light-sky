package app.lightsky.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import app.lightsky.domain.SummaryMinutes
import app.lightsky.domain.SummaryStepMinutes
import app.lightsky.domain.alertSettings
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

private const val RainWork = "rain-alerts"
private const val SummaryWork = "daily-summary"

fun SummaryWorkName(minute: Int) = "$SummaryWork-$minute"

private val SummaryWorkNames = listOf(SummaryWork) + (SummaryMinutes step SummaryStepMinutes).map(::SummaryWorkName)

fun ScheduleAlerts(context: Context, settings: alertSettings) {
    val work = WorkManager.getInstance(context)
    if (settings.rainStarting || settings.rainStopping || settings.severeWeather) {
        val request = PeriodicWorkRequestBuilder<rainAlertWorker>(15, TimeUnit.MINUTES)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .setRequiresBatteryNotLow(true)
                    .build(),
            )
            .build()
        work.enqueueUniquePeriodicWork(RainWork, ExistingPeriodicWorkPolicy.KEEP, request)
    } else {
        work.cancelUniqueWork(RainWork)
    }
    if (NeedsDailyWork(settings)) {
        val request = PeriodicWorkRequestBuilder<dailySummaryWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(DelayUntilSummary(LocalDateTime.now(), settings.summaryMinute), TimeUnit.MILLISECONDS)
            .build()
        val keep = SummaryWorkName(settings.summaryMinute)
        SummaryWorkNames.filter { it != keep }.forEach(work::cancelUniqueWork)
        work.enqueueUniquePeriodicWork(keep, ExistingPeriodicWorkPolicy.KEEP, request)
    } else {
        SummaryWorkNames.forEach(work::cancelUniqueWork)
    }
}

fun NeedsDailyWork(settings: alertSettings) = settings.dailySummary || settings.conditions.values.any { it.on }

fun DelayUntilSummary(now: LocalDateTime, minute: Int): Long {
    val next = now.toLocalDate().atTime(LocalTime.of(minute / 60, minute % 60)).let { if (it.isAfter(now)) it else it.plusDays(1) }
    return Duration.between(now, next).toMillis()
}
