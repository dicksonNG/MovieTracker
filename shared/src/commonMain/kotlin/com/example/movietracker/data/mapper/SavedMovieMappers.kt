package com.example.movietracker.data.mapper

import com.example.movietracker.data.local.entity.SavedMovieEntity
import com.example.movietracker.data.local.relation.MovieWithSavedStatus
import com.example.movietracker.data.local.relation.SavedMovieRow
import com.example.movietracker.domain.model.Movie
import com.example.movietracker.domain.model.SavedMovie
import com.example.movietracker.domain.model.SavedState
import com.example.movietracker.domain.model.SavedStatus
import com.example.movietracker.domain.model.UserRating

// region Saved status <-> database text

val SavedStatus.dbValue: String
    get() = when (this) {
        SavedStatus.TO_WATCH -> SavedMovieEntity.STATUS_TO_WATCH
        SavedStatus.WATCHED -> SavedMovieEntity.STATUS_WATCHED
    }

/** Unknown text (e.g. a status a newer app version wrote) reads as "not saved" instead of crashing. */
fun String?.toSavedStatus(): SavedStatus? = when (this) {
    SavedMovieEntity.STATUS_TO_WATCH -> SavedStatus.TO_WATCH
    SavedMovieEntity.STATUS_WATCHED -> SavedStatus.WATCHED
    else -> null
}

// endregion

// region Local -> Domain

/** `null` if the stored status is not one this version knows. */
fun SavedMovieEntity.toSavedState(): SavedState? {
    val status = status.toSavedStatus() ?: return null
    return SavedState(
        status = status,
        // A rating only counts on a watched movie, and only within 1–5.
        rating = if (status == SavedStatus.WATCHED) userRating?.let(UserRating::of) else null,
    )
}

fun SavedMovieRow.toDomain(imageBaseUrl: String): SavedMovie? {
    val state = saved.toSavedState() ?: return null
    return SavedMovie(
        movie = movie.toDomain(imageBaseUrl).copy(savedStatus = state.status),
        state = state,
        addedAtEpochMillis = saved.addedAt,
        watchedAtEpochMillis = saved.watchedAt,
    )
}

fun MovieWithSavedStatus.toDomain(imageBaseUrl: String): Movie =
    movie.toDomain(imageBaseUrl).copy(savedStatus = savedStatus.toSavedStatus())

// endregion

// region Search

/**
 * Turns what the user typed into a LIKE pattern matching it anywhere in a title, or `null` for a
 * blank query. `%` and `_` are wildcards in LIKE, so they (and the escape character `\` itself)
 * are escaped: searching "100%" must find "100%", not every title containing "100".
 * SQLite's LIKE already ignores ASCII case.
 */
fun String.toLikePattern(): String? {
    val trimmed = trim()
    if (trimmed.isEmpty()) return null
    val escaped = buildString {
        trimmed.forEach { c ->
            if (c == '\\' || c == '%' || c == '_') append('\\')
            append(c)
        }
    }
    return "%$escaped%"
}

// endregion
