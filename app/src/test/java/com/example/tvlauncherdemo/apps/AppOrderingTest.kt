package com.example.tvlauncherdemo.apps

import org.junit.Assert.assertEquals
import org.junit.Test

class AppOrderingTest {
    @Test
    fun `filters invalid items deduplicates components and sorts labels ignoring case`() {
        val items = listOf(
            AppDescriptor("zeta", "pkg.z", "Main"),
            AppDescriptor("Alpha", "pkg.a", "Main"),
            AppDescriptor("alpha duplicate", "pkg.a", "Main"),
            AppDescriptor("", "pkg.empty.label", "Main"),
            AppDescriptor("Valid", "", "Main"),
        )

        val normalized = AppOrdering.normalize(items)

        assertEquals(listOf("Alpha", "zeta"), normalized.map { it.label })
    }

    @Test
    fun `keeps distinct components with the same label`() {
        val normalized = AppOrdering.normalize(
            listOf(
                AppDescriptor("Same", "pkg.one", "Main"),
                AppDescriptor("Same", "pkg.two", "Main"),
            ),
        )

        assertEquals(setOf("pkg.one/Main", "pkg.two/Main"), normalized.map { it.componentKey }.toSet())
    }
}
