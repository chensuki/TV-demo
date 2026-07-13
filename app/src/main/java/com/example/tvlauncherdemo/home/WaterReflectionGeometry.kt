package com.example.tvlauncherdemo.home

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

data class ReflectionStrip(
    val top: Int,
    val bottom: Int,
    val centerY: Float,
)

object WaterReflectionGeometry {
    fun createStrips(
        reflectionHeight: Int,
        stripHeight: Int,
    ): List<ReflectionStrip> {
        require(reflectionHeight > 0)
        require(stripHeight > 0)

        return buildList {
            var top = 0
            while (top < reflectionHeight) {
                val bottom = min(top + stripHeight, reflectionHeight)
                add(ReflectionStrip(top, bottom, (top + bottom) / 2f))
                top = bottom
            }
        }
    }

    fun sourceSampleHeight(sourceHeight: Int): Int {
        require(sourceHeight > 0)
        return sourceHeight
    }

    fun horizontalOffset(
        centerY: Float,
        reflectionHeight: Int,
        phase: Float,
        maxOffset: Float,
    ): Float {
        require(reflectionHeight > 0)
        require(maxOffset >= 0f)

        val progress = (centerY / reflectionHeight).coerceIn(0f, 1f)
        val primary = sin(progress * PI.toFloat() * 8f + phase)
        val detail = sin(progress * PI.toFloat() * 19f - phase * 0.72f)
        val normalizedWave = (primary + detail * 0.32f) / 1.32f
        val offset = normalizedWave * maxOffset * (0.42f + progress * 0.58f)
        return if (abs(offset) < 0.001f) 0f else offset
    }
}
