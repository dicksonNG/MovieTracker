package com.example.movietracker.domain.model

/** The movie lists the app can browse. */
enum class MovieCategory(val displayName: String) {
    POPULAR("Popular"),
    NOW_PLAYING("Now Playing"),
    TOP_RATED("Top Rated"),
    UPCOMING("Upcoming"),
}
