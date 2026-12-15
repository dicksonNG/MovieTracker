package com.example.movietracker.data.local.relation

import androidx.room3.Embedded
import com.example.movietracker.data.local.entity.MovieEntity
import com.example.movietracker.data.local.entity.SavedMovieEntity

/** A saved movie and its list row, read in one query (`s_` columns are the saved row). */
data class SavedMovieRow(
    @Embedded val movie: MovieEntity,
    @Embedded(prefix = "s_") val saved: SavedMovieEntity,
)

/** A search result: the movie plus its saved status (`null` = not saved). */
data class MovieWithSavedStatus(
    @Embedded val movie: MovieEntity,
    val savedStatus: String?,
)

data class SavedStatusRow(val movieId: Int, val status: String)
