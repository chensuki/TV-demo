package com.example.tvlauncherdemo.home

import kotlin.math.PI
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

data class ReflectionStrip(
    val top: Int,
    val bottom: Int,
    val horizontalOffset: Float,
    val alpha: Int,
)

object WaterReflectionGeometry {
    fun createStrips(
        reflectionHeight: Int,
        stripHeight: Int,
        maxOffset: Float,
    ): List<ReflectionStrip> {
        require(reflectionHeight > 0)
        require(stripHeight > 0)
        require(maxOffset >= 0f)

        return buildList {
            var destinationTop = 0
            while (destinationTop < reflectionHeight) {
                val destinationBottom = min(destinationTop + stripHeight, reflectionHeight)
                val topProgress = destinationTop.toFloat() / reflectionHeight
                val bottomProgress = destinationBottom.toFloat() / reflectionHeight
                val centerProgress = (topProgress + bottomProgress) / 2f
                val fade = (1f - centerProgress).pow(0.9f)
                val rippleStrength = 0.86f + 0.14f * sin(
                    centerProgress * PI.toFloat() * 11f + 0.8f,
                )
                val primaryWave = sin(centerProgress * PI.toFloat() * 7f + 0.35f)
                val secondaryWave = sin(centerProgress * PI.toFloat() * 15f + 1.2f)
                val surfaceRipple = sin(centerProgress * PI.toFloat() * 27f + 2.1f)
                val wave = (
                    primaryWave + secondaryWave * 0.38f + surfaceRipple * 0.18f
                ) / 1.56f

                add(
                    ReflectionStrip(
                        top = destinationTop,
                        bottom = destinationBottom,
                        horizontalOffset = wave * maxOffset * (0.35f + 0.65f * centerProgress),
                        alpha = (MAX_ALPHA * fade * rippleStrength)
                            .roundToInt()
                            .coerceIn(0, 255),
                    ),
                )
                destinationTop = destinationBottom
            }
        }
    }

    fun sourceSampleHeight(
        sourceHeight: Int,
        reflectionHeight: Int,
        sampleRatio: Float,
    ): Int {
        require(sourceHeight > 0)
        require(reflectionHeight > 0)
        require(sourceHeight >= reflectionHeight)
        require(sampleRatio >= 1f)

        return (reflectionHeight * sampleRatio)
            .roundToInt()
            .coerceIn(reflectionHeight, sourceHeight)
    }

    private const val MAX_ALPHA = 108f
}
