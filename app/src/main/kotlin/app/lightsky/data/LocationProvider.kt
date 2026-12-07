package app.lightsky.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import app.lightsky.domain.appSettings
import app.lightsky.domain.geoPoint
import kotlin.coroutines.resume
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

class deviceLocation(private val context: Context) {
    private val manager = context.getSystemService(LocationManager::class.java)
    private val maxLastKnownAgeMillis = 30 * 60 * 1000L
    private val fixTimeoutMillis = 10_000L

    suspend fun Current(): geoPoint? = try {
        if (!Granted()) null
        else (FreshestLastKnown() ?: CurrentFix())?.let { geoPoint(it.latitude, it.longitude) }
    } catch (error: SecurityException) {
        null
    }

    private fun Granted() = listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
        .any { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    @SuppressLint("MissingPermission")
    private fun FreshestLastKnown(): Location? = listOf(
        LocationManager.NETWORK_PROVIDER,
        LocationManager.GPS_PROVIDER,
        LocationManager.PASSIVE_PROVIDER,
    )
        .filter { manager.isProviderEnabled(it) }
        .mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
        .maxByOrNull { it.time }
        ?.takeIf { System.currentTimeMillis() - it.time < maxLastKnownAgeMillis }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private suspend fun CurrentFix(): Location? {
        val provider = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .firstOrNull { manager.isProviderEnabled(it) } ?: return null
        return withTimeoutOrNull(fixTimeoutMillis) {
            suspendCancellableCoroutine<Location?> { continuation ->
                if (Build.VERSION.SDK_INT >= 30) {
                    val signal = CancellationSignal()
                    continuation.invokeOnCancellation { signal.cancel() }
                    manager.getCurrentLocation(provider, signal, context.mainExecutor) { continuation.resume(it) }
                } else {
                    val listener = object : LocationListener {
                        override fun onLocationChanged(location: Location) = continuation.resume(location)
                        override fun onProviderEnabled(provider: String) = Unit
                        override fun onProviderDisabled(provider: String) = Unit
                        @Deprecated("Deprecated in Java")
                        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                    }
                    manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                    continuation.invokeOnCancellation { manager.removeUpdates(listener) }
                }
            }
        }
    }
}

suspend fun BackgroundPoint(
    settings: appSettings,
    store: settingsStore,
    liveFix: suspend () -> geoPoint?,
): geoPoint? = settings.selectedPlace?.point ?: liveFix() ?: store.lastDevicePoint.first()
