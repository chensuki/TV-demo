package com.example.tvlauncherdemo.input

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RepeatActionGuardTest {
    @Test
    fun `allows the first action and actions at the window boundary`() {
        val guard = RepeatActionGuard(windowMillis = 600)

        assertTrue(guard.tryAcquire(nowMillis = 1000))
        assertFalse(guard.tryAcquire(nowMillis = 1599))
        assertTrue(guard.tryAcquire(nowMillis = 1600))
    }

    @Test
    fun `reset allows the next action immediately`() {
        val guard = RepeatActionGuard(windowMillis = 600)
        guard.tryAcquire(nowMillis = 1000)

        guard.reset()

        assertTrue(guard.tryAcquire(nowMillis = 1001))
    }
}
