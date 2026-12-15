package com.example.movietracker.data.mapper

import com.example.movietracker.data.local.entity.GenreEntity
import com.example.movietracker.data.local.entity.WatchProviderEntity
import com.example.movietracker.data.local.entity.WatchProviderSyncEntity
import com.example.movietracker.data.remote.dto.GenreDto
import com.example.movietracker.data.remote.dto.MovieDetailDto
import com.example.movietracker.data.remote.dto.RegionWatchProvidersDto
import com.example.movietracker.data.remote.dto.WatchProviderDto
import com.example.movietracker.domain.model.Genre
import com.example.movietracker.domain.model.RegionalWatchProviders
import com.example.movietracker.domain.model.WatchProvider
import com.example.movietracker.domain.model.WatchProviderType

// region Watch providers: Remote -> Local

/** Only [region] is kept; the response has ~100 regions the user will never see. */
fun MovieDetailDto.toWatchProviderEntities(region: String): List<WatchProviderEntity> {
    val regional = watchProviders?.results?.get(region) ?: return emptyList()
    return regional.byType().flatMap { (type, providers) ->
        providers
            .filter { it.providerName.isNotBlank() }
            .distinctBy { it.providerId }
            .map { it.toEntity(movieId = id, region = region, type = type) }
    }
}

/**
 * Written even when the region has no providers, so "fetched, nothing here" is stored
 * and the screen can say so offline instead of "unknown".
 */
fun MovieDetailDto.toWatchProviderSync(region: String, now: Long): WatchProviderSyncEntity =
    WatchProviderSyncEntity(
        movieId = id,
        region = region,
        link = watchProviders?.results?.get(region)?.link?.takeIf { it.isNotBlank() },
        fetchedAt = now,
    )

private fun RegionWatchProvidersDto.byType(): List<Pair<WatchProviderType, List<WatchProviderDto>>> = listOf(
    WatchProviderType.FLATRATE to flatrate,
    WatchProviderType.FREE to free,
    WatchProviderType.ADS to ads,
    WatchProviderType.RENT to rent,
    WatchProviderType.BUY to buy,
)

private fun WatchProviderDto.toEntity(movieId: Int, region: String, type: WatchProviderType) =
    WatchProviderEntity(
        movieId = movieId,
        region = region,
        type = type.name,
        providerId = providerId,
        providerName = providerName.trim(),
        logoPath = logoPath?.takeIf { it.isNotBlank() },
        displayPriority = displayPriority,
    )

// endregion

// region Watch providers: Local -> Domain

/** `null` while never fetched ([sync] is null). Rows with an unknown type are skipped. */
fun toRegionalWatchProviders(
    sync: WatchProviderSyncEntity?,
    providers: List<WatchProviderEntity>,
    imageBaseUrl: String,
): RegionalWatchProviders? {
    if (sync == null) return null
    val byType = providers
        .mapNotNull { row ->
            val type = WatchProviderType.entries.firstOrNull { it.name == row.type } ?: return@mapNotNull null
            type to WatchProvider(
                id = row.providerId,
                name = row.providerName,
                logoUrl = row.logoPath?.let { path -> "$imageBaseUrl/$LOGO_SIZE${if (path.startsWith("/")) path else "/$path"}" },
                displayPriority = row.displayPriority,
            )
        }
        .groupBy(keySelector = { it.first }, valueTransform = { it.second })
        .mapValues { (_, list) -> list.sortedWith(compareBy({ it.displayPriority }, { it.name })) }
    return RegionalWatchProviders(region = sync.region, link = sync.link, byType = byType)
}

private const val LOGO_SIZE = "w92"

// endregion

// region Genres

fun GenreDto.toEntity(now: Long): GenreEntity = GenreEntity(id = id, name = name.trim(), fetchedAt = now)

fun GenreEntity.toDomain(): Genre = Genre(id = id, name = name)

// endregion
