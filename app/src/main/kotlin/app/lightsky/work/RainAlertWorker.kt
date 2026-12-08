package app.lightsky.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import app.lightsky.data.alerts.Decide
import app.lightsky.data.alerts.alertStore
import app.lightsky.data.BackgroundPoint
import app.lightsky.data.appGraph
import app.lightsky.data.librewxr.ActiveAlerts
import app.lightsky.domain.alertSettings
import app.lightsky.domain.geoPoint
import app.lightsky.domain.sentAlert
import app.lightsky.domain.weatherAlert
import app.lightsky.lightSkyApplication
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerializationException
import androidx.glance.appwidget.updateAll
import app.lightsky.ui.widget.lightSkyWidget

class rainAlertWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): ListenableWorker.Result = try {
        Check((applicationContext as lightSkyApplication).graph)
        lightSkyWidget().updateAll(applicationContext)
        ListenableWorker.Result.success()
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        ListenableWorker.Result.success()
    }

    private suspend fun Check(graph: appGraph) {
        val settings = graph.settings.settings.first()
        val alerts = settings.alerts
        if (!alerts.rainStarting && !alerts.rainStopping && !alerts.severeWeather) return
        val point = BackgroundPoint(settings, graph.settings, graph.location::Current) ?: return
        val forecast = graph.forecasts.Forecast(point).value
        val rates = if (alerts.rainStarting || alerts.rainStopping) {
            graph.nowcasts.Nowcast(point, forecast.minutely15)?.ratesMmPerHour
        } else {
            null
        }
        val severe = Severe(graph, alerts, point)
        val store: alertStore = graph.alerts
        val now = Instant.now()
        val (notifications, memory) = Decide(now, alerts, rates, severe, store.Memory())
        notifications.forEach {
            val (title, text) = NoticeText(applicationContext, it.notice, forecast.zone)
            PostAlert(applicationContext, it.kind, it.id, title, text)
            store.Add(sentAlert(it.kind, title, text, now))
        }
        store.SaveMemory(memory)
    }

    private suspend fun Severe(
        graph: appGraph,
        alerts: alertSettings,
        point: geoPoint,
    ): List<weatherAlert>? {
        if (!alerts.severeWeather) return emptyList()
        return try {
            ActiveAlerts(graph.http, point)
        } catch (error: IOException) {
            null
        } catch (error: SerializationException) {
            null
        }
    }
}
