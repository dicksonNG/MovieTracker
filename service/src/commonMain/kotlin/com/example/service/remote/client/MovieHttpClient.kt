package com.example.service.remote.client

import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.URLProtocol
import io.ktor.http.path
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

object MovieHttpClient {
    const val API_TOKEN =
        "eyJhbGciOiJIUzI1NiJ9.eyJhdWQiOiI4Y2Y4NzVlNWIxNzZjNjNlMzY2NTc5YjlhNjQ3YTg0MCIsIm5iZiI6MTc4MDExMzc3Ni4yNDgsInN1YiI6IjZhMWE2MTcwMGE4NzQxYjI5ZGY1YWJiMCIsInNjb3BlcyI6WyJhcGlfcmVhZCJdLCJ2ZXJzaW9uIjoxfQ.tf1jHZoiOS7N8rNlgZ_dsOZz1IOAfMrfhPLgTz-6_r0"

    fun create(): HttpClient {
        return HttpClient {
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                    coerceInputValues = true
                })
            }

            defaultRequest {
                url {
                    protocol = URLProtocol.HTTPS
                    host = "api.themoviedb.org"
                    path("3/")
                }
                header(HttpHeaders.Authorization, "Bearer $API_TOKEN")
                header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            }
        }
    }
}