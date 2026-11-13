package com.example.movietracker.data.repository

import com.example.movietracker.domain.model.DataError
import io.ktor.client.plugins.ResponseException
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException

/**
 * Runs [block] and converts failures into domain [DataError]s.
 * Coroutine cancellation is always rethrown so structured concurrency keeps working.
 */
internal suspend inline fun <T> safeCall(crossinline block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e.toDataError())
    }

internal fun Throwable.toDataError(): DataError = when (this) {
    is DataError -> this
    is ResponseException -> DataError.Server(response.status.value, this)
    // Ktor 3 network failures (OkHttp/Darwin, timeouts, DNS) all surface as kotlinx-io IOExceptions.
    is IOException -> DataError.NoConnection(this)
    else -> DataError.Unknown(this)
}
