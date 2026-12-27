package app.lightsky.data

import android.content.Context
import app.lightsky.data.alerts.alertStore
import app.lightsky.data.alerts.alertsDataStore
import app.lightsky.data.librewxr.ActiveAlerts
import app.lightsky.data.librewxr.bitmapSampler
import app.lightsky.data.net.InstallHttpCache
import app.lightsky.data.net.httpClient
import app.lightsky.data.net.urlConnectionClient
import app.lightsky.domain.geoPoint
import app.lightsky.domain.sentAlert
import app.lightsky.domain.weatherAlert
import java.io.IOException
import java.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.SerializationException

fun UserAgent(versionName: String) = "LightSky/$versionName (Android; open source)"

class appGraph(private val context: Context) {
    private val versionName: String by lazy {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }

    private val client by lazy {
        InstallHttpCache(context.cacheDir)
        urlConnectionClient(UserAgent(versionName))
    }

    val http: httpClient get() = client

    val nowcasts by lazy { nowcastRepository(client, client, bitmapSampler, Clock.systemUTC()) }

    val forecasts by lazy { forecastRepository(http, context.cacheDir, Clock.systemUTC()) }

    val airQuality by lazy { airQualityRepository(http, context.cacheDir, Clock.systemUTC()) }

    val insights by lazy { insightsRepository(http, context.cacheDir, Clock.systemUTC()) }

    val mapStyles by lazy { mapStyleRepository(http) }

    val settings by lazy { settingsStore(context.settingsDataStore) }

    val location by lazy { deviceLocation(context) }

    val alerts by lazy { alertStore(context.alertsDataStore) }

    val recentAlerts: Flow<List<sentAlert>> get() = alerts.recent

    suspend fun ActiveAlertsFor(point: geoPoint): List<weatherAlert> = try {
        ActiveAlerts(http, point)
    } catch (error: IOException) {
        emptyList()
    } catch (error: SerializationException) {
        emptyList()
    }
}
