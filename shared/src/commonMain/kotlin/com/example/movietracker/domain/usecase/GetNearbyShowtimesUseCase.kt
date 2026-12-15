package com.example.movietracker.domain.usecase

import com.example.movietracker.domain.location.LocationProvider
import com.example.movietracker.domain.model.ShowtimeArea
import com.example.movietracker.domain.model.ShowtimesLookup
import com.example.movietracker.domain.repository.ShowtimeRepository

/**
 * Business rule: showtimes are searched around the user's *approximate* location.
 *
 * A use case because it joins two sources (device location + showtime repository) and owns the
 * privacy rule that only the rounded [ShowtimeArea] ever leaves this layer.
 */
class GetNearbyShowtimesUseCase(
    private val locationProvider: LocationProvider,
    private val showtimeRepository: ShowtimeRepository,
) {
    fun hasLocationPermission(): Boolean = locationProvider.hasPermission()

    /** Fails only with a [com.example.movietracker.domain.model.LocationError]. */
    suspend operator fun invoke(
        movieId: Int,
        movieTitle: String,
        forceRefresh: Boolean = false,
    ): Result<ShowtimesLookup> =
        locationProvider.currentLocation().map { location ->
            showtimeRepository.getShowtimes(
                movieId = movieId,
                movieTitle = movieTitle,
                area = ShowtimeArea.around(location),
                forceRefresh = forceRefresh,
            )
        }
}
