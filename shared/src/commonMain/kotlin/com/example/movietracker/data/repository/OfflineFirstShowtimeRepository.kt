package com.example.movietracker.data.repository

import com.example.movietracker.data.local.dao.ShowtimeDao
import com.example.movietracker.data.mapper.toCacheEntity
import com.example.movietracker.data.mapper.toDomain
import com.example.movietracker.data.remote.serpapi.SerpApiConfig
import com.example.movietracker.data.remote.serpapi.ShowtimeApiService
import com.example.movietracker.domain.model.DataError
import com.example.movietracker.domain.model.MovieShowtimes
import com.example.movietracker.domain.model.ShowtimeArea
import com.example.movietracker.domain.model.ShowtimesLookup
import com.example.movietracker.domain.repository.ShowtimeRepository
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/**
 * Room is the source of truth: every network result is written to `showtime_cache` first and
 * what the caller gets back is always read from there.
 */
class OfflineFirstShowtimeRepository(
    private val api: ShowtimeApiService,
    private val showtimeDao: ShowtimeDao,
    private val config: SerpApiConfig,
    private val clock: Clock,
    private val cacheTtl: Duration = DEFAULT_TTL,
) : ShowtimeRepository {

    override suspend fun getShowtimes(
        movieId: Int,
        movieTitle: String,
        area: ShowtimeArea,
        forceRefresh: Boolean,
    ): ShowtimesLookup {
        val cached = readCache(movieId, area)
        val now = clock.now().toEpochMilliseconds()
        val isFresh = cached != null && now - cached.fetchedAtEpochMillis < cacheTtl.inWholeMilliseconds
        if (isFresh && !forceRefresh) return ShowtimesLookup(cached, refreshError = null)

        val fetched = safeCall {
            if (config.apiKey.isBlank()) throw DataError.Unknown(IllegalStateException("SERPAPI_API_KEY is not set"))
            api.searchShowtimes(movieTitle, area.latitude, area.longitude, area.countryCode).showtimes
        }
        return fetched.fold(
            onSuccess = { days ->
                if (showtimeDao.movieExists(movieId)) {
                    showtimeDao.upsert(days.toCacheEntity(movieId, area.key, now))
                    ShowtimesLookup(readCache(movieId, area), refreshError = null)
                } else {
                    // Can't be cached without its movie row: return it directly.
                    ShowtimesLookup(MovieShowtimes(days.toDomain(), now), refreshError = null)
                }
            },
            onFailure = { ShowtimesLookup(cached, refreshError = it as? DataError ?: DataError.Unknown(it)) },
        )
    }

    private suspend fun readCache(movieId: Int, area: ShowtimeArea) =
        showtimeDao.get(movieId, area.key)?.toDomain()

    companion object {
        /** SerpApi also serves identical searches from its own free cache for 1 hour. */
        val DEFAULT_TTL: Duration = 1.hours
    }
}
