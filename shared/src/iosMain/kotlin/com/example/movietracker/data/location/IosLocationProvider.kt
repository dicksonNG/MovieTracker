package com.example.movietracker.data.location

import com.example.movietracker.domain.location.LocationProvider
import com.example.movietracker.domain.model.GeoPoint
import com.example.movietracker.domain.model.LocationError
import com.example.movietracker.domain.model.UserLocation
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import platform.CoreLocation.CLGeocoder
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.CLPlacemark
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLLocationAccuracyKilometer
import platform.Foundation.NSError
import platform.Foundation.NSLocale
import platform.Foundation.countryCode
import platform.Foundation.currentLocale
import platform.darwin.NSObject
import kotlin.coroutines.resume

/**
 * One-shot `CLLocationManager.requestLocation()` with kilometre accuracy. CoreLocation calls the
 * delegate on the thread that created the manager, so everything runs on [mainDispatcher].
 */
class IosLocationProvider(private val mainDispatcher: CoroutineDispatcher) : LocationProvider {

    override fun hasPermission(): Boolean = isAuthorized(CLLocationManager().authorizationStatus)

    override suspend fun currentLocation(): Result<UserLocation> = withContext(mainDispatcher) {
        val manager = CLLocationManager()
        if (!isAuthorized(manager.authorizationStatus)) {
            return@withContext Result.failure(LocationError.PermissionDenied())
        }

        val location = withTimeoutOrNull(FIX_TIMEOUT_MS) { requestOneFix(manager) }
            ?: return@withContext Result.failure(
                if (CLLocationManager.locationServicesEnabled()) LocationError.Unavailable() else LocationError.ServicesDisabled(),
            )
        val point = location.toGeoPoint()
        val country = withTimeoutOrNull(GEOCODE_TIMEOUT_MS) { reverseGeocode(location) }
            ?: NSLocale.currentLocale.countryCode
        Result.success(UserLocation(point, country))
    }

    private suspend fun requestOneFix(manager: CLLocationManager): CLLocation? =
        suspendCancellableCoroutine { cont ->
            val delegate = OneShotDelegate { location -> if (cont.isActive) cont.resume(location) }
            manager.delegate = delegate
            manager.desiredAccuracy = kCLLocationAccuracyKilometer
            manager.requestLocation()
            // CLLocationManager.delegate is weak: capturing `delegate` here keeps it alive until resumed.
            cont.invokeOnCancellation {
                delegate.finished = true
                manager.stopUpdatingLocation()
            }
        }

    private suspend fun reverseGeocode(location: CLLocation): String? =
        suspendCancellableCoroutine { cont ->
            val geocoder = CLGeocoder()
            geocoder.reverseGeocodeLocation(location) { placemarks, _ ->
                val code = (placemarks?.firstOrNull() as? CLPlacemark)?.ISOcountryCode
                if (cont.isActive) cont.resume(code)
            }
            cont.invokeOnCancellation { geocoder.cancelGeocode() }
        }

    private class OneShotDelegate(private val onResult: (CLLocation?) -> Unit) :
        NSObject(), CLLocationManagerDelegateProtocol {
        var finished = false

        override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
            if (finished) return
            finished = true
            onResult(didUpdateLocations.lastOrNull() as? CLLocation)
        }

        override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
            if (finished) return
            finished = true
            onResult(null)
        }
    }

    private companion object {
        const val FIX_TIMEOUT_MS = 10_000L
        const val GEOCODE_TIMEOUT_MS = 3_000L

        fun isAuthorized(status: Int): Boolean =
            status == kCLAuthorizationStatusAuthorizedWhenInUse || status == kCLAuthorizationStatusAuthorizedAlways
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun CLLocation.toGeoPoint(): GeoPoint = coordinate.useContents { GeoPoint(latitude, longitude) }
