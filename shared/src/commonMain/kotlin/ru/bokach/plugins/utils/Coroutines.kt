package ru.bokach.plugins.utils

import kotlinx.coroutines.CancellationException

/**
 * [runCatching] for suspend code. Cancellation is not a failure: it is
 * rethrown, so a request cancelled by a newer one never shows up as an error.
 *
 * The second catch is [Throwable], not [Exception], because JS engines report
 * a failed fetch as `kotlin.Error`, which does not extend `Exception`. On web
 * that error must reach the screen's error/offline state, not the top level.
 */
internal suspend inline fun <T> suspendRunCatching(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }
