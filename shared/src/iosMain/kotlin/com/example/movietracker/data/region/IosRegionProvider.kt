package com.example.movietracker.data.region

import com.example.movietracker.domain.region.DeviceRegionProvider
import platform.Foundation.NSLocale
import platform.Foundation.countryCode
import platform.Foundation.currentLocale

/** The region from Settings > General > Language & Region. No permission needed. */
class IosRegionProvider(private val fallback: String = DEFAULT_REGION) : DeviceRegionProvider {
    override fun regionCode(): String =
        NSLocale.currentLocale.countryCode?.uppercase()?.takeIf { it.length == 2 } ?: fallback

    private companion object {
        const val DEFAULT_REGION = "US"
    }
}
