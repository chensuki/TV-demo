package com.example.tvlauncherdemo.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WaterReflectionGeometryTest {
    @Test
    fun `covers the complete reflection band with contiguous strips`() {
        val strips = WaterReflectionGeometry.createStrips(
            reflectionHeight = 40,
            stripHeight = 4,
        )

        assertEquals(0, strips.first().top)
        assertEquals(40, strips.last().bottom)
        assertTrue(
            strips.all {
                it.bottom - it.top in 1..4
            },
        )
        assertTrue(strips.zipWithNext().all { (first, second) -> first.bottom == second.top })
        assertTrue(strips.all { it.top >= 0 && it.bottom <= 40 })
    }

    @Test
    fun `uses the complete source card instead of a bottom crop`() {
        assertEquals(218, WaterReflectionGeometry.sourceSampleHeight(sourceHeight = 218))
        assertEquals(100, WaterReflectionGeometry.sourceSampleHeight(sourceHeight = 100))
    }

    @Test
    fun `wave offsets change with phase and remain bounded`() {
        val firstPhase = WaterReflectionGeometry.horizontalOffset(
            centerY = 18f,
            reflectionHeight = 88,
            phase = 0f,
            maxOffset = 5f,
        )
        val secondPhase = WaterReflectionGeometry.horizontalOffset(
            centerY = 18f,
            reflectionHeight = 88,
            phase = 1.2f,
            maxOffset = 5f,
        )

        assertNotEquals(firstPhase, secondPhase)
        assertTrue(kotlin.math.abs(firstPhase) <= 5f)
        assertTrue(kotlin.math.abs(secondPhase) <= 5f)
    }

    @Test
    fun `waterline opacity changes with phase without becoming harsh`() {
        val firstPhase = WaterReflectionGeometry.waterlineAlpha(
            centerY = 18f,
            reflectionHeight = 88,
            phase = 0f,
        )
        val secondPhase = WaterReflectionGeometry.waterlineAlpha(
            centerY = 18f,
            reflectionHeight = 88,
            phase = 1.2f,
        )

        assertNotEquals(firstPhase, secondPhase)
        assertTrue(firstPhase in 214..255)
        assertTrue(secondPhase in 214..255)
    }

    @Test
    fun `crossfade frame alphas preserve total opacity`() {
        assertEquals(255, WaterReflectionGeometry.frameAlpha(0f, incoming = false))
        assertEquals(0, WaterReflectionGeometry.frameAlpha(0f, incoming = true))
        assertEquals(128, WaterReflectionGeometry.frameAlpha(0.5f, incoming = false))
        assertEquals(127, WaterReflectionGeometry.frameAlpha(0.5f, incoming = true))
        assertEquals(0, WaterReflectionGeometry.frameAlpha(1f, incoming = false))
        assertEquals(255, WaterReflectionGeometry.frameAlpha(1f, incoming = true))
    }
}
