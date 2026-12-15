package com.example.movietracker.domain.model

/** How a provider offers the movie, in the order the UI lists them. */
enum class WatchProviderType { FLATRATE, FREE, ADS, RENT, BUY }

data class WatchProvider(
    val id: Int,
    val name: String,
    val logoUrl: String?,
    /** Lower comes first, as TMDB/JustWatch rank them for the region. */
    val displayPriority: Int,
)

/**
 * Where to watch a movie in one region (data by JustWatch, via TMDB).
 *
 * A value of this type means the providers were fetched; [byType] may still be empty, which
 * means "fetched, but nothing streams it here" rather than "unknown".
 */
data class RegionalWatchProviders(
    val region: String,
    /** TMDB's watch page for the movie in this region. */
    val link: String?,
    val byType: Map<WatchProviderType, List<WatchProvider>>,
) {
    val isEmpty: Boolean get() = byType.values.all { it.isEmpty() }
}
