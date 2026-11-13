package com.example.movietracker.data.remote

import com.example.movietracker.data.remote.dto.MovieDetailDto
import com.example.movietracker.data.remote.dto.MovieDto
import com.example.movietracker.data.remote.dto.PagedResponseDto
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter

class MovieApiService(private val httpClient: HttpClient) {

    /** [listPath] is a TMDB list name such as `popular` or `now_playing`. */
    suspend fun getMovies(listPath: String, page: Int): PagedResponseDto<MovieDto> =
        httpClient.get("movie/$listPath") {
            parameter("page", page)
        }.body()

    suspend fun getMovieDetail(movieId: Int): MovieDetailDto =
        httpClient.get("movie/$movieId").body()
}
