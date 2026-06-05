package com.example.movietracker

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform