package com.example.movietracker.presentation.movielist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.movietracker.domain.model.SavedStatus
import com.example.movietracker.presentation.preview.PreviewData

/** Search field over cached movies. It never expands into a separate results page: results replace the grid. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieSearchBar(
    query: String,
    onAction: (MovieListAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    SearchBar(
        inputField = {
            SearchBarDefaults.InputField(
                query = query,
                onQueryChange = { onAction(MovieListAction.SearchQueryChanged(it)) },
                onSearch = { keyboard?.hide() },
                expanded = false,
                onExpandedChange = {},
                placeholder = { Text("Search saved & cached movies") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onAction(MovieListAction.SearchQueryChanged("")) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear search text")
                        }
                    }
                },
            )
        },
        expanded = false,
        onExpandedChange = {},
        windowInsets = WindowInsets(0, 0, 0, 0),
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {}
}

/** Status chips (To Watch / Watched) then genre chips, in one scrolling row. */
@Composable
fun SearchFilterChips(
    search: MovieSearchUiState,
    onAction: (MovieListAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "status-to-watch") {
            StatusChip(SavedStatus.TO_WATCH, "To Watch", search.statusFilter, onAction)
        }
        item(key = "status-watched") {
            StatusChip(SavedStatus.WATCHED, "Watched", search.statusFilter, onAction)
        }
        if (search.genres.isNotEmpty()) {
            item(key = "divider") { VerticalDivider(modifier = Modifier.padding(vertical = 6.dp).height(32.dp)) }
        }
        items(search.genres, key = { "genre-${it.id}" }) { genre ->
            FilterChip(
                selected = genre.id == search.selectedGenreId,
                onClick = { onAction(MovieListAction.SelectGenre(genre.id)) },
                label = { Text(genre.name) },
            )
        }
    }
}

@Composable
private fun StatusChip(
    status: SavedStatus,
    label: String,
    selected: SavedStatus?,
    onAction: (MovieListAction) -> Unit,
) {
    FilterChip(
        selected = status == selected,
        onClick = { onAction(MovieListAction.SelectStatusFilter(status)) },
        label = { Text(label) },
        leadingIcon = {
            Icon(
                imageVector = if (status == SavedStatus.TO_WATCH) Icons.Filled.Favorite else Icons.Filled.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(FilterChipDefaults.IconSize),
            )
        },
    )
}

@Preview
@Composable
private fun SearchFilterChipsPreview() {
    MaterialTheme { SearchFilterChips(search = PreviewData.searchActive.search, onAction = {}) }
}
