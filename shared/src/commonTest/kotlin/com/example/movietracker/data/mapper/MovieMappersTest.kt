package com.example.movietracker.data.mapper

import com.example.movietracker.data.local.entity.MovieDetailEntity
import com.example.movietracker.data.local.relation.MovieWithDetail
import com.example.movietracker.data.remote.dto.GenreDto
import com.example.movietracker.data.remote.dto.MovieDetailDto
import com.example.movietracker.data.remote.dto.MovieDto
import com.example.movietracker.domain.model.MovieCategory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * LEVEL 1 — mappers are pure functions, so they are cheap to test and catch real bugs
 * (wrong field copied, broken image URLs, blank strings leaking into the UI).
 */
class MovieMappersTest {

    private val imageBase = "https://image.tmdb.org/t/p"
    private val now = 1_000L

    private fun dto(posterPath: String? = "/poster.jpg", backdropPath: String? = null) = MovieDto(
        id = 42,
        title = "Neon Harbor",
        overview = "A dock worker...",
        posterPath = posterPath,
        backdropPath = backdropPath,
        releaseDate = "2025-03-14",
        voteAverage = 7.8,
        voteCount = 1520,
        genreIds = listOf(18, 53),
    )

    @Test
    fun `dto to entity to domain keeps the core fields`() {
        val movie = dto().toEntity(now).toDomain(imageBase)

        assertEquals(42, movie.id)
        assertEquals("Neon Harbor", movie.title)
        assertEquals(7.8, movie.voteAverage)
        assertEquals("2025", movie.releaseYear)
        // The cached movie never knows it was saved; the user's list is merged in separately.
        assertNull(movie.savedStatus)
    }

    @Test
    fun `entity stores the time it was cached`() {
        assertEquals(now, dto().toEntity(now).updatedAt)
    }

    @Test
    fun `poster path becomes a full image url with the poster size`() {
        val movie = dto(posterPath = "/abc.jpg").toEntity(now).toDomain(imageBase)

        assertEquals("https://image.tmdb.org/t/p/w500/abc.jpg", movie.posterUrl)
    }

    @Test
    fun `poster path without leading slash still builds a valid url`() {
        val movie = dto(posterPath = "abc.jpg").toEntity(now).toDomain(imageBase)

        assertEquals("https://image.tmdb.org/t/p/w500/abc.jpg", movie.posterUrl)
    }

    @Test
    fun `missing or blank image paths become null instead of a broken url`() {
        assertNull(dto(posterPath = null).toEntity(now).toDomain(imageBase).posterUrl)
        assertNull(dto(posterPath = "  ").toEntity(now).toDomain(imageBase).posterUrl)
    }

    @Test
    fun `detail dto drops blank optional fields and zero runtime`() {
        val detail = MovieDetailDto(
            id = 42,
            title = "Neon Harbor",
            runtime = 0,
            tagline = "",
            status = "Released",
            genres = listOf(GenreDto(53, "Thriller"), GenreDto(80, "Crime")),
        ).toDetailEntity(now)

        assertNull(detail.runtime, "TMDB uses 0 for unknown runtime")
        assertNull(detail.tagline, "an empty tagline should not render as \"\"")
        assertEquals("Released", detail.status)
        assertEquals(listOf("Thriller", "Crime"), detail.genres)
    }

    @Test
    fun `movie with detail maps extended fields and sets hasExtendedInfo`() {
        val entity = dto().toEntity(now)
        val detailEntity = MovieDetailEntity(
            movieId = 42, runtime = 124, tagline = "Every light hides a shadow.", status = "Released",
            homepage = null, imdbId = null, genres = listOf("Thriller"), budget = 0, revenue = 0, fetchedAt = now,
        )

        val withDetail = MovieWithDetail(movie = entity, detail = detailEntity).toDomain(imageBase)
        val withoutDetail = MovieWithDetail(movie = entity, detail = null).toDomain(imageBase)

        assertTrue(withDetail.hasExtendedInfo)
        assertEquals(124, withDetail.runtimeMinutes)
        assertEquals(listOf("Thriller"), withDetail.genres)

        // Offline-first: without a detail row we still have a usable MovieDetail.
        assertFalse(withoutDetail.hasExtendedInfo)
        assertEquals("Neon Harbor", withoutDetail.title)
        assertNull(withoutDetail.runtimeMinutes)
    }

    @Test
    fun `every category has a distinct api path`() {
        val paths = MovieCategory.entries.map { it.apiPath }
        assertEquals(paths.size, paths.toSet().size, "duplicate paths would mix two lists in Room")
        assertEquals("now_playing", MovieCategory.NOW_PLAYING.apiPath)
    }
}
