package com.example.movietracker.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SavedMovieTest {

    @Test
    fun `a rating only exists from 1 to 5 stars`() {
        assertEquals(listOf(1, 2, 3, 4, 5), (1..5).map { UserRating.of(it)?.stars })
        assertNull(UserRating.of(0))
        assertNull(UserRating.of(6))
        assertNull(UserRating.of(-1))
    }

    @Test
    fun `a search filter is active as soon as any part is set`() {
        assertFalse(MovieSearchFilter().isActive)
        assertFalse(MovieSearchFilter(query = "   ").isActive, "only spaces is not a search")
        assertTrue(MovieSearchFilter(query = "dune").isActive)
        assertTrue(MovieSearchFilter(genreId = 18).isActive)
        assertTrue(MovieSearchFilter(status = SavedStatus.WATCHED).isActive)
    }

    @Test
    fun `isSaved follows savedStatus`() {
        val movie = Movie(1, "A", "", null, null, null, 0.0, 0)
        assertFalse(movie.isSaved)
        assertTrue(movie.copy(savedStatus = SavedStatus.TO_WATCH).isSaved)
        assertTrue(movie.copy(savedStatus = SavedStatus.WATCHED).isSaved)
    }
}
