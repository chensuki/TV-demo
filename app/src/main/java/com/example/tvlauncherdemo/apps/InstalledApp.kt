package com.example.tvlauncherdemo.apps

import android.graphics.drawable.Drawable

data class InstalledApp(
    val descriptor: AppDescriptor,
    val icon: Drawable,
)
