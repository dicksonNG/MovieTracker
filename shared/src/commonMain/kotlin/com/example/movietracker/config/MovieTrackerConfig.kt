package com.example.movietracker.config

object MovieTrackerConfig {

    var apiKey: String = ""
        private set

    fun initialize(key: String) {
        this.apiKey = key
    }
}