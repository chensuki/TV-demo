package com.example.tvlauncherdemo.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WaterReflectionGeometryTest {
    @Test
    fun `maps only the card bottom into one-to-one fading wave strips`() {
        val strips = WaterReflectionGeometry.createStrips(
            reflectionHeight = 40,
            stripHeight = 4,
            maxOffset = 6f,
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
        assertTrue(strips.first().alpha > strips.last().alpha)
        assertTrue(strips.zipWithNext().any { (first, second) -> second.alpha > first.alpha })
        assertTrue(
            strips.zipWithNext().all { (first, second) ->
                kotlin.math.abs(first.alpha - second.alpha) <= 24
            },
        )
        assertTrue(strips.all { kotlin.math.abs(it.horizontalOffset) <= 6f })
        assertTrue(strips.map { it.horizontalOffset }.distinct().size > 2)
    }

    @Test
    fun `uses restrained perspective sampling without squeezing the complete card`() {
        assertEquals(
            136,
            WaterReflectionGeometry.sourceSampleHeight(
                sourceHeight = 218,
                reflectionHeight = 88,
                sampleRatio = 1.55f,
            ),
        )
        assertEquals(
            100,
            WaterReflectionGeometry.sourceSampleHeight(
                sourceHeight = 100,
                reflectionHeight = 88,
                sampleRatio = 1.55f,
            ),
        )
    }
}
