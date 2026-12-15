package com.example.movietracker.domain.usecase

import com.example.movietracker.domain.model.LocationError
import com.example.movietracker.testing.FakeLocationProvider
import com.example.movietracker.testing.FakeShowtimeRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class GetNearbyShowtimesUseCaseTest {

    private val location = FakeLocationProvider()
    private val repository = FakeShowtimeRepository()
    private val useCase = GetNearbyShowtimesUseCase(location, repository)

    @Test
    fun onlyTheRoundedAreaReachesTheRepository() = runTest {
        useCase(movieId = 5, movieTitle = "Dune", forceRefresh = true)

        val call = repository.calls.single()
        assertEquals("22.28,114.16", call.area.key, "the exact position never leaves the domain layer")
        assertEquals("HK", call.area.countryCode)
        assertEquals("Dune", call.movieTitle)
        assertTrue(call.forceRefresh)
    }

    @Test
    fun locationFailureIsReturnedAndNoSearchIsMade() = runTest {
        location.location = Result.failure(LocationError.ServicesDisabled())

        val result = useCase(movieId = 5, movieTitle = "Dune")

        assertIs<LocationError.ServicesDisabled>(result.exceptionOrNull())
        assertTrue(repository.calls.isEmpty(), "no paid search without a location")
    }

    @Test
    fun missingPermissionIsReported() = runTest {
        location.permissionGranted = false

        assertEquals(false, useCase.hasLocationPermission())
        assertIs<LocationError.PermissionDenied>(useCase(movieId = 5, movieTitle = "Dune").exceptionOrNull())
    }
}
