package com.example.movietracker.domain.repository

import com.example.movietracker.domain.model.ShowtimeArea
import com.example.movietracker.domain.model.ShowtimesLookup

interface ShowtimeRepository {

    /**
     * Returns showtimes for [movieId] around [area]. A fresh cached copy is returned without a
     * network call; otherwise the provider is queried and the result cached. When that fails the
     * last cached copy (if any) is returned together with the error.
     */
    suspend fun getShowtimes(
        movieId: Int,
        movieTitle: String,
        area: ShowtimeArea,
        forceRefresh: Boolean = false,
    ): ShowtimesLookup
}
