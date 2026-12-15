package com.example.movietracker.data.region

import com.example.movietracker.domain.region.DeviceRegionProvider
import java.util.Locale

/**
 * The region from the device's language settings (e.g. "en-HK" -> "HK"). No permission needed.
 * Read on each call, so a settings change applies on the next detail refresh.
 */
class AndroidRegionProvider(private val fallback: String = DEFAULT_REGION) : DeviceRegionProvider {
    override fun regionCode(): String =
        Locale.getDefault().country.uppercase().takeIf { it.length == 2 } ?: fallback

    private companion object {
        const val DEFAULT_REGION = "US"
    }
}
