package com.example.service.remote.serivce

import com.example.service.remote.response.GeneralListResponse
import com.example.service.remote.response.MovieResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter

class MovieService(private val httpClient: HttpClient) {
    suspend fun getPopularMovies(page: Int): GeneralListResponse<MovieResponse> {
        return httpClient.get("movie/popular") {
            parameter("page", page)
        }.body()
    }
    suspend fun getNowPlayingMovies(page: Int = 1): GeneralListResponse<MovieResponse> {
        return httpClient.get("movie/now_playing") {
            parameter("page", page)
        }.body()
    }
}