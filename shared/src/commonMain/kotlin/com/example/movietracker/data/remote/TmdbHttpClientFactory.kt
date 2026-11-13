package com.example.movietracker.data.remote

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.URLProtocol
import io.ktor.http.path
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Builds the TMDB client on the platform [engine] (OkHttp / Darwin) provided by Koin's
 * `platformModule`. Non-2xx responses throw (`expectSuccess`) so the repository can map
 * them to domain errors.
 */
fun createTmdbHttpClient(engine: HttpClientEngine, config: TmdbConfig): HttpClient =
    HttpClient(engine) {
        expectSuccess = true

        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                coerceInputValues = true
                explicitNulls = false
            })
        }

        install(HttpTimeout) {
            connectTimeoutMillis = 10_000
            requestTimeoutMillis = 20_000
        }

        defaultRequest {
            url {
                protocol = URLProtocol.HTTPS
                host = config.baseHost
                path("3/")
            }
            header(HttpHeaders.Authorization, "Bearer ${config.accessToken}")
            header(HttpHeaders.Accept, "application/json")
        }
    }
