package com.example.movietracker.data.repository

import com.example.movietracker.domain.model.DataError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * LEVEL 1 + coroutines. `safeCall` is a `suspend` function, and tests cannot call suspend
 * functions directly, so each test body is wrapped in `runTest { }` from kotlinx-coroutines-test.
 * runTest also skips `delay()`s instantly, so time-based code stays fast to test.
 */
class SafeCallTest {

    @Test
    fun `success is wrapped in Result success`() = runTest {
        val result = safeCall { 42 }

        assertTrue(result.isSuccess)
        assertEquals(42, result.getOrNull())
    }

    @Test
    fun `network IOException becomes NoConnection`() = runTest {
        val result = safeCall { throw IOException("socket closed") }

        // assertIs checks the type AND smart-casts, so you could inspect its fields afterwards.
        assertIs<DataError.NoConnection>(result.exceptionOrNull())
    }

    @Test
    fun `any other exception becomes Unknown`() = runTest {
        val result = safeCall { error("boom") }

        assertIs<DataError.Unknown>(result.exceptionOrNull())
    }

    @Test
    fun `cancellation is rethrown and never swallowed`() = runTest {
        // Swallowing CancellationException breaks structured concurrency (e.g. a cancelled
        // refresh would keep running). assertFailsWith checks that the exception escapes.
        assertFailsWith<CancellationException> {
            safeCall { throw CancellationException("screen closed") }
        }
    }
}
