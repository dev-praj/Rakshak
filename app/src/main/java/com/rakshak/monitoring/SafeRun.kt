package com.rakshak.monitoring

import kotlinx.coroutines.CancellationException

inline fun <T> safeRun(
    tag: String,
    message: String,
    fallback: T,
    onFailure: (String, String, Throwable) -> Unit = { failureTag, failureMessage, error ->
        RakshakLog.error(failureTag, failureMessage, error)
    },
    block: () -> T,
): T = try {
    block()
} catch (error: CancellationException) {
    throw error
} catch (error: Throwable) {
    runCatching { onFailure(tag, message, error) }
    fallback
}

suspend inline fun <T> safeRunSuspend(
    tag: String,
    message: String,
    fallback: T,
    onFailure: (String, String, Throwable) -> Unit = { failureTag, failureMessage, error ->
        RakshakLog.error(failureTag, failureMessage, error)
    },
    crossinline block: suspend () -> T,
): T = try {
    block()
} catch (error: CancellationException) {
    throw error
} catch (error: Throwable) {
    runCatching { onFailure(tag, message, error) }
    fallback
}
