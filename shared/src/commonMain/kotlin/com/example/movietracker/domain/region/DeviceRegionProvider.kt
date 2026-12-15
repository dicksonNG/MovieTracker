package com.example.movietracker.domain.region

/** The device's region, used to pick which country's streaming providers to show. */
fun interface DeviceRegionProvider {
    /** Upper-case ISO 3166-1 alpha-2 code, e.g. "HK". */
    fun regionCode(): String
}
