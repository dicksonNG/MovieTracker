package com.example.movietracker.domain.model

/**
 * Full movie detail. The base fields are always available from the cached list entry;
 * the extended fields ([runtimeMinutes], [genres], [tagline], ...) are only present once
 * the detail endpoint has been fetched at least once ([hasExtendedInfo]).
 */
data class MovieDetail(
    val id: Int,
    val title: String,
    val originalTitle: String,
    val overview: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val releaseDate: String?,
    val voteAverage: Double,
    val voteCount: Int,
    val hasExtendedInfo: Boolean,
    val runtimeMinutes: Int? = null,
    val genres: List<String> = emptyList(),
    val tagline: String? = null,
    val status: String? = null,
    val homepage: String? = null,
    val isWishlisted: Boolean = false,
) {
    val releaseYear: String
        get() = releaseDate?.take(4)?.takeIf { it.length == 4 } ?: "----"
}
