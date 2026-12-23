package com.lucento.app.data.billing

import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

/** Play vitals, 0.5.24: a billing callback that answered twice closed the app with "Already resumed". */
class AwaitOnceTest {
    @Test fun `a second answer is ignored and the first is kept`() = runBlocking {
        val value = awaitOnce<String> { answer ->
            answer("first")
            answer("second")
        }
        assertEquals("first", value)
    }

    @Test fun `a second answer from another thread is ignored`() = runBlocking {
        val value = awaitOnce<Int> { answer -> List(8) { i -> Thread { answer(i) } }.onEach(Thread::start).forEach(Thread::join) }
        assertEquals(true, value in 0..7)
    }

    @Test fun `a failed reading stays a failed reading`() = runBlocking {
        assertNull(awaitOnce<List<String>?> { answer -> answer(null); answer(listOf("late")) })
    }

    @Test fun `an answer after the wait was given up is ignored`() {
        var late: ((String) -> Unit)? = null
        assertThrows(TimeoutCancellationException::class.java) {
            runBlocking { withTimeout(20) { awaitOnce<String> { answer -> late = answer } } }
        }
        late!!("too late")
        late!!("again")
    }
}
