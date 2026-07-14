package com.example.tvlauncherdemo.home

import kotlin.math.floor
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

data class ReflectionStrip(
    val top: Int,
    val bottom: Int,
    val centerY: Float,
)

object WaterReflectionGeometry {
    private const val PRIMARY_FREQUENCY = 0.105f
    private const val SECONDARY_FREQUENCY = 0.041f

    fun createAdaptiveStrips(reflectionHeight: Int): List<ReflectionStrip> {
        require(reflectionHeight > 0)

        return buildList {
            var top = 0
            while (top < reflectionHeight) {
                val depthRatio = top / reflectionHeight.toFloat()
                val stripHeight = when {
                    depthRatio < 0.25f -> 1
                    depthRatio < 0.65f -> 2
                    else -> 3
                }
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

    fun stableNoise(sourceY: Float): Float {
        val raw = sin(sourceY * 12.9898f) * 43_758.5453f
        val fractionalPart = raw - floor(raw)
        return fractionalPart * 2f - 1f
    }

    fun depthFactor(depthRatio: Float): Float =
        0.25f + depthRatio.coerceIn(0f, 1f) * 0.75f

    fun horizontalOffset(
        sourceY: Float,
        reflectionHeight: Int,
        phase: Float,
        amplitude1: Float,
        amplitude2: Float,
        noiseAmplitude: Float,
    ): Float {
        require(reflectionHeight > 0)
        require(amplitude1 >= 0f)
        require(amplitude2 >= 0f)
        require(noiseAmplitude >= 0f)

        val depthRatio = (sourceY / reflectionHeight).coerceIn(0f, 1f)
        val combinedWave =
            sin(sourceY * PRIMARY_FREQUENCY + phase) * amplitude1 +
                sin(sourceY * SECONDARY_FREQUENCY - phase * 0.7f) * amplitude2 +
                stableNoise(sourceY) * noiseAmplitude
        return combinedWave * depthFactor(depthRatio)
    }

    fun horizontalEdgeAlpha(
        x: Float,
        width: Float,
        fadeFraction: Float,
    ): Float {
        require(width > 0f)
        require(fadeFraction in 0f..0.5f)

        val edgeWidth = width * fadeFraction
        if (edgeWidth == 0f) return 1f
        return min(x / edgeWidth, (width - x) / edgeWidth).coerceIn(0f, 1f)
    }

    fun sourceYForReflectionY(
        reflectionY: Float,
        reflectionHeight: Float,
        sourceHeight: Float,
        preservedTopHeight: Float,
    ): Float {
        require(reflectionHeight > 0f)
        require(sourceHeight >= reflectionHeight)
        require(preservedTopHeight in 0f..reflectionHeight)

        val destinationY = reflectionY.coerceIn(0f, reflectionHeight)
        if (destinationY <= preservedTopHeight || preservedTopHeight == reflectionHeight) {
            return destinationY
        }

        val destinationDepth = reflectionHeight - preservedTopHeight
        val sourceDepth = sourceHeight - preservedTopHeight
        val depthRatio = (destinationY - preservedTopHeight) / destinationDepth
        val linearWeight = (destinationDepth / sourceDepth).coerceIn(0f, 1f)
        val perspectiveRatio =
            linearWeight * depthRatio +
                (1f - linearWeight) * depthRatio.pow(PERSPECTIVE_EXPONENT)
        return preservedTopHeight + sourceDepth * perspectiveRatio
    }

    private const val PERSPECTIVE_EXPONENT = 1.55f
}
