package com.example.movietracker.data.repository

import com.example.movietracker.domain.model.DataError
import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertIs

/**
 * Runs on the iOS simulator with the real Darwin (NSURLSession) engine and checks that
 * network failures become [DataError.NoConnection], which is what makes the UI keep showing
 * cached Room data with an "offline" banner instead of a generic error.
 */
class DarwinOfflineErrorMappingTest {

    private fun client() = HttpClient(Darwin) {
        expectSuccess = true
        install(HttpTimeout) {
            connectTimeoutMillis = 3_000
            requestTimeoutMillis = 5_000
        }
    }

    @Test
    fun connectionRefused_mapsToNoConnection() = runBlocking<Unit> {
        val result = safeCall { client().get("https://127.0.0.1:9/") }
        assertIs<DataError.NoConnection>(result.exceptionOrNull(), "was ${result.exceptionOrNull()}")
    }

    @Test
    fun unknownHost_mapsToNoConnection() = runBlocking<Unit> {
        val result = safeCall { client().get("https://movietracker-offline-test.invalid/") }
        assertIs<DataError.NoConnection>(result.exceptionOrNull(), "was ${result.exceptionOrNull()}")
    }

    @Test
    fun timeout_mapsToNoConnection() = runBlocking<Unit> {
        // 10.255.255.1 is non-routable, so the connect attempt hangs until the timeout fires.
        val result = safeCall {
            HttpClient(Darwin) {
                install(HttpTimeout) { connectTimeoutMillis = 1_000; requestTimeoutMillis = 1_500 }
            }.get("https://10.255.255.1/")
        }
        assertIs<DataError.NoConnection>(result.exceptionOrNull(), "was ${result.exceptionOrNull()}")
    }
}
