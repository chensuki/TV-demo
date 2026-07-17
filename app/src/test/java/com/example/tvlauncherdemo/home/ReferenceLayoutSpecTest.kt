package com.example.tvlauncherdemo.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReferenceLayoutSpecTest {
    @Test
    fun `uses exact reference card bounds`() {
        assertEquals(
            listOf(
                IntBounds(122, 132, 371, 433),
                IntBounds(384, 132, 634, 433),
                IntBounds(646, 132, 895, 433),
                IntBounds(908, 132, 1158, 433),
            ),
            ReferenceLayoutSpec.brandBounds,
        )
        assertEquals(
            listOf(120, 330, 540, 750, 960),
            ReferenceLayoutSpec.functionBounds.map(IntBounds::left),
        )
        assertTrue(
            ReferenceLayoutSpec.functionBounds.all {
                it.top == 516 && it.width == 201 && it.height == 122
            },
        )
    }

    @Test
    fun `scales uniformly and centers letterboxed content`() {
        assertEquals(ReferenceViewport(1f, 0f, 0f), ReferenceLayoutSpec.viewport(1280, 720))
        assertEquals(ReferenceViewport(1.5f, 0f, 0f), ReferenceLayoutSpec.viewport(1920, 1080))
        assertEquals(ReferenceViewport(1f, 160f, 0f), ReferenceLayoutSpec.viewport(1600, 720))
        assertEquals(ReferenceViewport(1f, 0f, 140f), ReferenceLayoutSpec.viewport(1280, 1000))
    }

    @Test
    fun `settings is the initial reference focus`() {
        assertEquals(8, ReferenceLayoutSpec.INITIAL_FOCUS_INDEX)
    }
}
