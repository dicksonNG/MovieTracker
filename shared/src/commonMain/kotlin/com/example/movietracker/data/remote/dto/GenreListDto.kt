package com.example.movietracker.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Response of `GET /genre/movie/list`. */
@Serializable
data class GenreListDto(
    @SerialName("genres") val genres: List<GenreDto> = emptyList(),
)
