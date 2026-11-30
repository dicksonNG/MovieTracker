package com.example.movietracker.testing

import com.example.movietracker.domain.model.Movie
import com.example.movietracker.domain.model.MovieDetail

/** Shared sample data so every test file doesn't rebuild the same objects. */
object TestData {

    fun movie(id: Int, title: String = "Movie $id") = Movie(
        id = id,
        title = title,
        overview = "Overview $id",
        posterUrl = null,
        backdropUrl = null,
        releaseDate = "2026-01-01",
        voteAverage = 7.0,
        voteCount = 100,
    )

    val movies = listOf(movie(1), movie(2), movie(3))

    fun detail(id: Int, hasExtendedInfo: Boolean = true) = MovieDetail(
        id = id,
        title = "Movie $id",
        originalTitle = "Movie $id",
        overview = "Overview $id",
        posterUrl = null,
        backdropUrl = null,
        releaseDate = "2026-01-01",
        voteAverage = 7.0,
        voteCount = 100,
        hasExtendedInfo = hasExtendedInfo,
        runtimeMinutes = if (hasExtendedInfo) 120 else null,
    )
}
