package com.example.tvlauncherdemo.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class WaterReflectionGeometryTest {
    @Test
    fun `adaptive strips cover the reflection without gaps`() {
        val strips = WaterReflectionGeometry.createAdaptiveStrips(reflectionHeight = 100)

        assertEquals(0, strips.first().top)
        assertEquals(100, strips.last().bottom)
        assertTrue(strips.zipWithNext().all { (first, second) -> first.bottom == second.top })
        assertTrue(
            strips.all { strip ->
                val expectedHeight = when {
                    strip.top / 100f < 0.25f -> 1
                    strip.top / 100f < 0.65f -> 2
                    else -> 3
                }
                strip.bottom - strip.top in 1..expectedHeight
            },
        )
    }

    @Test
    fun `uses the complete source card instead of a bottom crop`() {
        assertEquals(218, WaterReflectionGeometry.sourceSampleHeight(sourceHeight = 218))
        assertEquals(291, WaterReflectionGeometry.sourceSampleHeight(sourceHeight = 291))
    }

    @Test
    fun `stable noise is deterministic varied and bounded`() {
        val first = WaterReflectionGeometry.stableNoise(sourceY = 17f)
        val repeated = WaterReflectionGeometry.stableNoise(sourceY = 17f)
        val next = WaterReflectionGeometry.stableNoise(sourceY = 18f)

        assertEquals(first, repeated, 0f)
        assertNotEquals(first, next)
        assertTrue(first in -1f..1f)
        assertTrue(next in -1f..1f)
    }

    @Test
    fun `depth factor starts gently and grows toward the bottom`() {
        assertEquals(0.25f, WaterReflectionGeometry.depthFactor(0f), 0.0001f)
        assertEquals(0.625f, WaterReflectionGeometry.depthFactor(0.5f), 0.0001f)
        assertEquals(1f, WaterReflectionGeometry.depthFactor(1f), 0.0001f)
    }

    @Test
    fun `multi frequency offset changes with phase and remains bounded`() {
        val amplitude1 = 6f
        val amplitude2 = 3f
        val noiseAmplitude = 1f
        val firstPhase = WaterReflectionGeometry.horizontalOffset(
            sourceY = 46f,
            reflectionHeight = 100,
            phase = 0f,
            amplitude1 = amplitude1,
            amplitude2 = amplitude2,
            noiseAmplitude = noiseAmplitude,
        )
        val secondPhase = WaterReflectionGeometry.horizontalOffset(
            sourceY = 46f,
            reflectionHeight = 100,
            phase = 1.2f,
            amplitude1 = amplitude1,
            amplitude2 = amplitude2,
            noiseAmplitude = noiseAmplitude,
        )

        assertNotEquals(firstPhase, secondPhase)
        assertTrue(abs(firstPhase) <= amplitude1 + amplitude2 + noiseAmplitude)
        assertTrue(abs(secondPhase) <= amplitude1 + amplitude2 + noiseAmplitude)
    }

    @Test
    fun `horizontal edge alpha softens only the outer three percent`() {
        assertEquals(0f, WaterReflectionGeometry.horizontalEdgeAlpha(0f, 100f, 0.03f), 0.0001f)
        assertEquals(1f, WaterReflectionGeometry.horizontalEdgeAlpha(3f, 100f, 0.03f), 0.0001f)
        assertEquals(1f, WaterReflectionGeometry.horizontalEdgeAlpha(50f, 100f, 0.03f), 0.0001f)
        assertEquals(1f, WaterReflectionGeometry.horizontalEdgeAlpha(97f, 100f, 0.03f), 0.0001f)
        assertEquals(0f, WaterReflectionGeometry.horizontalEdgeAlpha(100f, 100f, 0.03f), 0.0001f)
    }

    @Test
    fun `depth mapping preserves the title then reveals the complete source`() {
        val reflectionHeight = 140f
        val sourceHeight = 291f
        val preservedTitleHeight = 57f

        assertEquals(
            28f,
            WaterReflectionGeometry.sourceYForReflectionY(
                reflectionY = 28f,
                reflectionHeight = reflectionHeight,
                sourceHeight = sourceHeight,
                preservedTopHeight = preservedTitleHeight,
            ),
            0.0001f,
        )
        assertEquals(
            preservedTitleHeight,
            WaterReflectionGeometry.sourceYForReflectionY(
                reflectionY = preservedTitleHeight,
                reflectionHeight = reflectionHeight,
                sourceHeight = sourceHeight,
                preservedTopHeight = preservedTitleHeight,
            ),
            0.0001f,
        )
        assertEquals(
            sourceHeight,
            WaterReflectionGeometry.sourceYForReflectionY(
                reflectionY = reflectionHeight,
                reflectionHeight = reflectionHeight,
                sourceHeight = sourceHeight,
                preservedTopHeight = preservedTitleHeight,
            ),
            0.0001f,
        )
    }

    @Test
    fun `depth mapping remains monotonic below the preserved title`() {
        val mapped = (57..140 step 4).map { y ->
            WaterReflectionGeometry.sourceYForReflectionY(
                reflectionY = y.toFloat(),
                reflectionHeight = 140f,
                sourceHeight = 291f,
                preservedTopHeight = 57f,
            )
        }

        assertTrue(mapped.zipWithNext().all { (first, second) -> second > first })
        assertTrue(mapped[8] > 89f)
    }
}
