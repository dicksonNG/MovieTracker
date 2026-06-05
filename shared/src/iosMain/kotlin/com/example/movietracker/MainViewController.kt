package com.example.movietracker

import androidx.compose.runtime.remember
import androidx.compose.ui.window.ComposeUIViewController
import com.example.movietracker.di.initKoin

fun MainViewController() = ComposeUIViewController {
    remember { initKoin() }
    App()
}