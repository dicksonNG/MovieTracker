package com.example.movietracker.testing

import com.example.movietracker.domain.model.RegionalWatchProviders
import com.example.movietracker.domain.model.WatchProvider
import com.example.movietracker.domain.model.WatchProviderType
import com.example.movietracker.domain.model.Movie
import com.example.movietracker.domain.model.MovieDetail

/** Shared sample data so every test file doesn't rebuild the same objects. */
object TestData {

    val providers = RegionalWatchProviders(
        region = "HK",
        link = "https://www.themoviedb.org/movie/1/watch?locale=HK",
        byType = mapOf(
            WatchProviderType.FLATRATE to listOf(WatchProvider(8, "Netflix", null, 0)),
            WatchProviderType.RENT to listOf(WatchProvider(2, "Apple TV Store", null, 9)),
        ),
    )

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
