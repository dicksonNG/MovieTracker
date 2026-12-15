package com.example.movietracker.presentation.moviedetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.movietracker.domain.model.WatchProvider
import com.example.movietracker.domain.model.WatchProviderType
import com.example.movietracker.presentation.common.UiError
import com.example.movietracker.presentation.preview.PreviewData

/** "Where to Stream" for the device region. Read from Room, so it stays visible offline once fetched. */
@Composable
fun WatchProvidersSection(state: WatchProvidersUiState, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Where to Stream",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            val region = when (state) {
                is WatchProvidersUiState.Content -> state.providers.region
                is WatchProvidersUiState.Empty -> state.region
                else -> null
            }
            region?.let {
                Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        when (state) {
            WatchProvidersUiState.Loading -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            is WatchProvidersUiState.Unavailable -> Hint(
                if (state.error == UiError.Offline) "You're offline. Streaming options will show once you reconnect."
                else "Couldn't load streaming options.",
            )
            is WatchProvidersUiState.Empty -> Hint("Not available to stream, rent or buy in ${state.region} yet.")
            is WatchProvidersUiState.Content -> {
                WatchProviderType.entries.forEach { type ->
                    val providers = state.providers.byType[type].orEmpty()
                    if (providers.isNotEmpty()) ProviderRow(label = type.label, providers = providers)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // TMDB's terms require crediting JustWatch for this data.
                    Text(
                        text = "Streaming data by JustWatch",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    state.providers.link?.let { link ->
                        val uriHandler = LocalUriHandler.current
                        TextButton(onClick = { uriHandler.openUri(link) }) { Text("All options") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderRow(label: String, providers: List<WatchProvider>) {
    Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(providers, key = { it.id }) { provider -> ProviderItem(provider) }
    }
}

@Composable
private fun ProviderItem(provider: WatchProvider) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(64.dp)) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            // Initial underneath: visible if the logo is missing or not cached offline.
            Text(provider.name.take(1), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            AsyncImage(
                model = provider.logoUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(48.dp),
            )
        }
        Text(
            text = provider.name,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun Hint(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private val WatchProviderType.label: String
    get() = when (this) {
        WatchProviderType.FLATRATE -> "Stream"
        WatchProviderType.FREE -> "Free"
        WatchProviderType.ADS -> "Free with ads"
        WatchProviderType.RENT -> "Rent"
        WatchProviderType.BUY -> "Buy"
    }

// region Previews

@Preview
@Composable
private fun WatchProvidersContentPreview() {
    MaterialTheme { WatchProvidersSection(state = PreviewData.watchProvidersContent) }
}

@Preview
@Composable
private fun WatchProvidersStatesPreview() {
    MaterialTheme {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            WatchProvidersSection(state = WatchProvidersUiState.Empty(region = "HK"))
            WatchProvidersSection(state = WatchProvidersUiState.Unavailable(UiError.Offline))
            WatchProvidersSection(state = WatchProvidersUiState.Loading)
        }
    }
}

// endregion
