package com.example.movietracker.data.repository

import com.example.movietracker.data.local.dao.SavedMoviesDao
import com.example.movietracker.data.mapper.dbValue
import com.example.movietracker.data.mapper.toDomain
import com.example.movietracker.data.mapper.toSavedState
import com.example.movietracker.data.mapper.toSavedStatus
import com.example.movietracker.data.remote.TmdbConfig
import com.example.movietracker.domain.model.DataError
import com.example.movietracker.domain.model.SavedMovie
import com.example.movietracker.domain.model.SavedState
import com.example.movietracker.domain.model.SavedStatus
import com.example.movietracker.domain.model.UserRating
import com.example.movietracker.domain.repository.SavedMoviesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlin.time.Clock

class SavedMoviesRepositoryImpl(
    private val savedMoviesDao: SavedMoviesDao,
    private val config: TmdbConfig,
    private val clock: Clock,
) : SavedMoviesRepository {

    override fun observeSaved(status: SavedStatus): Flow<List<SavedMovie>> =
        savedMoviesDao.observeSaved(status.dbValue)
            .distinctUntilChanged()
            .map { rows -> rows.mapNotNull { it.toDomain(config.imageBaseUrl) } }

    override fun observeSavedStatuses(): Flow<Map<Int, SavedStatus>> =
        savedMoviesDao.observeStatuses()
            .map { rows -> rows.mapNotNull { row -> row.status.toSavedStatus()?.let { row.movieId to it } }.toMap() }
            .distinctUntilChanged()

    override fun observeSavedState(movieId: Int): Flow<SavedState?> =
        savedMoviesDao.observe(movieId)
            .map { it?.toSavedState() }
            .distinctUntilChanged()

    override suspend fun toggleToWatch(movieId: Int): Result<SavedStatus?> = safeCall {
        savedMoviesDao.toggleToWatch(movieId, now()).toSavedStatus()
    }

    override suspend fun markWatched(movieId: Int, rating: UserRating?): Result<Unit> = safeCall {
        savedMoviesDao.markWatched(movieId, rating?.stars, now())
    }

    override suspend fun setRating(movieId: Int, rating: UserRating?): Result<Unit> = safeCall {
        if (!savedMoviesDao.setRating(movieId, rating?.stars)) {
            throw DataError.Unknown(IllegalStateException("Only a watched movie can be rated"))
        }
    }

    override suspend fun moveToToWatch(movieId: Int): Result<Unit> = safeCall {
        if (!savedMoviesDao.moveToToWatch(movieId)) {
            throw DataError.Unknown(IllegalStateException("Movie $movieId is not saved"))
        }
    }

    override suspend fun remove(movieId: Int): Result<Unit> = safeCall {
        savedMoviesDao.delete(movieId)
        Unit
    }

    private fun now(): Long = clock.now().toEpochMilliseconds()
}
