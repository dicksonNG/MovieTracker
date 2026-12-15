package com.example.movietracker.presentation.preview

import com.example.movietracker.domain.model.Genre
import com.example.movietracker.domain.model.Movie
import com.example.movietracker.domain.model.RegionalWatchProviders
import com.example.movietracker.domain.model.SavedMovie
import com.example.movietracker.domain.model.SavedState
import com.example.movietracker.domain.model.SavedStatus
import com.example.movietracker.domain.model.UserRating
import com.example.movietracker.domain.model.WatchProvider
import com.example.movietracker.domain.model.WatchProviderType
import com.example.movietracker.domain.model.MovieCategory
import com.example.movietracker.domain.model.MovieDetail
import com.example.movietracker.presentation.common.UiError
import com.example.movietracker.presentation.moviedetail.MovieDetailUiState
import com.example.movietracker.presentation.moviedetail.WatchProvidersUiState
import com.example.movietracker.presentation.moviedetail.ShowtimesUiState
import com.example.movietracker.domain.model.CinemaShowtime
import com.example.movietracker.domain.model.ShowtimeDay
import com.example.movietracker.domain.model.ShowtimeSlot
import com.example.movietracker.presentation.movielist.MovieListUiState
import com.example.movietracker.presentation.movielist.MovieSearchUiState
import com.example.movietracker.presentation.saved.SavedMoviesUiState

/** Fake data for `@Preview`s. No Room, Ktor or Koin required. */
object PreviewData {

    val movies: List<Movie> = listOf(
        Movie(1, "Neon Harbor", "A dock worker uncovers a smuggling ring.", null, null, "2025-03-14", 7.8, 1520, savedStatus = SavedStatus.TO_WATCH),
        Movie(2, "The Quiet Orbit", "Two astronauts drift toward an unknown signal.", null, null, "2024-11-02", 8.1, 3204, savedStatus = SavedStatus.WATCHED),
        Movie(3, "Paper Lanterns", "A family reunites for one last festival.", null, null, "2023-09-21", 7.2, 870),
        Movie(4, "Undertow", "A lifeguard races a storm to save a stranded crew.", null, null, null, 6.4, 210),
    )

    val movieDetail: MovieDetail = MovieDetail(
        id = 1,
        title = "Neon Harbor",
        originalTitle = "Neon Harbor",
        overview = "A dock worker uncovers a smuggling ring hidden inside the city's busiest port " +
            "and must decide how much he is willing to lose to expose it.",
        posterUrl = null,
        backdropUrl = null,
        releaseDate = "2025-03-14",
        voteAverage = 7.8,
        voteCount = 1520,
        hasExtendedInfo = true,
        runtimeMinutes = 124,
        genres = listOf("Thriller", "Crime", "Drama"),
        tagline = "Every light hides a shadow.",
        status = "Released",
    )

    val listContent = MovieListUiState(movies = movies, canLoadMore = true)
    val listLoading = MovieListUiState(isRefreshing = true)
    val listOfflineWithCache = MovieListUiState(movies = movies, error = UiError.Offline)
    val listOfflineEmpty = MovieListUiState(error = UiError.Offline)
    val listTopRated = listContent.copy(selectedCategory = MovieCategory.TOP_RATED)

    val genres: List<Genre> = listOf(Genre(28, "Action"), Genre(18, "Drama"), Genre(53, "Thriller"), Genre(878, "Science Fiction"))

    val searchActive = listContent.copy(
        search = MovieSearchUiState(query = "harbor", selectedGenreId = 53, genres = genres, results = movies.take(1)),
    )
    val searchNoResults = listContent.copy(
        search = MovieSearchUiState(query = "zzz", statusFilter = SavedStatus.WATCHED, genres = genres),
    )

    val watchProviders = RegionalWatchProviders(
        region = "HK",
        link = null,
        byType = mapOf(
            WatchProviderType.FLATRATE to listOf(WatchProvider(8, "Netflix", null, 0), WatchProvider(337, "Disney Plus", null, 1)),
            WatchProviderType.RENT to listOf(WatchProvider(2, "Apple TV Store", null, 9)),
            WatchProviderType.BUY to listOf(WatchProvider(2, "Apple TV Store", null, 9)),
        ),
    )
    val watchProvidersContent = WatchProvidersUiState.Content(watchProviders)

    val detailContent = MovieDetailUiState(
        movieId = 1,
        movie = movieDetail,
        saved = SavedState(SavedStatus.TO_WATCH),
        watchProviders = watchProvidersContent,
    )
    val detailWatchedNoShowtimes = detailContent.copy(
        saved = SavedState(SavedStatus.WATCHED, UserRating.of(4)),
        showtimes = ShowtimesUiState.Empty,
    )
    val detailCachedOffline = MovieDetailUiState(
        movieId = 1,
        movie = movieDetail.copy(hasExtendedInfo = false, runtimeMinutes = null, genres = emptyList(), tagline = null),
        error = UiError.Offline,
        watchProviders = WatchProvidersUiState.Unavailable(UiError.Offline),
    )
    val showtimeDays: List<ShowtimeDay> = listOf(
        ShowtimeDay(
            dayLabel = "Wed",
            dateLabel = "16 Dec",
            cinemas = listOf(
                CinemaShowtime(
                    name = "Harbour City Cinema",
                    address = "3/F, 30 Harbour Road, Central",
                    distance = "450 m",
                    link = null,
                    slots = listOf("10:05am", "12:50pm", "3:45pm", "6:55pm", "9:45pm").map { ShowtimeSlot(it, "Standard") } +
                        listOf("1:30pm", "8:00pm").map { ShowtimeSlot(it, "IMAX") },
                ),
                CinemaShowtime(
                    name = "Peak Picturehouse",
                    address = "Level 1, 88 Garden Road",
                    distance = "1.2 km",
                    link = null,
                    slots = listOf("11:00am", "2:10pm", "7:20pm").map { ShowtimeSlot(it, "4DX") },
                ),
            ),
        ),
        ShowtimeDay(dayLabel = "Thu", dateLabel = "17 Dec", cinemas = emptyList()),
    )
    val showtimesSuccess = ShowtimesUiState.Success(days = showtimeDays)
    val detailWithShowtimes = detailContent.copy(showtimes = showtimesSuccess)

    val detailLoading = MovieDetailUiState(movieId = 1, isRefreshing = true)
    val detailError = MovieDetailUiState(movieId = 1, error = UiError.Offline)

    val savedToWatch = SavedMoviesUiState(
        selectedTab = SavedStatus.TO_WATCH,
        toWatch = movies.drop(2).map { SavedMovie(it.copy(savedStatus = SavedStatus.TO_WATCH), SavedState(SavedStatus.TO_WATCH), 0L) },
        watched = movies.take(2).map { SavedMovie(it, SavedState(SavedStatus.WATCHED, UserRating.of(4)), 0L, 1L) },
        isLoading = false,
    )
    val savedWatched = savedToWatch.copy(selectedTab = SavedStatus.WATCHED)
    val savedEmpty = SavedMoviesUiState(isLoading = false)
}
