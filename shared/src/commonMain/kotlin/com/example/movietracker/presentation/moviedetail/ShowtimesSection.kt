package com.example.movietracker.presentation.moviedetail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.movietracker.domain.model.CinemaShowtime
import com.example.movietracker.presentation.common.UiError
import com.example.movietracker.presentation.preview.PreviewData

/** Stateless "Showtimes near you" section: renders [state], reports taps through [onAction]. */
@Composable
fun ShowtimesSection(
    state: ShowtimesUiState,
    onAction: (MovieDetailAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Showtimes near you",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            if (state is ShowtimesUiState.Success || state is ShowtimesUiState.Empty) {
                IconButton(onClick = { onAction(MovieDetailAction.RefreshShowtimes) }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh showtimes")
                }
            }
        }

        when (state) {
            ShowtimesUiState.Idle -> {
                Hint("See which cinemas near you are showing this movie, and when.")
                Button(onClick = { onAction(MovieDetailAction.FindShowtimes) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  Find showtimes near me")
                }
            }
            ShowtimesUiState.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Hint("  Finding cinemas near you…")
            }
            ShowtimesUiState.PermissionDenied -> {
                Hint("Location access is off. Allow it to find cinemas near you.")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onAction(MovieDetailAction.OpenLocationSettings) }) { Text("Open Settings") }
                    OutlinedButton(onClick = { onAction(MovieDetailAction.FindShowtimes) }) { Text("Try again") }
                }
            }
            is ShowtimesUiState.LocationUnavailable -> {
                Hint(
                    if (state.servicesDisabled) "Location Services are turned off. Turn them on to find cinemas near you."
                    else "Couldn't get your location. Please try again.",
                )
                OutlinedButton(onClick = { onAction(MovieDetailAction.FindShowtimes) }) { Text("Try again") }
            }
            ShowtimesUiState.Offline -> {
                Hint("You're offline. Connect to the internet to see showtimes.")
                OutlinedButton(onClick = { onAction(MovieDetailAction.RefreshShowtimes) }) { Text("Retry") }
            }
            ShowtimesUiState.Empty -> Hint("No showtimes found near you for this movie.")
            is ShowtimesUiState.Error -> {
                Hint(
                    when (state.error) {
                        UiError.Offline -> "You're offline. Connect to the internet to see showtimes."
                        UiError.Server -> "The showtimes service isn't responding. Please try again later."
                        UiError.Unknown -> "Couldn't load showtimes. Please try again."
                    },
                )
                OutlinedButton(onClick = { onAction(MovieDetailAction.RefreshShowtimes) }) { Text("Retry") }
            }
            is ShowtimesUiState.Success -> ShowtimesList(state, onAction)
        }
    }
}

@Composable
private fun ShowtimesList(state: ShowtimesUiState.Success, onAction: (MovieDetailAction) -> Unit) {
    if (state.staleError != null) {
        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small) {
            Text(
                text = if (state.staleError == UiError.Offline) "You're offline. Showing saved showtimes."
                else "Couldn't update. Showing saved showtimes.",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(state.days) { index, day ->
            FilterChip(
                selected = index == state.selectedDayIndex,
                onClick = { onAction(MovieDetailAction.SelectShowtimeDay(index)) },
                label = { Text("${day.dayLabel} ${day.dateLabel}".trim()) },
            )
        }
    }
    state.selectedDay.cinemas.forEach { cinema ->
        CinemaCard(cinema = cinema, onDirections = { onAction(MovieDetailAction.OpenDirections(cinema)) })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CinemaCard(cinema: CinemaShowtime, onDirections: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (cinema.link != null) Modifier.clickable { uriHandler.openUri(cinema.link) } else Modifier),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = cinema.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                cinema.distance?.let {
                    Text(it, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
            cinema.address?.let { Hint(it) }
            AssistChip(
                onClick = onDirections,
                label = { Text("Directions") },
                leadingIcon = {
                    Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(AssistChipDefaults.IconSize))
                },
            )
            cinema.slots.groupBy { it.format }.forEach { (format, slots) ->
                format?.let { Text(it, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold) }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    slots.forEach { slot ->
                        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                            Text(
                                text = slot.time,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

// region Previews

@Preview
@Composable
private fun ShowtimesSuccessPreview() {
    MaterialTheme { Surface { ShowtimesSection(PreviewData.showtimesSuccess, onAction = {}, Modifier.padding(16.dp)) } }
}

@Preview
@Composable
private fun ShowtimesStalePreview() {
    MaterialTheme {
        Surface {
            ShowtimesSection(PreviewData.showtimesSuccess.copy(staleError = UiError.Offline), onAction = {}, Modifier.padding(16.dp))
        }
    }
}

@Preview
@Composable
private fun ShowtimesStatesPreview() {
    MaterialTheme {
        Surface {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                listOf(
                    ShowtimesUiState.Idle,
                    ShowtimesUiState.Loading,
                    ShowtimesUiState.PermissionDenied,
                    ShowtimesUiState.LocationUnavailable(servicesDisabled = true),
                    ShowtimesUiState.Offline,
                    ShowtimesUiState.Empty,
                ).forEach { ShowtimesSection(it, onAction = {}) }
            }
        }
    }
}

// endregion
