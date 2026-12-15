package com.example.movietracker.presentation.maps

import android.content.ActivityNotFoundException
import android.content.Intent
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import android.net.Uri

@Composable
actual fun rememberMapLauncher(): MapLauncher {
    val context = LocalContext.current
    return remember(context) {
        MapLauncher { destination ->
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(googleMapsDirectionsUrl(destination)))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                // Google Maps claims this URL when installed; otherwise any browser opens it.
                context.startActivity(intent)
            } catch (e: ActivityNotFoundException) {
                Log.w("MapLauncher", "No app can open map directions", e)
            }
        }
    }
}
