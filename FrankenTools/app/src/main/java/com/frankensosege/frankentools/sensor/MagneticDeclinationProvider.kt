package com.frankensosege.frankentools.sensor

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.GeomagneticField
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.annotation.RequiresApi
import com.frankensosege.frankentools.utils.PermissionCoordinator
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

sealed interface DeclinationResult {
    data class Success(val degrees: Float) : DeclinationResult
    data object PermissionDenied : DeclinationResult
    data object LocationUnavailable : DeclinationResult
}

class MagneticDeclinationProvider(
    context: Context,
    private val clock: () -> Long = System::currentTimeMillis,
) {

    private val appContext: Context = context.applicationContext
    private val locationManager: LocationManager? =
        appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    // 편각 값만 메모리에 캐시하며 좌표는 보관하지 않음
    @Volatile
    private var cache: CachedDeclination? = null

    suspend fun resolve(): DeclinationResult = withContext(Dispatchers.IO) {
        if (!PermissionCoordinator.isGranted(appContext, PermissionCoordinator.COARSE_LOCATION)) {
            return@withContext DeclinationResult.PermissionDenied
        }
        val now = clock()
        cache?.takeIf { now - it.timestampMillis < CACHE_TTL_MILLIS }?.let {
            return@withContext DeclinationResult.Success(it.degrees)
        }
        val location = lastKnownLocation() ?: currentLocation()
        ?: return@withContext DeclinationResult.LocationUnavailable
        val degrees = GeomagneticField(
            location.latitude.toFloat(),
            location.longitude.toFloat(),
            location.altitude.toFloat(),
            now,
        ).declination
        cache = CachedDeclination(degrees = degrees, timestampMillis = now)
        DeclinationResult.Success(degrees)
    }

    @SuppressLint("MissingPermission")
    private fun lastKnownLocation(): Location? {
        val manager = locationManager ?: return null
        return COARSE_PROVIDERS.mapNotNull { provider ->
            try {
                manager.getLastKnownLocation(provider)
            } catch (_: SecurityException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
        }.maxByOrNull { it.time }
    }

    private suspend fun currentLocation(): Location? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return withTimeoutOrNull(CURRENT_LOCATION_TIMEOUT_MILLIS) { requestCurrentLocation() }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    @SuppressLint("MissingPermission")
    private suspend fun requestCurrentLocation(): Location? {
        val manager = locationManager ?: return null
        return suspendCancellableCoroutine { continuation ->
            val cancellationSignal = CancellationSignal()
            continuation.invokeOnCancellation { cancellationSignal.cancel() }
            try {
                manager.getCurrentLocation(
                    LocationManager.NETWORK_PROVIDER,
                    cancellationSignal,
                    Executor { runnable -> runnable.run() },
                ) { location ->
                    if (continuation.isActive) continuation.resume(location)
                }
            } catch (_: SecurityException) {
                if (continuation.isActive) continuation.resume(null)
            } catch (_: IllegalArgumentException) {
                if (continuation.isActive) continuation.resume(null)
            }
        }
    }

    private class CachedDeclination(val degrees: Float, val timestampMillis: Long)

    private companion object {
        // GPS_PROVIDER는 FINE 권한 필요 → COARSE 범위의 provider만 사용
        val COARSE_PROVIDERS = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        const val CACHE_TTL_MILLIS = 30 * 60 * 1000L
        const val CURRENT_LOCATION_TIMEOUT_MILLIS = 5_000L
    }
}