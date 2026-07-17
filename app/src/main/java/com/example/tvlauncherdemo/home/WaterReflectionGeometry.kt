package com.example.tvlauncherdemo.home

import kotlin.math.sin

data class ReflectionStrip(
    val top: Int,
    val bottom: Int,
)

object WaterReflectionGeometry {
    fun createReferenceStrips(reflectionHeight: Int): List<ReflectionStrip> {
        require(reflectionHeight > 0)
        return buildList {
            var top = 0
            while (top < reflectionHeight) {
                val stripHeight = if (top < reflectionHeight * 0.55f) 1 else 2
                val bottom = minOf(top + stripHeight, reflectionHeight)
                add(ReflectionStrip(top, bottom))
                top = bottom
            }
        }
    }

    fun sourceY(
        reflectionY: Float,
        reflectionHeight: Float,
        sourceHeight: Float,
    ): Float {
        require(reflectionHeight > 0f)
        require(sourceHeight > 0f)
        return reflectionY.coerceIn(0f, reflectionHeight) /
            reflectionHeight * sourceHeight
    }

    fun horizontalOffset(y: Float, phase: Float): Float =
        sin(y * 0.12f + phase) * 0.8f +
            sin(y * 0.035f - phase * 0.6f) * 0.4f
}
