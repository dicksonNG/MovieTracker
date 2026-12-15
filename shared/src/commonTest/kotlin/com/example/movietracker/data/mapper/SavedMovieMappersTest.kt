package com.example.movietracker.data.mapper

import com.example.movietracker.data.local.entity.SavedMovieEntity
import com.example.movietracker.domain.model.SavedState
import com.example.movietracker.domain.model.SavedStatus
import com.example.movietracker.domain.model.UserRating
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SavedMovieMappersTest {

    // region LIKE pattern (what the search box sends to SQLite)

    @Test
    fun `a query matches anywhere in the title`() {
        assertEquals("%dune%", "dune".toLikePattern())
        assertEquals("%dune part%", "  dune part  ".toLikePattern(), "outer spaces are trimmed, inner kept")
    }

    @Test
    fun `a blank query means no title condition`() {
        assertNull("".toLikePattern())
        assertNull("   ".toLikePattern())
    }

    @Test
    fun `LIKE wildcards typed by the user are escaped`() {
        assertEquals("%100\\%%", "100%".toLikePattern())
        assertEquals("%fast\\_lane%", "fast_lane".toLikePattern())
        assertEquals("%a\\\\b%", "a\\b".toLikePattern(), "the escape character itself is escaped too")
    }

    // endregion

    // region Status text in the database

    @Test
    fun `status round-trips through its database text`() {
        SavedStatus.entries.forEach { assertEquals(it, it.dbValue.toSavedStatus()) }
    }

    @Test
    fun `unknown status text reads as not saved instead of crashing`() {
        assertNull("ARCHIVED".toSavedStatus())
        assertNull(null.toSavedStatus())
        assertNull(SavedMovieEntity(1, "ARCHIVED", 0, null, null).toSavedState())
    }

    @Test
    fun `a rating only survives on a watched movie and only within 1 to 5`() {
        assertEquals(
            SavedState(SavedStatus.WATCHED, UserRating.of(4)),
            SavedMovieEntity(1, SavedMovieEntity.STATUS_WATCHED, 0, 1, userRating = 4).toSavedState(),
        )
        assertEquals(
            SavedState(SavedStatus.TO_WATCH),
            SavedMovieEntity(1, SavedMovieEntity.STATUS_TO_WATCH, 0, null, userRating = 4).toSavedState(),
        )
        assertEquals(
            SavedState(SavedStatus.WATCHED),
            SavedMovieEntity(1, SavedMovieEntity.STATUS_WATCHED, 0, 1, userRating = 9).toSavedState(),
        )
    }

    // endregion
}
