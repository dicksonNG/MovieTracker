package com.example.movietracker.domain.model

import kotlin.jvm.JvmInline

/** Where a movie sits in the user's own list. A movie that is not saved has no status at all. */
enum class SavedStatus { TO_WATCH, WATCHED }

/**
 * The user's own 1–5 star rating. Only a watched movie can carry one.
 *
 * A value class with a checked constructor, so an out-of-range rating cannot exist anywhere
 * in the app (the UI, the database and the tests all go through [of]).
 */
@JvmInline
value class UserRating private constructor(val stars: Int) {
    companion object {
        const val MIN = 1
        const val MAX = 5

        /** `null` when [stars] is outside 1–5. */
        fun of(stars: Int): UserRating? = if (stars in MIN..MAX) UserRating(stars) else null
    }
}

/** The saved state of one movie, as the detail screen needs it. */
data class SavedState(
    val status: SavedStatus,
    val rating: UserRating? = null,
)

/** A saved movie with its list data, as the My List screen shows it. */
data class SavedMovie(
    val movie: Movie,
    val state: SavedState,
    val addedAtEpochMillis: Long,
    val watchedAtEpochMillis: Long? = null,
)
