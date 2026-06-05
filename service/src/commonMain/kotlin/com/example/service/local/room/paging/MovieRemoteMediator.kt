package com.example.service.local.room.paging

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import com.example.service.local.room.database.MovieDatabase
import com.example.service.local.room.table.MovieEntity
import com.example.service.local.room.table.MovieRemoteKeysEntity
import com.example.service.remote.serivce.MovieService
import kotlin.time.Clock

@OptIn(ExperimentalPagingApi::class)
class MovieRemoteMediator(
    private val category: String,
    private val apiService: MovieService,
    private val movieDatabase: MovieDatabase
) : RemoteMediator<Int, MovieEntity>() {

    override suspend fun load(
        loadType: LoadType,
        state: PagingState<Int, MovieEntity>
    ): MediatorResult {
        return try {
            val page = when (loadType) {
                LoadType.REFRESH -> 1
                LoadType.PREPEND -> return MediatorResult.Success(endOfPaginationReached = true)
                LoadType.APPEND -> {
                    val remoteKey = getRemoteKeyForLastItem(state)
                    val nextKey = remoteKey?.nextKey
                        ?: return MediatorResult.Success(endOfPaginationReached = remoteKey != null)
                    nextKey
                }
            }

            val responseDto = apiService.getPopularMovies(page = page)
            val moviesDtoList = responseDto.results ?: emptyList()
            val endOfPaginationReached = moviesDtoList.isEmpty()

            val movieDao = movieDatabase.movieDao()
            val currentTime = Clock.System.now().toEpochMilliseconds()

            val movieEntities = moviesDtoList.map { dto ->
                MovieEntity(
                    id = dto.id,
                    title = dto.title,
                    genreIds = dto.genreIds,
                    category = category,
                    cachedAt = currentTime,
                    adult = dto.adult,
                    backdropPath = dto.backdropPath,
                    originalLanguage = dto.originalLanguage,
                    originalTitle = dto.originalTitle,
                    overview = dto.overview,
                    popularity = dto.popularity,
                    posterPath = dto.posterPath,
                    releaseDate = dto.releaseDate,
                    video = dto.video,
                    voteAverage = dto.voteAverage,
                    voteCount = dto.voteCount
                )
            }

            val prevKey = if (page == 1) null else page - 1
            val nextKey = if (endOfPaginationReached) null else page + 1
            val keys = movieEntities.map {
                MovieRemoteKeysEntity(movieId = it.id, prevKey = prevKey, nextKey = nextKey)
            }

            if (loadType == LoadType.REFRESH) {
                movieDao.clearMoviesByCategory(category)
                movieDao.clearRemoteKeys()

                movieDao.insertAllKeys(keys)
                movieDao.insertAllMovies(movieEntities)

            } else {
                movieDao.insertAllKeys(keys)
                movieDao.insertAllMovies(movieEntities)

                movieDao.trimOldMovies(category)
                movieDao.trimRemoteKeys()
            }

            MediatorResult.Success(endOfPaginationReached = endOfPaginationReached)

        } catch (e: Exception) {
            MediatorResult.Error(e)
        }
    }

    private suspend fun getRemoteKeyForLastItem(state: PagingState<Int, MovieEntity>): MovieRemoteKeysEntity? {
        return state.pages.lastOrNull { it.data.isNotEmpty() }?.data?.lastOrNull()?.let { movie ->
            movieDatabase.movieDao().getRemoteKeyByMovieId(movie.id)
        }
    }
}