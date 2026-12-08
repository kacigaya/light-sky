package app.lightsky.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import app.lightsky.R
import app.lightsky.data.BackgroundPoint
import app.lightsky.data.appGraph
import app.lightsky.domain.DaySummary
import app.lightsky.domain.alertKind
import app.lightsky.domain.sentAlert
import app.lightsky.lightSkyApplication
import app.lightsky.ui.ConditionLabel
import app.lightsky.ui.DaySummaryText
import app.lightsky.ui.FormatTemperature
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

private const val DailySummaryId = 3

class dailySummaryWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): ListenableWorker.Result = try {
        Summarize((applicationContext as lightSkyApplication).graph)
        ListenableWorker.Result.success()
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        ListenableWorker.Result.success()
    }

    private suspend fun Summarize(graph: appGraph) {
        val settings = graph.settings.settings.first()
        if (!settings.alerts.dailySummary) return
        val point = BackgroundPoint(settings, graph.settings, graph.location::Current) ?: return
        val forecast = graph.forecasts.Forecast(point).value
        val today = LocalDate.now(forecast.zone)
        val store = graph.alerts
        val memory = store.Memory()
        if (memory.lastSummaryDate == today) return
        val day = forecast.daily.firstOrNull() ?: return
        val unit = settings.temperature
        val res = applicationContext.resources
        val title = settings.selectedPlace?.let { res.getString(R.string.notification_today_in, it.name) }
            ?: res.getString(R.string.notification_today_here)
        val text = res.getString(
            R.string.notification_daily,
            ConditionLabel(res, day.condition, isDay = true),
            FormatTemperature(day.maxC, unit),
            FormatTemperature(day.minC, unit),
            DaySummaryText(res, DaySummary(day, forecast.hourly, forecast.zone)),
        )
        val now = Instant.now()
        PostAlert(applicationContext, alertKind.DailySummary, DailySummaryId, title, text)
        store.Add(sentAlert(alertKind.DailySummary, title, text, now))
        store.SaveMemory(memory.copy(lastSummaryDate = today))
    }
}
