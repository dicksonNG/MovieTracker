package com.example.movietracker.domain.location

import com.example.movietracker.domain.model.UserLocation

/**
 * Reads the device location. Implemented per platform (Fused Location on Android,
 * CLLocationManager on iOS) and bound in each `platformModule`.
 *
 * It never asks for permission itself: that needs a UI, so the screen requests it first.
 */
interface LocationProvider {

    /** `true` if the app may read the location right now without prompting. */
    fun hasPermission(): Boolean

    /** Fails with a [com.example.movietracker.domain.model.LocationError]. */
    suspend fun currentLocation(): Result<UserLocation>
}
