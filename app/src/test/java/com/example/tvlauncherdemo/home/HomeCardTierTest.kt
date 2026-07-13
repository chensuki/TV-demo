package com.example.tvlauncherdemo.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeCardTierTest {
    @Test
    fun `only brand cards show reflections`() {
        assertTrue(HomeCardTier.BRAND.showsReflection)
        assertFalse(HomeCardTier.FUNCTION.showsReflection)
    }
}
