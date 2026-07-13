package com.example.tvlauncherdemo.input

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfirmKeyPolicyTest {
    @Test
    fun `recognizes confirm keys`() {
        listOf(23, 66, 160).forEach { keyCode ->
            assertTrue(ConfirmKeyPolicy.isConfirmKey(keyCode))
        }
    }

    @Test
    fun `rejects non-confirm keys`() {
        listOf(4, 19, 20, 21, 22).forEach { keyCode ->
            assertFalse(ConfirmKeyPolicy.isConfirmKey(keyCode))
        }
    }
}
