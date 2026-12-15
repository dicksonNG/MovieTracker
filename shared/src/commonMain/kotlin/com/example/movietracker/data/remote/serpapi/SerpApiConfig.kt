package com.example.movietracker.data.remote.serpapi

data class SerpApiConfig(
    val apiKey: String,
    val baseHost: String = "serpapi.com",
    /** Response language. The app UI is English. */
    val languageCode: String = "en",
)
