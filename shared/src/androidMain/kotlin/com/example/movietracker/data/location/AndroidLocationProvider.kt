package com.example.movietracker.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.example.movietracker.domain.location.LocationProvider
import com.example.movietracker.domain.model.GeoPoint
import com.example.movietracker.domain.model.LocationError
import com.example.movietracker.domain.model.UserLocation
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.Granularity
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Fused Location Provider, one-shot, with coarse (~1 km) granularity: plenty for "cinemas near
 * me" and it works with the coarse permission alone. [ioDispatcher] runs the blocking Geocoder call.
 *
 * Devices without Google Play services (e.g. Huawei phones, AOSP emulator images) can't use the
 * Fused client, so they fall back to the platform [LocationManager].
 */
class AndroidLocationProvider(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher,
) : LocationProvider {

    private val fused by lazy { LocationServices.getFusedLocationProviderClient(context) }

    override fun hasPermission(): Boolean =
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // checked by hasPermission()
    override suspend fun currentLocation(): Result<UserLocation> {
        if (!hasPermission()) return Result.failure(LocationError.PermissionDenied())
        val manager = context.getSystemService(LocationManager::class.java)
        if (manager?.isLocationEnabled == false) return Result.failure(LocationError.ServicesDisabled())

        return try {
            val location = if (hasPlayServices()) {
                withTimeoutOrNull(FIX_TIMEOUT_MS) { currentFix() } ?: fused.lastLocation.await()
            } else {
                platformFix(manager ?: return Result.failure(LocationError.Unavailable()))
            }
            if (location == null) {
                Result.failure(LocationError.Unavailable())
            } else {
                val point = GeoPoint(location.latitude, location.longitude)
                Result.success(UserLocation(point, countryCodeFor(point)))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            Result.failure(LocationError.PermissionDenied())
        } catch (e: Exception) {
            Result.failure(LocationError.Unavailable(e))
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun currentFix(): Location? {
        val cancellation = CancellationTokenSource()
        return try {
            // One-shot HIGH_ACCURACY may use GPS when there is no Wi-Fi/cell fix (BALANCED never
            // does), and COARSE granularity still hands us only an approximate position.
            val request = CurrentLocationRequest.Builder()
                .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                .setGranularity(Granularity.GRANULARITY_COARSE)
                .setDurationMillis(FIX_TIMEOUT_MS)
                .build()
            fused.getCurrentLocation(request, cancellation.token).await()
        } finally {
            cancellation.cancel()
        }
    }

    private fun hasPlayServices(): Boolean =
        GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS

    @SuppressLint("MissingPermission")
    private suspend fun platformFix(manager: LocationManager): Location? {
        // The platform "fused" provider (API 31+) serves coarse-permission apps; before that, network.
        val provider = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) LocationManager.FUSED_PROVIDER
        else LocationManager.NETWORK_PROVIDER
        if (!manager.isProviderEnabled(provider)) return null
        val fix = withTimeoutOrNull(FIX_TIMEOUT_MS) {
            suspendCancellableCoroutine<Location?> { cont ->
                val signal = CancellationSignal()
                manager.getCurrentLocation(provider, signal, context.mainExecutor) { cont.resume(it) }
                cont.invokeOnCancellation { signal.cancel() }
            }
        }
        return fix ?: manager.getLastKnownLocation(provider)
    }

    /** Country of the point (SerpApi wants a matching `gl`); falls back to the device region. */
    private suspend fun countryCodeFor(point: GeoPoint): String? {
        val fromGeocoder = if (Geocoder.isPresent()) {
            withTimeoutOrNull(GEOCODE_TIMEOUT_MS) { reverseGeocode(point) }
        } else {
            null
        }
        return fromGeocoder ?: Locale.getDefault().country.ifBlank { null }
    }

    private suspend fun reverseGeocode(point: GeoPoint): String? {
        val geocoder = Geocoder(context, Locale.US)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                geocoder.getFromLocation(point.latitude, point.longitude, 1, object : Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: MutableList<android.location.Address>) {
                        cont.resume(addresses.firstOrNull()?.countryCode)
                    }
                    override fun onError(errorMessage: String?) {
                        cont.resume(null)
                    }
                })
            }
        } else {
            withContext(ioDispatcher) {
                runCatching {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(point.latitude, point.longitude, 1)?.firstOrNull()?.countryCode
                }.getOrNull()
            }
        }
    }

    private companion object {
        const val FIX_TIMEOUT_MS = 10_000L
        const val GEOCODE_TIMEOUT_MS = 3_000L
    }
}

private suspend fun <T> Task<T>.await(): T? = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
    addOnCanceledListener { cont.cancel() }
}
