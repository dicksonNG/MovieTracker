package com.example.movietracker.presentation.permission

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.darwin.NSObject

@Composable
actual fun rememberLocationPermissionRequester(onResult: (granted: Boolean) -> Unit): LocationPermissionRequester {
    val currentOnResult by rememberUpdatedState(onResult)
    // Held by `remember` because CLLocationManager.delegate is a weak reference.
    val holder = remember { PermissionHolder { granted -> currentOnResult(granted) } }
    return remember(holder) { LocationPermissionRequester { holder.request() } }
}

private class PermissionHolder(private val onResult: (Boolean) -> Unit) :
    NSObject(), CLLocationManagerDelegateProtocol {

    private val manager = CLLocationManager().also { it.delegate = this }
    private var awaitingAnswer = false

    fun request() {
        val status = manager.authorizationStatus
        if (status == kCLAuthorizationStatusNotDetermined) {
            awaitingAnswer = true
            manager.requestWhenInUseAuthorization()
        } else {
            onResult(status.isAuthorized())
        }
    }

    // Also fires once when the delegate is set, hence the `awaitingAnswer` flag.
    override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
        val status = manager.authorizationStatus
        if (!awaitingAnswer || status == kCLAuthorizationStatusNotDetermined) return
        awaitingAnswer = false
        onResult(status.isAuthorized())
    }

    private fun Int.isAuthorized() =
        this == kCLAuthorizationStatusAuthorizedWhenInUse || this == kCLAuthorizationStatusAuthorizedAlways
}

@Composable
actual fun rememberOpenAppSettings(): () -> Unit = remember {
    {
        NSURL.URLWithString(UIApplicationOpenSettingsURLString)?.let { url ->
            UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
        }
    }
}
