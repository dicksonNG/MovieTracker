package com.example.movietracker.presentation.maps

import kotlin.test.Test
import kotlin.test.assertEquals

class MapLauncherUrlTest {

    private val cinema = MapDestination(name = "PALACE ifc", address = "Podium L1, IFC Mall, 8 Finance St, Central")

    @Test
    fun `the destination is the cinema name plus its address`() {
        assertEquals("PALACE ifc, Podium L1, IFC Mall, 8 Finance St, Central", cinema.query)
        assertEquals("Golden Harvest", MapDestination("Golden Harvest", "  ").query, "blank address is left out")
        assertEquals("Golden Harvest", MapDestination(" Golden Harvest ", null).query)
    }

    @Test
    fun `Google Maps gets a directions URL with the query encoded`() {
        assertEquals(
            "https://www.google.com/maps/dir/?api=1&destination=" +
                "PALACE%20ifc%2C%20Podium%20L1%2C%20IFC%20Mall%2C%208%20Finance%20St%2C%20Central",
            googleMapsDirectionsUrl(cinema),
        )
    }

    @Test
    fun `Apple Maps gets a driving directions URL`() {
        assertEquals(
            "https://maps.apple.com/?daddr=PALACE%20ifc%2C%20Podium%20L1%2C%20IFC%20Mall%2C%208%20Finance%20St%2C%20Central&dirflg=d",
            appleMapsDirectionsUrl(cinema),
        )
    }

    @Test
    fun `characters that would break the URL are encoded`() {
        val tricky = MapDestination(name = "A&B Cinema #2", address = "1/F 銅鑼灣")
        val url = googleMapsDirectionsUrl(tricky)
        assertEquals(
            "https://www.google.com/maps/dir/?api=1&destination=A%26B%20Cinema%20%232%2C%201%2FF%20%E9%8A%85%E9%91%BC%E7%81%A3",
            url,
        )
    }
}
