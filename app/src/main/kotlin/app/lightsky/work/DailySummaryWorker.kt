package app.lightsky.work

import android.content.Context
import android.content.res.Resources
import android.text.format.DateFormat
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import app.lightsky.R
import app.lightsky.data.BackgroundPoint
import app.lightsky.data.appGraph
import app.lightsky.domain.ConditionsAhead
import app.lightsky.domain.HoursLeftToday
import app.lightsky.domain.DaySummary
import app.lightsky.domain.alertKind
import app.lightsky.domain.appSettings
import app.lightsky.domain.forecast
import app.lightsky.domain.sentAlert
import app.lightsky.lightSkyApplication
import app.lightsky.ui.ConditionLabel
import app.lightsky.ui.ConditionNoticeLine
import app.lightsky.ui.DaySummaryText
import app.lightsky.ui.FormatTemperature
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

private const val DailySummaryId = 3
private const val ConditionId = 4

class dailySummaryWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): ListenableWorker.Result = try {
        Run((applicationContext as lightSkyApplication).graph)
        ListenableWorker.Result.success()
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        ListenableWorker.Result.success()
    }

    private suspend fun Run(graph: appGraph) {
        val settings = graph.settings.settings.first()
        if (!NeedsDailyWork(settings.alerts)) return
        val point = BackgroundPoint(settings, graph.settings, graph.location::Current) ?: return
        val forecast = graph.forecasts.Forecast(point).value
        val today = LocalDate.now(forecast.zone)
        val res = applicationContext.resources
        val title = settings.selectedPlace?.let { res.getString(R.string.notification_today_in, it.name) }
            ?: res.getString(R.string.notification_today_here)
        if (settings.alerts.dailySummary) Summarize(graph, settings, forecast, today, res, title)
        Conditions(graph, settings, forecast, today, res, title)
    }

    private suspend fun Summarize(graph: appGraph, settings: appSettings, forecast: forecast, today: LocalDate, res: Resources, title: String) {
        val store = graph.alerts
        val memory = store.Memory()
        if (memory.lastSummaryDate == today) return
        val day = forecast.daily.firstOrNull() ?: return
        val unit = settings.temperature
        val text = res.getString(
            R.string.notification_daily,
            ConditionLabel(res, day.condition, isDay = true),
            FormatTemperature(day.maxC, unit),
            FormatTemperature(day.minC, unit),
            DaySummaryText(res, DaySummary(day, forecast.hourly, forecast.zone)),
        )
        PostAlert(applicationContext, alertKind.DailySummary, DailySummaryId, title, text)
        store.Add(sentAlert(alertKind.DailySummary, title, text, Instant.now()))
        store.SaveMemory(store.Memory().copy(lastSummaryDate = today))
    }

    private suspend fun Conditions(graph: appGraph, settings: appSettings, forecast: forecast, today: LocalDate, res: Resources, title: String) {
        val store = graph.alerts
        if (store.Memory().lastConditionDate == today) return
        val hours = HoursLeftToday(forecast.hourly, Instant.now(), forecast.zone)
        val hits = ConditionsAhead(settings.alerts.conditions, hours)
        if (hits.isEmpty()) return
        val is24Hour = DateFormat.is24HourFormat(applicationContext)
        val text = hits.joinToString("\n") { (kind, hour) -> ConditionNoticeLine(res, kind, hour, forecast.zone, settings, is24Hour) }
        PostAlert(applicationContext, alertKind.Condition, ConditionId, title, text)
        store.Add(sentAlert(alertKind.Condition, title, text, Instant.now()))
        store.SaveMemory(store.Memory().copy(lastConditionDate = today))
    }
}
