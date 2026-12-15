package com.example.movietracker.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The `watch/providers` block of a detail response (`append_to_response=watch/providers`). */
@Serializable
data class WatchProvidersResponseDto(
    /** Keyed by region code ("HK", "US", ...). */
    @SerialName("results") val results: Map<String, RegionWatchProvidersDto> = emptyMap(),
)

@Serializable
data class RegionWatchProvidersDto(
    @SerialName("link") val link: String? = null,
    @SerialName("flatrate") val flatrate: List<WatchProviderDto> = emptyList(),
    @SerialName("free") val free: List<WatchProviderDto> = emptyList(),
    @SerialName("ads") val ads: List<WatchProviderDto> = emptyList(),
    @SerialName("rent") val rent: List<WatchProviderDto> = emptyList(),
    @SerialName("buy") val buy: List<WatchProviderDto> = emptyList(),
)

@Serializable
data class WatchProviderDto(
    @SerialName("provider_id") val providerId: Int,
    @SerialName("provider_name") val providerName: String = "",
    @SerialName("logo_path") val logoPath: String? = null,
    @SerialName("display_priority") val displayPriority: Int = Int.MAX_VALUE,
)
