package com.example.movietracker.domain.model

/**
 * A movie as shown in lists (Discover, Wishlist).
 *
 * [isWishlisted] is not stored with the movie itself; presentation code merges it in from
 * the wishlist stream so both stay in sync reactively.
 */
data class Movie(
    val id: Int,
    val title: String,
    val overview: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val releaseDate: String?,
    val voteAverage: Double,
    val voteCount: Int,
    val isWishlisted: Boolean = false,
) {
    /** Four-digit release year, or a placeholder when TMDB has no date. */
    val releaseYear: String
        get() = releaseDate?.take(4)?.takeIf { it.length == 4 } ?: "----"
}
