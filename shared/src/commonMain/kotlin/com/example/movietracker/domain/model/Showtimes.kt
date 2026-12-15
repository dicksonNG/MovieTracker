package com.example.movietracker.domain.model

/** One screening start time and its format (`Standard`, `IMAX`, `4DX`), when given. */
data class ShowtimeSlot(val time: String, val format: String?)

/** A cinema near the user and the times it shows the movie on one day. */
data class CinemaShowtime(
    val name: String,
    val address: String?,
    /** Already formatted by the provider, e.g. `450 m` or `1.5 mi`. */
    val distance: String?,
    /** A web page with booking details, when available. */
    val link: String?,
    val slots: List<ShowtimeSlot>,
)

/** All cinemas for one day, labelled the way the provider labels it (`Wed`, `16 Dec`). */
data class ShowtimeDay(
    val dayLabel: String,
    val dateLabel: String,
    val cinemas: List<CinemaShowtime>,
)

/** A cached showtime search. [days] is empty when nothing is showing nearby. */
data class MovieShowtimes(
    val days: List<ShowtimeDay>,
    val fetchedAtEpochMillis: Long,
)

/**
 * The result of a lookup: the best data available, plus the refresh error if fresh data could
 * not be fetched (in which case [showtimes] may be an older cached copy, or `null`).
 */
data class ShowtimesLookup(
    val showtimes: MovieShowtimes?,
    val refreshError: DataError?,
)
