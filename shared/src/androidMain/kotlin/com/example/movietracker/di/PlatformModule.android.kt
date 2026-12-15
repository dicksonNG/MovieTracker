package com.example.movietracker.di

import com.example.movietracker.data.local.createDatabaseBuilder
import com.example.movietracker.data.location.AndroidLocationProvider
import com.example.movietracker.data.region.AndroidRegionProvider
import com.example.movietracker.domain.location.LocationProvider
import com.example.movietracker.domain.region.DeviceRegionProvider
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.okhttp.OkHttp
import kotlinx.coroutines.Dispatchers
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformModule: Module = module {
    single<HttpClientEngine> { OkHttp.create() }
    single { createDatabaseBuilder(androidContext()) }
    single<LocationProvider> { AndroidLocationProvider(androidContext(), ioDispatcher = Dispatchers.IO) }
    single<DeviceRegionProvider> { AndroidRegionProvider() }
}
