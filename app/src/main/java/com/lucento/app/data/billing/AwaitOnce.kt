package com.lucento.app.data.billing

import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

/**
 * Waits for a callback that should answer once but sometimes answers twice, and keeps the first answer.
 *
 * Play Billing with automatic reconnection can call a listener again for the same request; resuming a coroutine twice
 * throws "Already resumed" and closed the app in the background (Play vitals, 0.5.24, Galaxy S8 / Android 9). Keeping the
 * first answer is safe for every caller: a failed reading never removes a plan, and an acknowledgement or release that
 * didn't go through is tried again later.
 */
internal suspend fun <T> awaitOnce(start: (answer: (T) -> Unit) -> Unit): T = suspendCancellableCoroutine { cont ->
    val answered = AtomicBoolean(false)
    start { value -> if (answered.compareAndSet(false, true)) cont.resume(value) }
}
