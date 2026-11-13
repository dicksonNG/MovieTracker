package com.example.movietracker.presentation.common

import com.example.movietracker.domain.model.DataError

/** Presentation-level error categories rendered by the stateless screens. */
enum class UiError {
    Offline,
    Server,
    Unknown,
}

fun Throwable.toUiError(): UiError = when (this) {
    is DataError.NoConnection -> UiError.Offline
    is DataError.Server -> UiError.Server
    else -> UiError.Unknown
}

/** Short message used when cached content is still on screen. */
val UiError.bannerMessage: String
    get() = when (this) {
        UiError.Offline -> "You're offline. Showing saved movies."
        UiError.Server -> "TMDB is having trouble. Showing saved movies."
        UiError.Unknown -> "Couldn't update. Showing saved movies."
    }

/** Message used when there is nothing cached to show. */
val UiError.fullScreenMessage: String
    get() = when (this) {
        UiError.Offline -> "You're offline and nothing has been saved yet. Connect to the internet and try again."
        UiError.Server -> "TMDB couldn't be reached right now. Please try again in a moment."
        UiError.Unknown -> "Something went wrong. Please try again."
    }
