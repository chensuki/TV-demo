package com.example.tvlauncherdemo.input

class RepeatActionGuard(private val windowMillis: Long) {
    private var lastAcceptedAt: Long? = null

    fun tryAcquire(nowMillis: Long): Boolean {
        val previousAcceptedAt = lastAcceptedAt
        if (previousAcceptedAt != null && nowMillis - previousAcceptedAt < windowMillis) {
            return false
        }

        lastAcceptedAt = nowMillis
        return true
    }

    fun reset() {
        lastAcceptedAt = null
    }
}
