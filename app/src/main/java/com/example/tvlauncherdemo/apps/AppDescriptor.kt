package com.example.tvlauncherdemo.apps

data class AppDescriptor(
    val label: String,
    val packageName: String,
    val activityName: String,
) {
    val componentKey: String = "$packageName/$activityName"
}
