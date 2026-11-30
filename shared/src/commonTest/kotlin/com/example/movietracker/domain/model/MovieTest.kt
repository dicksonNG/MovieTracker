package com.example.movietracker.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * LEVEL 1 — the simplest kind of unit test: call a pure function, check the result.
 *
 * Every test follows "Arrange / Act / Assert" (AAA):
 *   1. Arrange: build the input.
 *   2. Act:     call the code under test.
 *   3. Assert:  check the output with kotlin.test (assertEquals, assertTrue, ...).
 *
 * Test names use backticks so they read like a sentence describing the expected behaviour.
 */
class MovieTest {

    // A small helper so each test only spells out the field it cares about.
    private fun movie(releaseDate: String?) = Movie(
        id = 1,
        title = "Any",
        overview = "",
        posterUrl = null,
        backdropUrl = null,
        releaseDate = releaseDate,
        voteAverage = 0.0,
        voteCount = 0,
    )

    @Test
    fun `releaseYear returns the first four characters of a full date`() {
        // Arrange
        val movie = movie(releaseDate = "2026-03-14")

        // Act
        val year = movie.releaseYear

        // Assert
        assertEquals("2026", year)
    }

    @Test
    fun `releaseYear falls back to placeholder when date is missing`() {
        assertEquals("----", movie(releaseDate = null).releaseYear)
    }

    @Test
    fun `releaseYear falls back to placeholder when date is too short`() {
        // Edge case: TMDB sometimes returns "" for unreleased films.
        assertEquals("----", movie(releaseDate = "").releaseYear)
        assertEquals("----", movie(releaseDate = "20").releaseYear)
    }
}
