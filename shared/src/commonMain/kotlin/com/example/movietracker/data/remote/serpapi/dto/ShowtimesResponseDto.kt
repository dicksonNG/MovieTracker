package com.example.movietracker.data.remote.serpapi.dto

import kotlinx.serialization.Serializable

/**
 * The part of a SerpApi `engine=google` response we use. Shape confirmed against a live
 * `"<title> showtimes"` search; every field is optional because Google omits them freely.
 */
@Serializable
data class ShowtimesResponseDto(
    val showtimes: List<ShowtimeDayDto> = emptyList(),
    /** SerpApi puts messages such as "Google hasn't returned any results" here. */
    val error: String? = null,
)

@Serializable
data class ShowtimeDayDto(
    val day: String? = null,
    val date: String? = null,
    val theaters: List<TheaterDto> = emptyList(),
)

@Serializable
data class TheaterDto(
    val name: String? = null,
    val link: String? = null,
    val distance: String? = null,
    val address: String? = null,
    val showing: List<ShowingDto> = emptyList(),
)

@Serializable
data class ShowingDto(
    val time: List<String> = emptyList(),
    val type: String? = null,
)
