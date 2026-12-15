package com.example.movietracker.config

/**
 * API keys handed over by each platform at startup (Android: BuildConfig, iOS: Info.plist).
 * Nothing here is hardcoded; the values come from git-ignored files at build time.
 */
object MovieTrackerConfig {

    /** TMDB v4 read access token. */
    var apiKey: String = ""
        private set

    /** SerpApi key for nearby cinema showtimes. Empty means the feature reports an error. */
    var serpApiKey: String = ""
        private set

    fun initialize(key: String, serpApiKey: String = "") {
        this.apiKey = key
        this.serpApiKey = serpApiKey
    }
}
