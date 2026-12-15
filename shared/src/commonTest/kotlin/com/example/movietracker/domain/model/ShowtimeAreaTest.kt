package com.example.movietracker.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

class ShowtimeAreaTest {

    @Test
    fun coordinatesAreRoundedToAboutOneKilometre() {
        val area = ShowtimeArea.around(UserLocation(GeoPoint(22.28157, 114.15862), countryCode = "hk"))

        assertEquals(22.28, area.latitude)
        assertEquals(114.16, area.longitude)
        assertEquals("22.28,114.16", area.key)
        assertEquals("HK", area.countryCode)
    }

    @Test
    fun twoNearbyPositionsShareOneCacheKey() {
        // ~300 m apart, same rounded cell -> one cached search, one SerpApi bill.
        val a = ShowtimeArea.around(UserLocation(GeoPoint(22.2811, 114.1581), null))
        val b = ShowtimeArea.around(UserLocation(GeoPoint(22.2838, 114.1595), null))

        assertEquals(a.key, b.key)
    }

    @Test
    fun negativeCoordinatesRoundCorrectly() {
        val area = ShowtimeArea.around(UserLocation(GeoPoint(-33.86882, 151.20929), "AU"))

        assertEquals("-33.87,151.21", area.key)
    }
}
