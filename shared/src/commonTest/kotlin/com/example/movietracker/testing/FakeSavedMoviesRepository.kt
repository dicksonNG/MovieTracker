package com.example.movietracker.testing

import com.example.movietracker.domain.model.DataError
import com.example.movietracker.domain.model.SavedMovie
import com.example.movietracker.domain.model.SavedState
import com.example.movietracker.domain.model.SavedStatus
import com.example.movietracker.domain.model.UserRating
import com.example.movietracker.domain.repository.SavedMoviesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * In-memory version of the user's list with the same rules as the Room DAO (a watched movie
 * ignores the heart, moving back to To Watch clears the rating). Writes update the flows, so
 * observers react as they would with Room.
 */
class FakeSavedMoviesRepository(initial: Map<Int, SavedState> = emptyMap()) : SavedMoviesRepository {

    val entries = MutableStateFlow(initial)

    /** Set this to make the next writes fail, e.g. `DataError.Unknown()`. */
    var writeError: Throwable? = null

    override fun observeSaved(status: SavedStatus): Flow<List<SavedMovie>> = entries.map { all ->
        all.filterValues { it.status == status }.map { (id, state) ->
            SavedMovie(TestData.movie(id).copy(savedStatus = status), state, addedAtEpochMillis = id.toLong())
        }
    }

    override fun observeSavedStatuses(): Flow<Map<Int, SavedStatus>> = entries.map { all -> all.mapValues { it.value.status } }

    override fun observeSavedState(movieId: Int): Flow<SavedState?> = entries.map { it[movieId] }

    override suspend fun toggleToWatch(movieId: Int): Result<SavedStatus?> = write {
        when (entries.value[movieId]?.status) {
            null -> set(movieId, SavedState(SavedStatus.TO_WATCH)).let { SavedStatus.TO_WATCH }
            SavedStatus.TO_WATCH -> entries.value.minus(movieId).let { entries.value = it; null }
            SavedStatus.WATCHED -> SavedStatus.WATCHED
        }
    }

    override suspend fun markWatched(movieId: Int, rating: UserRating?): Result<Unit> = write {
        set(movieId, SavedState(SavedStatus.WATCHED, rating))
    }

    override suspend fun setRating(movieId: Int, rating: UserRating?): Result<Unit> = write {
        val current = entries.value[movieId]?.takeIf { it.status == SavedStatus.WATCHED }
            ?: throw DataError.Unknown(IllegalStateException("not watched"))
        set(movieId, current.copy(rating = rating))
    }

    override suspend fun moveToToWatch(movieId: Int): Result<Unit> = write {
        if (movieId !in entries.value) throw DataError.Unknown(IllegalStateException("not saved"))
        set(movieId, SavedState(SavedStatus.TO_WATCH))
    }

    override suspend fun remove(movieId: Int): Result<Unit> = write { entries.value = entries.value - movieId }

    private fun set(movieId: Int, state: SavedState) {
        entries.value = entries.value + (movieId to state)
    }

    private inline fun <T> write(block: () -> T): Result<T> {
        writeError?.let { return Result.failure(it) }
        return try {
            Result.success(block())
        } catch (e: DataError) {
            Result.failure(e)
        }
    }
}
