package com.example.movietracker.data.local.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Upsert
import com.example.movietracker.data.local.entity.SavedMovieEntity
import com.example.movietracker.data.local.entity.SavedMovieEntity.Companion.STATUS_TO_WATCH
import com.example.movietracker.data.local.entity.SavedMovieEntity.Companion.STATUS_WATCHED
import com.example.movietracker.data.local.relation.SavedMovieRow
import com.example.movietracker.data.local.relation.SavedStatusRow
import kotlinx.coroutines.flow.Flow

@Dao
abstract class SavedMoviesDao {

    // region Reads

    /** To Watch: newest added first. Watched: most recently watched first. */
    @Query(
        """
        SELECT m.*,
               s.movieId AS s_movieId, s.status AS s_status, s.addedAt AS s_addedAt,
               s.watchedAt AS s_watchedAt, s.userRating AS s_userRating
        FROM saved_movies AS s
        INNER JOIN movies AS m ON m.id = s.movieId
        WHERE s.status = :status
        ORDER BY COALESCE(s.watchedAt, s.addedAt) DESC, s.movieId DESC
        """
    )
    abstract fun observeSaved(status: String): Flow<List<SavedMovieRow>>

    @Query("SELECT movieId, status FROM saved_movies")
    abstract fun observeStatuses(): Flow<List<SavedStatusRow>>

    @Query("SELECT * FROM saved_movies WHERE movieId = :movieId")
    abstract fun observe(movieId: Int): Flow<SavedMovieEntity?>

    @Query("SELECT * FROM saved_movies WHERE movieId = :movieId")
    abstract suspend fun get(movieId: Int): SavedMovieEntity?

    // endregion

    // region Primitive writes

    @Upsert
    abstract suspend fun upsert(entry: SavedMovieEntity)

    /** Returns the number of rows deleted. */
    @Query("DELETE FROM saved_movies WHERE movieId = :movieId")
    abstract suspend fun delete(movieId: Int): Int

    // endregion

    // region Atomic operations (read-then-write, so each runs in one transaction)

    /** Not saved -> To Watch; To Watch -> removed; Watched -> unchanged. Returns the status afterwards. */
    @Transaction
    open suspend fun toggleToWatch(movieId: Int, now: Long): String? {
        val current = get(movieId)
        return when (current?.status) {
            null -> {
                upsert(SavedMovieEntity(movieId, STATUS_TO_WATCH, addedAt = now, watchedAt = null, userRating = null))
                STATUS_TO_WATCH
            }
            STATUS_TO_WATCH -> {
                delete(movieId)
                null
            }
            else -> current.status
        }
    }

    /** Keeps the original `addedAt`, so the movie's history is not lost. */
    @Transaction
    open suspend fun markWatched(movieId: Int, rating: Int?, now: Long) {
        val current = get(movieId)
        upsert(
            SavedMovieEntity(
                movieId = movieId,
                status = STATUS_WATCHED,
                addedAt = current?.addedAt ?: now,
                watchedAt = now,
                userRating = rating,
            )
        )
    }

    /** Returns `false` (and changes nothing) unless the movie is watched. */
    @Transaction
    open suspend fun setRating(movieId: Int, rating: Int?): Boolean {
        val current = get(movieId)?.takeIf { it.status == STATUS_WATCHED } ?: return false
        upsert(current.copy(userRating = rating))
        return true
    }

    /** Returns `false` if the movie is not saved. */
    @Transaction
    open suspend fun moveToToWatch(movieId: Int): Boolean {
        val current = get(movieId) ?: return false
        upsert(current.copy(status = STATUS_TO_WATCH, watchedAt = null, userRating = null))
        return true
    }

    // endregion
}
