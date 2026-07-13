package com.example.tvlauncherdemo.apps

import org.junit.Assert.assertEquals
import org.junit.Test

class LauncherQueryPolicyTest {
    @Test
    fun `queries both standard and TV launcher activities`() {
        assertEquals(
            listOf(
                "android.intent.category.LAUNCHER",
                "android.intent.category.LEANBACK_LAUNCHER",
            ),
            LauncherQueryPolicy.categories,
        )
    }
}
