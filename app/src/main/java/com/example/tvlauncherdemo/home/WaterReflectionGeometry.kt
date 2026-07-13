package com.example.tvlauncherdemo.home

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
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
        val primary = sin(progress * PI.toFloat() * 10f + phase)
        val detail = sin(progress * PI.toFloat() * 31f - phase * 0.72f)
        val normalizedWave = (primary + detail * 0.32f) / 1.32f
        val offset = normalizedWave * maxOffset * (0.42f + progress * 0.58f)
        return if (abs(offset) < 0.001f) 0f else offset
    }

    fun waterlineAlpha(
        centerY: Float,
        reflectionHeight: Int,
        phase: Float,
    ): Int {
        require(reflectionHeight > 0)

        val progress = (centerY / reflectionHeight).coerceIn(0f, 1f)
        val shimmer = (sin(progress * PI.toFloat() * 33f + phase * 1.3f) + 1f) / 2f
        return (MIN_WATERLINE_ALPHA + shimmer * WATERLINE_ALPHA_RANGE).roundToInt()
    }

    fun frameAlpha(progress: Float, incoming: Boolean): Int {
        val incomingAlpha = (progress.coerceIn(0f, 1f) * MAX_ALPHA).toInt()
        return if (incoming) incomingAlpha else MAX_ALPHA - incomingAlpha
    }

    private const val MIN_WATERLINE_ALPHA = 214
    private const val WATERLINE_ALPHA_RANGE = 41
    private const val MAX_ALPHA = 255
}
