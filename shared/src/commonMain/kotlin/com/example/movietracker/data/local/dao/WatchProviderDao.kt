package com.example.movietracker.data.local.dao

import androidx.room3.Dao
import androidx.room3.Query
import com.example.movietracker.data.local.entity.WatchProviderEntity
import com.example.movietracker.data.local.entity.WatchProviderSyncEntity
import kotlinx.coroutines.flow.Flow

/** Reads only. Providers are written by [MovieDao.saveMovieDetail], in the same transaction as the detail. */
@Dao
interface WatchProviderDao {
    @Query("SELECT * FROM watch_provider_sync WHERE movieId = :movieId AND region = :region")
    fun observeSync(movieId: Int, region: String): Flow<WatchProviderSyncEntity?>

    @Query(
        """
        SELECT * FROM watch_providers
        WHERE movieId = :movieId AND region = :region
        ORDER BY displayPriority ASC, providerName ASC
        """
    )
    fun observeProviders(movieId: Int, region: String): Flow<List<WatchProviderEntity>>
}
