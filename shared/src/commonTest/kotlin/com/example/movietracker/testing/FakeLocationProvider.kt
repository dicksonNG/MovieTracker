package com.example.movietracker.testing

import com.example.movietracker.domain.location.LocationProvider
import com.example.movietracker.domain.model.LocationError
import com.example.movietracker.domain.model.UserLocation

class FakeLocationProvider(
    var permissionGranted: Boolean = true,
    var location: Result<UserLocation> = Result.success(ShowtimeFixtures.centralHongKong),
) : LocationProvider {
    var locationCalls = 0
        private set

    override fun hasPermission(): Boolean = permissionGranted

    override suspend fun currentLocation(): Result<UserLocation> {
        locationCalls++
        return if (permissionGranted) location else Result.failure(LocationError.PermissionDenied())
    }
}
