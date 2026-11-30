package com.example.movietracker.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest

/**
 * `viewModelScope` runs on `Dispatchers.Main`, which does not exist in a unit test (there is no
 * Android/iOS main thread). Extending this class swaps Main for a TEST dispatcher before every
 * test and restores it afterwards. (On JUnit-only projects this is usually a "MainDispatcherRule".)
 *
 * UnconfinedTestDispatcher starts coroutines immediately, so a ViewModel's `init { refresh() }`
 * has already run when the constructor returns, which makes tests easy to read.
 */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class MainDispatcherTest {

    protected val testDispatcher: TestDispatcher = UnconfinedTestDispatcher()

    @BeforeTest
    fun setUpMainDispatcher() = Dispatchers.setMain(testDispatcher)

    @AfterTest
    fun tearDownMainDispatcher() = Dispatchers.resetMain()
}
