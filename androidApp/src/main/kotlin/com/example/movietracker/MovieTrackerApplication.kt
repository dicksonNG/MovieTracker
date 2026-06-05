package com.example.movietracker

import android.app.Application
import com.example.movietracker.di.initKoin
import org.koin.android.ext.koin.androidContext

class MovieTrackerApplication: Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin{
            androidContext(applicationContext)
        }
    }
}