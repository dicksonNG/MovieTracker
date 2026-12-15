package com.example.movietracker.presentation.maps

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSURL
import platform.UIKit.UIApplication

@Composable
actual fun rememberMapLauncher(): MapLauncher = remember {
    MapLauncher { destination ->
        // iOS hands maps.apple.com links straight to the Maps app.
        val url = NSURL.URLWithString(appleMapsDirectionsUrl(destination)) ?: return@MapLauncher
        UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
    }
}
