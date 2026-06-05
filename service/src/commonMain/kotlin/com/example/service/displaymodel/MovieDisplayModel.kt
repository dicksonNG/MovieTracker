package com.example.service.displaymodel

data class MovieDisplayModel(
    val id: Int,
    val title:String,
    val overview: String,
    val posterPath: String,
    val voteAverage: Double,
    val video: Boolean,
    val adult: Boolean,
    val voteCount: Int,
    val popularity: Double,
    val releasedDate: String
)
