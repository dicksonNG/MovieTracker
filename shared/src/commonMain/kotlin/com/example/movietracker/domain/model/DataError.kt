package com.example.movietracker.domain.model

/**
 * Framework-free failure types returned inside [Result] by repositories, so presentation
 * code never has to know about Ktor or Room exceptions.
 */
sealed class DataError(message: String? = null, cause: Throwable? = null) : Exception(message, cause) {
    /** No network, DNS failure, timeout, etc. Cached data is still usable. */
    class NoConnection(cause: Throwable? = null) : DataError("No internet connection", cause)

    /** The server answered with a non-success HTTP status. */
    class Server(val statusCode: Int, cause: Throwable? = null) : DataError("Server error $statusCode", cause)

    /** Anything else (parsing, database, ...). */
    class Unknown(cause: Throwable? = null) : DataError(cause?.message ?: "Unknown error", cause)
}
