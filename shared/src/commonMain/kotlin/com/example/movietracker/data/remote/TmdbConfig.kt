package com.example.movietracker.data.remote

/**
 * TMDB credentials, supplied at runtime (Android: BuildConfig from secrets.properties,
 * iOS: Info.plist). Never hardcode the token in source.
 */
data class TmdbConfig(
    /** TMDB v4 "API Read Access Token", sent as a Bearer token. */
    val accessToken: String,
    val baseHost: String = "api.themoviedb.org",
    val imageBaseUrl: String = "https://image.tmdb.org/t/p",
)
