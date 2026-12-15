package com.example.movietracker.domain.model

/**
 * A movie as shown in lists (Discover, search, My List).
 *
 * [savedStatus] is not stored with the movie itself; it is merged in from the user's list
 * (`saved_movies`) so both stay in sync reactively. `null` = not saved.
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
    val savedStatus: SavedStatus? = null,
) {
    /** Four-digit release year, or a placeholder when TMDB has no date. */
    val isSaved: Boolean get() = savedStatus != null

    val releaseYear: String
        get() = releaseDate?.take(4)?.takeIf { it.length == 4 } ?: "----"
}
