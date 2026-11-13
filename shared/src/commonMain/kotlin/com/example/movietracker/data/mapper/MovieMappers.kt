package com.example.movietracker.data.mapper

import com.example.movietracker.data.local.entity.MovieDetailEntity
import com.example.movietracker.data.local.entity.MovieEntity
import com.example.movietracker.data.local.relation.MovieWithDetail
import com.example.movietracker.data.remote.dto.MovieDetailDto
import com.example.movietracker.data.remote.dto.MovieDto
import com.example.movietracker.domain.model.Movie
import com.example.movietracker.domain.model.MovieCategory
import com.example.movietracker.domain.model.MovieDetail

// region Category

/** TMDB list path, also used as the `category` key in Room. */
val MovieCategory.apiPath: String
    get() = when (this) {
        MovieCategory.POPULAR -> "popular"
        MovieCategory.NOW_PLAYING -> "now_playing"
        MovieCategory.TOP_RATED -> "top_rated"
        MovieCategory.UPCOMING -> "upcoming"
    }

// endregion

// region Remote -> Local

fun MovieDto.toEntity(now: Long): MovieEntity = MovieEntity(
    id = id,
    title = title,
    originalTitle = originalTitle,
    overview = overview,
    originalLanguage = originalLanguage,
    posterPath = posterPath,
    backdropPath = backdropPath,
    releaseDate = releaseDate,
    voteAverage = voteAverage,
    voteCount = voteCount,
    popularity = popularity,
    adult = adult,
    video = video,
    genreIds = genreIds,
    updatedAt = now,
)

fun MovieDetailDto.toEntity(now: Long): MovieEntity = MovieEntity(
    id = id,
    title = title,
    originalTitle = originalTitle,
    overview = overview,
    originalLanguage = originalLanguage,
    posterPath = posterPath,
    backdropPath = backdropPath,
    releaseDate = releaseDate,
    voteAverage = voteAverage,
    voteCount = voteCount,
    popularity = popularity,
    adult = adult,
    video = video,
    genreIds = genres.map { it.id },
    updatedAt = now,
)

fun MovieDetailDto.toDetailEntity(now: Long): MovieDetailEntity = MovieDetailEntity(
    movieId = id,
    runtime = runtime?.takeIf { it > 0 },
    tagline = tagline?.takeIf { it.isNotBlank() },
    status = status?.takeIf { it.isNotBlank() },
    homepage = homepage?.takeIf { it.isNotBlank() },
    imdbId = imdbId?.takeIf { it.isNotBlank() },
    genres = genres.map { it.name },
    budget = budget,
    revenue = revenue,
    fetchedAt = now,
)

// endregion

// region Local -> Domain

fun MovieEntity.toDomain(imageBaseUrl: String): Movie = Movie(
    id = id,
    title = title,
    overview = overview,
    posterUrl = posterPath.toImageUrl(imageBaseUrl, POSTER_SIZE),
    backdropUrl = backdropPath.toImageUrl(imageBaseUrl, BACKDROP_SIZE),
    releaseDate = releaseDate,
    voteAverage = voteAverage,
    voteCount = voteCount,
)

fun MovieWithDetail.toDomain(imageBaseUrl: String): MovieDetail = MovieDetail(
    id = movie.id,
    title = movie.title,
    originalTitle = movie.originalTitle,
    overview = movie.overview,
    posterUrl = movie.posterPath.toImageUrl(imageBaseUrl, POSTER_SIZE),
    backdropUrl = movie.backdropPath.toImageUrl(imageBaseUrl, BACKDROP_SIZE),
    releaseDate = movie.releaseDate,
    voteAverage = movie.voteAverage,
    voteCount = movie.voteCount,
    hasExtendedInfo = detail != null,
    runtimeMinutes = detail?.runtime,
    genres = detail?.genres.orEmpty(),
    tagline = detail?.tagline,
    status = detail?.status,
    homepage = detail?.homepage,
)

private const val POSTER_SIZE = "w500"
private const val BACKDROP_SIZE = "w780"

private fun String?.toImageUrl(baseUrl: String, size: String): String? {
    if (isNullOrBlank()) return null
    val path = if (startsWith("/")) this else "/$this"
    return "$baseUrl/$size$path"
}

// endregion
