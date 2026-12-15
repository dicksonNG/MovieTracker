package com.example.movietracker.data.remote.serpapi

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.URLProtocol
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * A separate client from TMDB's: different host, and SerpApi authenticates with an `api_key`
 * query parameter instead of a Bearer header. Shares the platform engine from `platformModule`.
 */
fun createSerpApiHttpClient(engine: HttpClientEngine, config: SerpApiConfig): HttpClient =
    HttpClient(engine) {
        expectSuccess = true

        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                coerceInputValues = true
                explicitNulls = false
            })
        }

        // A live Google search takes a few seconds.
        install(HttpTimeout) {
            connectTimeoutMillis = 10_000
            requestTimeoutMillis = 30_000
        }

        defaultRequest {
            url {
                protocol = URLProtocol.HTTPS
                host = config.baseHost
                parameters.append("api_key", config.apiKey)
            }
            header(HttpHeaders.Accept, "application/json")
        }
    }
