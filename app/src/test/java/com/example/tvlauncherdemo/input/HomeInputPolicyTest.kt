package com.example.tvlauncherdemo.input

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeInputPolicyTest {
    @Test
    fun `menu opens all apps from every focus only on an initial key down`() {
        assertTrue(HomeInputPolicy.ALL_APPS_KEY_CODE == 82)
        (0..8).forEach { focusedIndex ->
            assertTrue(
                HomeInputPolicy.shouldOpenAllApps(
                    action = 0,
                    keyCode = 82,
                    repeatCount = 0,
                    focusedIndex = focusedIndex,
                ),
            )
        }

        assertFalse(HomeInputPolicy.shouldOpenAllApps(0, 82, 1, 0))
        assertFalse(HomeInputPolicy.shouldOpenAllApps(1, 82, 0, 0))
    }

    @Test
    fun `confirm opens all apps from every home card`() {
        listOf(23, 66, 160).forEach { confirmKey ->
            (0..8).forEach { focusedIndex ->
                assertTrue(
                    HomeInputPolicy.shouldOpenAllApps(
                        action = 0,
                        keyCode = confirmKey,
                        repeatCount = 0,
                        focusedIndex = focusedIndex,
                    ),
                )
            }
            assertFalse(HomeInputPolicy.shouldOpenAllApps(0, confirmKey, 0, focusedIndex = -1))
        }
    }
}
