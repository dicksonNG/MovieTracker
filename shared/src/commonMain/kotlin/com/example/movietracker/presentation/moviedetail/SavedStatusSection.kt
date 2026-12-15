package com.example.movietracker.presentation.moviedetail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.movietracker.domain.model.SavedState
import com.example.movietracker.domain.model.SavedStatus
import com.example.movietracker.domain.model.UserRating
import com.example.movietracker.presentation.common.RatingBar

/** To Watch / Watched buttons and, once watched, the user's 1–5 star rating. Stateless. */
@Composable
fun SavedStatusSection(
    saved: SavedState?,
    onAction: (MovieDetailAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        when (saved?.status) {
            null -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = { onAction(MovieDetailAction.ToggleToWatch) }, modifier = Modifier.weight(1f)) {
                    ButtonContent(Icons.Outlined.FavoriteBorder, "To Watch")
                }
                OutlinedButton(onClick = { onAction(MovieDetailAction.MarkWatched) }, modifier = Modifier.weight(1f)) {
                    ButtonContent(Icons.Outlined.CheckCircle, "Watched")
                }
            }

            SavedStatus.TO_WATCH -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Tapping the filled button again removes it, like the heart on a card.
                FilledTonalButton(onClick = { onAction(MovieDetailAction.ToggleToWatch) }, modifier = Modifier.weight(1f)) {
                    ButtonContent(Icons.Filled.Favorite, "In To Watch")
                }
                Button(onClick = { onAction(MovieDetailAction.MarkWatched) }, modifier = Modifier.weight(1f)) {
                    ButtonContent(Icons.Outlined.CheckCircle, "Mark as Watched")
                }
            }

            SavedStatus.WATCHED -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "  Watched",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { onAction(MovieDetailAction.MoveToToWatch) }) { Text("Move to To Watch") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (saved.rating == null) "Rate it" else "Your rating",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    RatingBar(
                        rating = saved.rating?.stars,
                        onRate = { onAction(MovieDetailAction.SetRating(it)) },
                        starSize = 24.dp,
                    )
                }
                TextButton(onClick = { onAction(MovieDetailAction.RemoveFromList) }) { Text("Remove from my list") }
            }
        }
    }
}

@Composable
private fun ButtonContent(icon: ImageVector, label: String) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
    Text("  $label")
}

// region Previews

@Preview
@Composable
private fun SavedStatusNotSavedPreview() {
    MaterialTheme { SavedStatusSection(saved = null, onAction = {}) }
}

@Preview
@Composable
private fun SavedStatusToWatchPreview() {
    MaterialTheme { SavedStatusSection(saved = SavedState(SavedStatus.TO_WATCH), onAction = {}) }
}

@Preview
@Composable
private fun SavedStatusWatchedPreview() {
    MaterialTheme { SavedStatusSection(saved = SavedState(SavedStatus.WATCHED, UserRating.of(4)), onAction = {}) }
}

// endregion
