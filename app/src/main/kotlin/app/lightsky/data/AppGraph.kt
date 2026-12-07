package app.lightsky.data

import android.content.Context
import app.lightsky.data.librewxr.bitmapSampler
import app.lightsky.data.net.InstallHttpCache
import app.lightsky.data.net.httpClient
import app.lightsky.data.net.urlConnectionClient
import java.time.Clock

class appGraph(private val context: Context) {
    private val versionName: String by lazy {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }

    private val client by lazy {
        InstallHttpCache(context.cacheDir)
        urlConnectionClient("LightSky/$versionName (Android; open source)")
    }

    val http: httpClient get() = client

    val nowcasts by lazy { nowcastRepository(client, client, bitmapSampler, Clock.systemUTC()) }

    val forecasts by lazy { forecastRepository(http, context.cacheDir, Clock.systemUTC()) }

    val settings by lazy { settingsStore(context.settingsDataStore) }

    val location by lazy { deviceLocation(context) }
}
