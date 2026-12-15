package com.example.movietracker.data.remote.serpapi

import com.example.movietracker.data.remote.serpapi.dto.ShowtimesResponseDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter

class ShowtimeApiService(
    private val httpClient: HttpClient,
    private val config: SerpApiConfig,
) {
    /**
     * Google search for `"<title> showtimes"` around a point. SerpApi documents `lat`/`lon` (not
     * `ll`) for this engine, and asks for a matching `gl` country code for consistent results.
     */
    suspend fun searchShowtimes(
        movieTitle: String,
        latitude: Double,
        longitude: Double,
        countryCode: String?,
    ): ShowtimesResponseDto =
        httpClient.get("search.json") {
            parameter("engine", "google")
            parameter("q", "$movieTitle showtimes")
            parameter("lat", latitude)
            parameter("lon", longitude)
            countryCode?.let { parameter("gl", it.lowercase()) }
            parameter("hl", config.languageCode)
        }.body()
}
