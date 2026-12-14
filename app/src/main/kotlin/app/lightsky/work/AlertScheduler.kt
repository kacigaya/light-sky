package app.lightsky.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import app.lightsky.domain.alertSettings
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

private const val RainWork = "rain-alerts"
private const val SummaryWork = "daily-summary"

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
    if (settings.dailySummary) {
        val request = PeriodicWorkRequestBuilder<dailySummaryWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(DelayUntilSevenAm(), TimeUnit.MILLISECONDS)
            .build()
        work.enqueueUniquePeriodicWork(SummaryWork, ExistingPeriodicWorkPolicy.UPDATE, request)
    } else {
        work.cancelUniqueWork(SummaryWork)
    }
}

private fun DelayUntilSevenAm(): Long {
    val now = LocalDateTime.now()
    val next = now.toLocalDate().atTime(LocalTime.of(7, 0)).let { if (it.isAfter(now)) it else it.plusDays(1) }
    return Duration.between(now, next).toMillis()
}
