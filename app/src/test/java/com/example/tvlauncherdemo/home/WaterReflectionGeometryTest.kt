package com.example.tvlauncherdemo.home

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WaterReflectionGeometryTest {
    @Test
    fun `reference strips cover 46 pixels without gaps and stay one or two pixels high`() {
        val strips = WaterReflectionGeometry.createReferenceStrips(46)

        assertEquals(0, strips.first().top)
        assertEquals(46, strips.last().bottom)
        assertTrue(strips.zipWithNext().all { (first, second) -> first.bottom == second.top })
        assertTrue(strips.all { it.bottom - it.top in 1..2 })
    }

    @Test
    fun `full source compression maps the complete mirrored card`() {
        assertEquals(0f, WaterReflectionGeometry.sourceY(0f, 46f, 301f), 0.001f)
        assertEquals(150.5f, WaterReflectionGeometry.sourceY(23f, 46f, 301f), 0.001f)
        assertEquals(301f, WaterReflectionGeometry.sourceY(46f, 46f, 301f), 0.001f)
    }

    @Test
    fun `reference wave remains weak and phase dependent`() {
        val offsets = (0..46).map { y ->
            WaterReflectionGeometry.horizontalOffset(y.toFloat(), phase = 1.1f)
        }

        assertTrue(offsets.all { abs(it) <= 1.2f })
        assertNotEquals(
            WaterReflectionGeometry.horizontalOffset(20f, 0f),
            WaterReflectionGeometry.horizontalOffset(20f, 1f),
        )
    }
}
