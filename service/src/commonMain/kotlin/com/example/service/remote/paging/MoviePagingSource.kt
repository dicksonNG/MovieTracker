package com.example.service.remote.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.example.core_util.util.Log
import com.example.service.remote.response.MovieResponse
import com.example.service.remote.serivce.MovieService

class MoviePagingSource(
    private val apiService: MovieService
) : PagingSource<Int, MovieResponse>() {
    override fun getRefreshKey(state: PagingState<Int, MovieResponse>): Int? {
        return state.anchorPosition?.let { anchorPosition ->
            state.closestPageToPosition(anchorPosition)?.prevKey?.plus(1)
                ?: state.closestPageToPosition(anchorPosition)?.nextKey?.minus(1)
        }
    }

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, MovieResponse> {
        val currentPage = params.key ?: 1

        return try {
            Log.d("Paging", "正在請求 TMDB 第 $currentPage 頁數據...")

            val response = apiService.getPopularMovies(page = currentPage)

            val movies = response.results ?: emptyList()

            LoadResult.Page(
                data = movies,
                prevKey = if (currentPage == 1) null else currentPage - 1,
                nextKey = if (movies.isEmpty() || currentPage >= response.totalPages) null else currentPage + 1
            ).also {
                Log.i("Paging", "第 $currentPage 頁載入成功，拿到 ${movies.size} 部電影")
            }

        } catch (exception: Exception) {
            Log.e("Paging", "第 $currentPage 頁載入失敗！原因: ${exception.message}")
            LoadResult.Error(exception)
        }
    }
}