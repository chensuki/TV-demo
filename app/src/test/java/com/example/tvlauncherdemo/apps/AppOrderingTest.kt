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
            AppDescriptor("Valid", "pkg.empty.activity", " "),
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

    @Test
    fun `uses exact label and component as deterministic tie breakers`() {
        val items = listOf(
            AppDescriptor("alpha", "pkg.z", "Main"),
            AppDescriptor("Alpha", "pkg.b", "Main"),
            AppDescriptor("Alpha", "pkg.a", "Main"),
        )
        val expectedComponentKeys = listOf("pkg.a/Main", "pkg.b/Main", "pkg.z/Main")

        assertEquals(expectedComponentKeys, AppOrdering.normalize(items).map { it.componentKey })
        assertEquals(expectedComponentKeys, AppOrdering.normalize(items.reversed()).map { it.componentKey })
    }
}
