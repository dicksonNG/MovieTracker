package com.example.movietracker.presentation.common

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.movietracker.domain.model.UserRating

/**
 * 1–5 stars. Tapping a star sets that rating; tapping the current rating clears it.
 * Stateless: [rating] comes from the caller, taps go out through [onRate].
 */
@Composable
fun RatingBar(
    rating: Int?,
    onRate: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    starSize: Dp = 28.dp,
) {
    Row(modifier = modifier) {
        for (stars in UserRating.MIN..UserRating.MAX) {
            val filled = rating != null && stars <= rating
            IconButton(
                onClick = { onRate(if (stars == rating) null else stars) },
                modifier = Modifier.size(starSize + 12.dp),
            ) {
                Icon(
                    imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = if (stars == 1) "Rate 1 star" else "Rate $stars stars",
                    tint = if (filled) StarGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(starSize),
                )
            }
        }
    }
}

private val StarGold = Color(0xFFF5B301)

@Preview
@Composable
private fun RatingBarPreview() {
    MaterialTheme { RatingBar(rating = 4, onRate = {}) }
}
