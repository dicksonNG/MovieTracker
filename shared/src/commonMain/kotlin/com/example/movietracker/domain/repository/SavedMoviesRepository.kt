package com.example.movietracker.domain.repository

import com.example.movietracker.domain.model.SavedMovie
import com.example.movietracker.domain.model.SavedState
import com.example.movietracker.domain.model.SavedStatus
import com.example.movietracker.domain.model.UserRating
import kotlinx.coroutines.flow.Flow

/** The user's own To Watch / Watched list. Purely local, so everything here works offline. */
interface SavedMoviesRepository {
    /** To Watch: newest added first. Watched: most recently watched first. */
    fun observeSaved(status: SavedStatus): Flow<List<SavedMovie>>

    /** Status of every saved movie, for marking cards in other lists. */
    fun observeSavedStatuses(): Flow<Map<Int, SavedStatus>>

    /** Emits `null` while [movieId] is not saved. */
    fun observeSavedState(movieId: Int): Flow<SavedState?>

    /**
     * The heart button: not saved -> To Watch, To Watch -> removed.
     * A watched movie is left as it is, so one stray tap can't delete a rating.
     * Success value: the status afterwards.
     */
    suspend fun toggleToWatch(movieId: Int): Result<SavedStatus?>

    /** Saves [movieId] as watched (from any state), with an optional rating. */
    suspend fun markWatched(movieId: Int, rating: UserRating? = null): Result<Unit>

    /** Changes or clears the rating of a watched movie. Fails if the movie isn't watched. */
    suspend fun setRating(movieId: Int, rating: UserRating?): Result<Unit>

    /** Moves a watched movie back to To Watch. Its rating is cleared. */
    suspend fun moveToToWatch(movieId: Int): Result<Unit>

    suspend fun remove(movieId: Int): Result<Unit>
}
