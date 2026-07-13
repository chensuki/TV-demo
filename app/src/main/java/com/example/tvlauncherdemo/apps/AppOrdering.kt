package com.example.tvlauncherdemo.apps

object AppOrdering {
    fun normalize(items: List<AppDescriptor>): List<AppDescriptor> =
        items.asSequence()
            .filter {
                it.label.isNotBlank() &&
                    it.packageName.isNotBlank() &&
                    it.activityName.isNotBlank()
            }
            .distinctBy { it.componentKey }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
            .toList()
}
