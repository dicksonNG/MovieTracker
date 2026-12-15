package com.example.movietracker.domain.model

import kotlin.math.round

/** A point on Earth in decimal degrees. */
data class GeoPoint(val latitude: Double, val longitude: Double)

/** The device's position plus the ISO country code it is in (`HK`, `US`), when known. */
data class UserLocation(val point: GeoPoint, val countryCode: String?)

/**
 * The area a showtime search covers. Coordinates are rounded to 2 decimal places (about 1 km):
 * close enough to find nearby cinemas, coarse enough that nearby re-opens share one cache entry
 * and the exact position is never stored or sent.
 */
data class ShowtimeArea(val latitude: Double, val longitude: Double, val countryCode: String?) {

    /** Stable cache key, e.g. `22.28,114.16`. */
    val key: String get() = "$latitude,$longitude"

    companion object {
        fun around(location: UserLocation): ShowtimeArea = ShowtimeArea(
            latitude = location.point.latitude.roundTo2(),
            longitude = location.point.longitude.roundTo2(),
            countryCode = location.countryCode?.uppercase(),
        )

        private fun Double.roundTo2(): Double = round(this * 100) / 100
    }
}

/** Why the device location could not be read. */
sealed class LocationError(message: String, cause: Throwable? = null) : Exception(message, cause) {
    /** The user has not granted (or has revoked) location permission. */
    class PermissionDenied : LocationError("Location permission denied")

    /** Location services are switched off for the whole device. */
    class ServicesDisabled : LocationError("Location services are turned off")

    /** Permission is fine but no fix could be obtained (indoors, timeout, ...). */
    class Unavailable(cause: Throwable? = null) : LocationError("Location unavailable", cause)
}
