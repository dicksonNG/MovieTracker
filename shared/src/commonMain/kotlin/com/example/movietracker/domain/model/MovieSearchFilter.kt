package com.example.movietracker.domain.model

/**
 * A search over the movies already cached on the device. Every part is optional;
 * an empty filter ([isActive] false) means "no search, browse categories as usual".
 */
data class MovieSearchFilter(
    val query: String = "",
    val genreId: Int? = null,
    /** `null` = any movie, saved or not. */
    val status: SavedStatus? = null,
) {
    val isActive: Boolean get() = query.isNotBlank() || genreId != null || status != null
}
