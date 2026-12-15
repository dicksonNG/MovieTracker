package com.example.movietracker.presentation.permission

import androidx.compose.runtime.Composable

/** Shows the system location prompt. Permission needs a UI, so it lives here, not in `data`. */
fun interface LocationPermissionRequester {
    fun request()
}

/**
 * Remembers a requester that asks for "while in use" / coarse location and reports whether it
 * was granted. If the user already answered, [onResult] is called straight away.
 */
@Composable
expect fun rememberLocationPermissionRequester(onResult: (granted: Boolean) -> Unit): LocationPermissionRequester

/** Opens this app's page in the system Settings, where a denied permission can be turned on. */
@Composable
expect fun rememberOpenAppSettings(): () -> Unit
