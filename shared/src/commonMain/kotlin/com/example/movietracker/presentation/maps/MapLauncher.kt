package com.example.movietracker.presentation.maps

import androidx.compose.runtime.Composable
import io.ktor.http.encodeURLParameter

/**
 * Where to navigate to. SerpApi gives cinema names and addresses but no coordinates, so the map
 * app searches for "name, address" and starts directions to the best match.
 */
data class MapDestination(val name: String, val address: String?) {
    val query: String get() = listOfNotNull(name.trim(), address?.trim()?.takeIf { it.isNotEmpty() }).joinToString(", ")
}

/** Opens turn-by-turn directions in the platform's map app. */
fun interface MapLauncher {
    fun openDirections(destination: MapDestination)
}

/** Google Maps on Android, Apple Maps on iOS. */
@Composable
expect fun rememberMapLauncher(): MapLauncher

/**
 * Google Maps' cross-platform directions URL: opens the Google Maps app in navigation mode when it
 * is installed, otherwise the website (so it works on phones without Google Play services too).
 */
fun googleMapsDirectionsUrl(destination: MapDestination): String =
    "https://www.google.com/maps/dir/?api=1&destination=${destination.query.encodeURLParameter()}"

/** Apple Maps directions by car (`daddr` starts navigation; `q` would only search). */
fun appleMapsDirectionsUrl(destination: MapDestination): String =
    "https://maps.apple.com/?daddr=${destination.query.encodeURLParameter()}&dirflg=d"
