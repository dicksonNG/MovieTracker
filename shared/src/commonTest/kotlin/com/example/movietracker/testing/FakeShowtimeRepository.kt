package com.example.movietracker.testing

import com.example.movietracker.domain.model.ShowtimeArea
import com.example.movietracker.domain.model.ShowtimesLookup
import com.example.movietracker.domain.repository.ShowtimeRepository

class FakeShowtimeRepository(
    var result: ShowtimesLookup = ShowtimesLookup(ShowtimeFixtures.showtimes(), refreshError = null),
) : ShowtimeRepository {

    data class Call(val movieId: Int, val movieTitle: String, val area: ShowtimeArea, val forceRefresh: Boolean)

    val calls = mutableListOf<Call>()

    override suspend fun getShowtimes(
        movieId: Int,
        movieTitle: String,
        area: ShowtimeArea,
        forceRefresh: Boolean,
    ): ShowtimesLookup {
        calls += Call(movieId, movieTitle, area, forceRefresh)
        return result
    }
}
