package com.example.service.repo

import androidx.paging.ExperimentalPagingApi
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.room3.RoomDatabase
import com.example.service.local.room.database.MovieDatabase
import com.example.service.local.room.paging.MovieRemoteMediator
import com.example.service.local.room.table.MovieEntity
import com.example.service.remote.paging.MoviePagingSource
import com.example.service.remote.response.MovieResponse
import com.example.service.remote.serivce.MovieService
import kotlinx.coroutines.flow.Flow

class MovieRepository(private val movieService: MovieService, private val movieDatabase: MovieDatabase) {
    @OptIn(ExperimentalPagingApi::class)
    fun getMoviesFlow(category: String): Flow<PagingData<MovieEntity>> {
        return Pager(
            config = PagingConfig(
                pageSize = 20,
                prefetchDistance = 2,
                enablePlaceholders = false
            ),
            remoteMediator = MovieRemoteMediator(
                category = category, apiService = movieService, movieDatabase = movieDatabase
            ),
            pagingSourceFactory = {
                movieDatabase.movieDao().getMoviesPagingSource(category)
            }).flow
    }
    fun getMoviesNetworkFlow(category: String): Flow<PagingData<MovieResponse>> {
        return Pager(
            config = PagingConfig(
                pageSize = 20,
                prefetchDistance = 3,
                enablePlaceholders = false
            ),
            pagingSourceFactory = {
                MoviePagingSource(apiService = movieService)
            }
        ).flow
    }
}